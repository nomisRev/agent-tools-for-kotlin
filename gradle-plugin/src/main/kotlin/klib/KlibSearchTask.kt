package klib

import java.io.File
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.artifacts.ConfigurationContainer
import org.gradle.api.artifacts.component.ComponentIdentifier
import org.gradle.api.artifacts.component.ModuleComponentIdentifier
import org.gradle.api.artifacts.component.ModuleComponentSelector
import org.gradle.api.artifacts.result.UnresolvedDependencyResult
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.options.Option
import org.gradle.work.DisableCachingByDefault

/**
 * Finds the Kotlin/Native library a target really resolves for a coordinate, and reads it with
 * Kotlin's `klib` tool: the library info, or the ABI declarations that contain `--query`.
 *
 *     ./gradlew -q :shared:klibSearch --dependency io.ktor:ktor-client-core --target iosSimulatorArm64
 *     ./gradlew -q :shared:klibSearch --dependency io.ktor:ktor-client-core --target iosArm64 --query HttpClient
 *
 * The tool is `$KLIB`, else `klib` on the PATH, else `$KONAN_HOME/bin/klib`.
 */
@DisableCachingByDefault(because = "Reads the current dependency resolution; not worth caching.")
abstract class KlibSearchTask : DefaultTask() {
  private lateinit var configurationContainer: ConfigurationContainer
  private lateinit var projectPath: String

  fun configureFrom(project: Project) {
    configurationContainer = project.configurations
    projectPath = project.path
  }

  @get:Input
  @get:Option(option = "dependency", description = "The library as group:artifact; the version is the one the target resolves.")
  abstract val dependency: Property<String>

  @get:Input
  @get:Option(option = "target", description = "Kotlin/Native target as the build names it, e.g. iosSimulatorArm64.")
  abstract val target: Property<String>

  @get:Input
  @get:Optional
  @get:Option(option = "configuration", description = "Resolvable configuration. Default: <target>CompileKlibraries.")
  abstract val configuration: Property<String>

  @get:Input
  @get:Optional
  @get:Option(option = "query", description = "Print the ABI declaration lines that contain this text.")
  abstract val query: Property<String>

  @get:Input
  @get:Option(option = "limit", description = "Maximum ABI lines to print; 0 prints all. Default: 20.")
  abstract val limit: Property<Int>

  @get:Input
  @get:Option(option = "resolve-only", description = "Print one 'KLIB <json>' line per resolved library and do not run the klib tool.")
  abstract val resolveOnly: Property<Boolean>

  init {
    limit.convention(20)
    resolveOnly.convention(false)
    outputs.upToDateWhen { false }
    notCompatibleWithConfigurationCache("Resolves the selected configuration when it runs.")
  }

  @TaskAction
  fun search() {
    val libraries = resolve()
    if (resolveOnly.get()) {
      libraries.forEach { logger.quiet("KLIB ${it.json()}") }
      return
    }
    if (libraries.isEmpty()) {
      throw GradleException("No KLib for ${dependency.get()} in $projectPath:${configurationName()}; check the target dependency graph.")
    }
    val needle = query.orNull?.takeUnless { it.isEmpty() }
    val tool = klibTool()
    var matches = 0
    val maximum = limit.get()
    for (library in libraries) {
      logger.quiet("=== KLIB: ${library.coordinate} ${library.variant} ${library.file.absolutePath}")
      if (tool == null) continue
      if (needle == null) {
        run(tool, "info", library.file) { logger.quiet(it) }
      } else {
        run(tool, "dump-abi", library.file) { line ->
          if (!line.trimStart().startsWith("//") && needle in line) {
            matches++
            if (maximum == 0 || matches <= maximum) logger.quiet(line)
          }
        }
      }
    }
    if (tool == null) {
      val wanted = if (needle == null) "print the library info" else "search the ABI"
      val message = "Set KLIB to the Kotlin/Native bin/klib executable to $wanted."
      if (needle != null) throw GradleException(message)
      logger.quiet(message)
      return
    }
    if (needle == null) return
    if (matches == 0) throw GradleException("No ABI declaration line matched '$needle'; omit --query for the library info.")
    if (maximum != 0 && matches > maximum) logger.quiet("... ${matches - maximum} more; narrow --query or pass --limit 0")
  }

  private fun configurationName(): String = configuration.orNull ?: (target.get() + "CompileKlibraries")

  private fun resolve(): List<Library> {
    val name = configurationName()
    val selected =
      configurationContainer.findByName(name)
        ?: throw GradleException("Configuration '$name' was not found. Run $projectPath:resolvableConfigurations.")
    val native = konanTarget(target.get())
    val key = selected.attributes.keySet().find { it.name == TARGET_ATTRIBUTE }
    val requested = key?.let { selected.attributes.getAttribute(it) }?.toString()
    if (requested != native) {
      throw GradleException("$projectPath $name requests $TARGET_ATTRIBUTE=$requested, not $native")
    }

    val coordinate = dependency.get().trim()
    val resolution = selected.incoming.resolutionResult
    val owners = mutableSetOf<ComponentIdentifier>()
    resolution.allComponents.forEach { component ->
      val id = component.id
      if (id is ModuleComponentIdentifier && "${id.group}:${id.module}" == coordinate) {
        owners += id
        // A multiplatform root publishes the target's files in another component.
        component.variants.forEach { variant -> variant.externalVariant.ifPresent { owners += it.owner } }
      }
    }
    resolution.allDependencies.filterIsInstance<UnresolvedDependencyResult>().firstOrNull { result ->
      val wanted = result.requested
      wanted is ModuleComponentSelector && "${wanted.group}:${wanted.module}" == coordinate
    }?.let { throw GradleException("Cannot resolve $coordinate in $name", it.failure) }

    val artifacts =
      selected.incoming.artifactView {
        lenient(true)
        componentFilter { it in owners }
      }.artifacts
    val libraries =
      artifacts.artifacts
        .filter { it.file.name.endsWith(".klib") || File(it.file, "default/manifest").isFile }
        .map { Library(it.file, it.id.componentIdentifier.displayName, it.variant.displayName) }
    if (libraries.isEmpty() && owners.isNotEmpty() && artifacts.failures.isNotEmpty()) {
      throw GradleException("Cannot inspect $coordinate in $name", artifacts.failures.first())
    }
    return libraries
  }

  private fun klibTool(): File? {
    val named = System.getenv("KLIB")?.takeUnless { it.isBlank() }
    val candidates =
      if (named != null) {
        listOf(File(named)) + onPath(named)
      } else {
        onPath("klib") + listOfNotNull(System.getenv("KONAN_HOME")?.let { File(it, "bin/klib") })
      }
    return candidates.firstOrNull { it.isFile && it.canExecute() }?.absoluteFile
  }

  private fun onPath(name: String): List<File> =
    System.getenv("PATH").orEmpty().split(File.pathSeparator).filter { it.isNotEmpty() }.map { File(it, name) }

  private fun run(tool: File, command: String, library: File, line: (String) -> Unit) {
    val process = ProcessBuilder(tool.path, command, library.absolutePath).redirectErrorStream(true).start()
    process.inputStream.bufferedReader().useLines { it.forEach(line) }
    val status = process.waitFor()
    if (status != 0) throw GradleException("klib $command failed for $library (exit $status)")
  }

  private class Library(val file: File, val coordinate: String, val variant: String) {
    fun json(): String =
      """{"path":${quote(file.absolutePath)},"coordinate":${quote(coordinate)},"variant":${quote(variant)}}"""

    private fun quote(text: String): String = buildString {
      append('"')
      for (character in text) {
        when {
          character == '"' || character == '\\' -> append('\\').append(character)
          character < ' ' -> append("\\u%04x".format(character.code))
          else -> append(character)
        }
      }
      append('"')
    }
  }

  private companion object {
    const val TARGET_ATTRIBUTE = "org.jetbrains.kotlin.native.target"

    /** iosSimulatorArm64 -> ios_simulator_arm64, androidNativeArm64 -> android_arm64. */
    fun konanTarget(target: String): String =
      target.replace(Regex("(?<=[a-z0-9])(?=[A-Z])"), "_").lowercase().replace("android_native_", "android_")
  }
}
