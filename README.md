# tack

Gear for coding agents in Kotlin projects: a command, skills and agent roles shared by every
project instead of copied into each.

```sh
ln -s "$PWD/bin/tack" ~/.local/bin/tack   # once per machine
tack                                      # the verbs
tack init <directory> <name> [--web] [--link]
```

See [AGENTS.md](AGENTS.md) for the layout and the checks.

## Reference projects

The [Gavel KMP application](examples/gavel) and [Tally web application](examples/tally)
preserve the experiments at revisions `48b5dc8` and `3dc74d9`. Paths such as
`app/shared/test` in skills about Gavel are relative to its example directory.
Each example has its own `project.yaml` and `tack.toml`. From that directory run
`tack skills sync` to install its selected skills, then `tack build all`.
The [evidence matrix](verification/EVIDENCE.md) records which targets have been exercised.

## Targeted checks

Use `tack build <module> -p <platform>` or `tack test <module> -p <platform>` for a target-specific result. On Toolchain, an explicit build checks every requested module/platform pair against `show modules --fields=name,platforms`. A native build is not a simulator test or a device observation.

`tack test all` selects modules, not every platform. On Toolchain, a module with only `test@…` sources requires an explicit platform. On Gradle, an unrecognized multiplatform layout cannot fall back to a JVM task for a non-JVM request. Tests read XML only for observed tasks (including Gradle cache hits), never as proof that a device was freshly exercised. Use `--inspect` for historical XML.

Explicit targets have separate logs; pass the same `-p` when using `tack test -L` or `-F`. Logs are last-run diagnostics, not immutable evidence for simultaneous invocations on the same target.

## Inspecting a Gradle project

```sh
tack dep jar compileClasspath -m services/api --kind method --query decode
tack dep jar my-library -m services/api --kind type --query Receipt
tack dep jar /tmp/library.jar --kind bytecode --query com.example.Receipt
tack test --inspect --module api --name receipt --lines 0
```

`tack dep jar --help` lists query kinds and visibility, signature and transitive options.
The module defaults to the root. The dependency can also be a Maven coordinate or
a version-catalog alias. Inspection uses the project's Gradle wrapper or an installed Gradle.
`tack test --inspect` reads existing XML across test tasks, including custom build directories.
Direct Gradle callers can opt into quiet test summaries with
`--init-script <tack>/libexec/gradle-inspection/inspect-test.init.gradle.kts`.
The scripts derive from agent-tools-for-kotlin revision `814f912` under Apache-2.0.

For a dependency resolution question, find the consumer's resolvable configuration and
inspect selection on that configuration. For a producer in the same build, inspect its
outgoing variants to compare the offered attributes with the consumer's requirements.

```sh
./gradlew :consumer:resolvableConfigurations
./gradlew :consumer:dependencyInsight --configuration <configuration> --dependency <group:name> --all-variants
./gradlew :producer:outgoingVariants
```

`tack dep jar` labels an explicit file, a project configuration, or detached resolution.
A detached lookup shows the API in a separately resolved dependency. A classpath fallback
reports the configuration that provided its matches.

On Kotlin Toolchain, `tack dep list -m <module> -p <platform> --scope compile --exclude-tests`
lists the coordinates for that platform's main compilation. To see the paths to one library,
run `./kotlin show dependencies -m <module> -p <platform> --scope compile --filter <group:name>`.
The default `dep list` spans all scopes including tests. Source search and `javap`
inspect common/JVM source JARs and JVM bytecode respectively.

## Inspecting a Kotlin/Native library

```sh
tack dep klib ./library.klib --query doubleValue
tack dep klib org.jetbrains.kotlinx:kotlinx-coroutines-core -m shared -p iosSimulatorArm64 --query 'kotlinx.coroutines/delay('
```

Set `KLIB` to the Kotlin/Native distribution's `bin/klib`, put it on `PATH`, or set
`KONAN_HOME`. A path accepts a packed or unpacked library. A coordinate requires a module
and target. Tack checks the binary's native target and uses `klib dump-abi` for literal queries.
Omit `--query` to see library information. For a custom Gradle compilation, pass its
resolvable `--configuration` explicitly.

## IDE CLI

Use `tack ide search --path issues --query DEBUG` with the IDE CLI installed.
A complete exact miss with one to three in-scope candidate files triggers a case-insensitive
lookup in the same scope. The attempt ID and exit code go to stderr with the backend diagnostics.
Pass `--retry-of <id>` before the command when retrying a failed launch.
`tack ide attempts` reads the project's local journal. Each model-requested launch has one
attempt with separate results for its backend calls. The IDE's own `ide analyze` report
covers native invocations and hooks. Raw `ide` calls bypass Tack's journal.

See [harness experiments](verification/experiments.md) for the next replays.
