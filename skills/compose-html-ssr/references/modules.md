# Modules and libraries

Applies when creating the `web` and `browser` modules, giving the server the Compose compiler, or
adding the Compose HTML libraries. Kotlin Toolchain 0.14.0, Kotlin 2.5.0-RC.

## The catalog

```toml
# libs.versions.toml
[versions]
kotlin = "2.5.0-RC"                       # the version of kotlin-2.5.module-template.yaml
compose-runtime = "1.12.0"
compose-html-eap = "0.0.2+dev8"
kotlinx-browser-common-subset = "0.0.1+dev2"

[libraries]
compose-runtime = { module = "androidx.compose.runtime:runtime", version.ref = "compose-runtime" }
compose-html-core = { module = "org.jetbrains.compose.html.eap:html-core-eap", version.ref = "compose-html-eap" }
kotlinx-browser-common-subset = { module = "org.jetbrains.compose.html:kotlinx-browser-common-subset", version.ref = "kotlinx-browser-common-subset" }
compose-compiler-plugin = { module = "org.jetbrains.kotlin:kotlin-compose-compiler-plugin-embeddable", version.ref = "kotlin" }
```

The Compose compiler plugin is the one of the Kotlin version: one `kotlin` key serves both, and it
must equal `settings.kotlin.version` of the Kotlin template.

## The Compose template

Copy [compose-html.module-template.yaml](../assets/compose-html.module-template.yaml) to the
root. `web`, `browser` and `server` apply it after the Kotlin template; `api` does not.

- It adds the Compose compiler as a plain compiler plugin. Not `settings.compose: enabled`: that
  is Compose Multiplatform, which brings its own runtime and resources.
- IntelliJ does not see that plugin: it reports "Composable function call without Compose plugin"
  on every composable, while `tack build` compiles them. Tally's `server/module.yaml` adds
  `settings.compose: enabled` for the IDE alone; Kotlin Toolchain 0.14.0 then runs the module
  under Compose Hot Reload, so the server is started with `--no-compose-hot-reload`
  (`tack stack`). `web` and `browser` do not have it and show the errors in the IDE.
- The EAP is in JetBrains' `cmp/dev` repository. A module that names a repository loses the
  defaults, so the template lists Maven Central and Google as full URLs (`mavenCentral` as a word
  is not understood: resolution then fails on `kotlinx-coroutines-core-wasm-js`).

## The modules

```yaml
# web/module.yaml: the islands, compiled for the server and for the browser
product:
  type: kmp/lib
  platforms: [jvm, wasmJs]

apply:
  - ../kotlin-2.5.module-template.yaml
  - ../compose-html.module-template.yaml

dependencies:
  - $libs.compose.runtime: exported
  - $libs.compose.html.core: exported
  - $libs.kotlinx.browser.common.subset: exported
```

```yaml
# browser/module.yaml: the bundle; its name is the bundle's file name (browser.mjs, browser.wasm)
product: wasm-js/app

apply:
  - ../kotlin-2.5.module-template.yaml
  - ../compose-html.module-template.yaml

dependencies:
  - ../web
```

`server/module.yaml` applies both templates and adds `../web` to its dependencies; the three
Compose libraries reach it through `web`'s `exported`. `api` gets `platforms: [jvm, wasmJs]` so an
island can use the same values and rules as the server.

`project.yaml` lists `api`, `browser`, `server`, `web`. `tack build all` builds them; `tack build web` compiles
both platforms of the islands, which is the check after changing one.

## The Ktor library

`ktor-server-compose-html` (`respondComposeDocument`, `composeDocument`) is not published. Copy
[ComposeDocumentContent.kt](../assets/ComposeDocumentContent.kt) to
`server/src/io/ktor/server/compose/html/`; it keeps the library's package, so replacing the file by
the dependency later changes no import. It was also built from `mavenLocal` (add `- mavenLocal` to
the template's repositories after `./gradlew :ktor-server-compose-html:publishToMavenLocal` in
that project); the copy was chosen so a checkout builds without `~/.m2`.

## Not verified

The optional `org.jetbrains.compose.html.lowering` plugin of the library's examples is a Gradle
plugin and is not applied. TestBalloon on `wasmJs`, and a typed (Spine) call from an island, have
not been tried: check them with `tack dep` and a build before a brief relies on them.
