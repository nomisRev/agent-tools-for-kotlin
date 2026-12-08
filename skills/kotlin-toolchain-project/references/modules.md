# Module files

Applies when writing or changing the api or server module.yaml and their dependencies or settings. Kotlin Toolchain 0.14.0 (defaults Ktor 3.6.0, JDK 25; the project sets Kotlin 2.5.0-RC in `kotlin-2.5.module-template.yaml`); a module is addressed on the command line by its directory name.

## Modules

```yaml
# api/module.yaml
product:
  type: kmp/lib
  platforms: [jvm, android, iosArm64, iosSimulatorArm64]

apply:
  - ../kotlin-2.5.module-template.yaml

dependencies:
  - $libs.arrow.core: exported
  - $kotlin.serialization.json: exported
  - $libs.spine.api: exported        # with typed endpoints (spine-endpoints); not for pages alone

test-dependencies:
  - $libs.testballoon.framework.core

settings:
  kotlin:
    serialization: enabled
    optIns: [arrow.core.raise.ExperimentalRaiseAccumulateApi]

test-settings:
  kotlin:
    compilerPlugins:
      - id: de.infix.testBalloon
        dependency: $libs.testballoon.compiler.plugin
```

Every module applies the project's Kotlin template, which sets the version and the compiler flags
once (copy it from the harness root; the app modules apply it as `../../kotlin-2.5.module-template.yaml`):

```yaml
# kotlin-2.5.module-template.yaml
settings:
  kotlin:
    version: 2.5.0-RC
    freeCompilerArgs:
      - -Xfull-value-classes
      - -Xexplicit-context-arguments
      - -Xreturn-value-checker=full
      - -Xname-based-destructuring=complete
      - -Xcontext-sensitive-resolution
      - -Xcollection-literals
      - -Xcompanion-blocks-and-extensions
      - -Xwarning-level=RETURN_VALUE_NOT_USED:error
      - -XXLanguage:+FullValueClasses
      - -XXLanguage:+CompanionBlocksAndExtensions
      - -Xwarning-level=RETURN_VALUE_NOT_USED_COERCION:error
      - -Wextra
      - -Xwarning-level=UNREACHABLE_CODE:error
      - -Xwarning-level=UNCHECKED_CAST:error
      - -Xwarning-level=REDUNDANT_ELSE_IN_WHEN:error
```

The build accepts the `-X` forms alone. IntelliJ reads the two `-XXLanguage` lines: without
`-XXLanguage:+FullValueClasses` and `-XXLanguage:+CompanionBlocksAndExtensions` it reports false
errors on multi-field value classes and companion blocks. Keep every line. What the flags
enable: `-Xfull-value-classes` (value classes with several fields), `-Xexplicit-context-arguments`
(collaborators passed by name), `-Xreturn-value-checker=full` with the `RETURN_VALUE_NOT_USED`
error (an unused result does not compile), `-Xname-based-destructuring=complete`,
`-Xcontext-sensitive-resolution` (unqualified `when` branches), `-Xcollection-literals`
(`[a, b]`) and `-Xcompanion-blocks-and-extensions` (`companion { }`). `-Wextra` turns on the
extra checks; four warnings are errors on top of it: a result dropped by coercion to `Unit`
(`RETURN_VALUE_NOT_USED_COERCION`), `UNREACHABLE_CODE`, `UNCHECKED_CAST` and
`REDUNDANT_ELSE_IN_WHEN` (an `else` over a `when` that already lists every case).

The app modules (`app/shared`, `app/desktop`, `app/android`) are in `compose-app-modules`.

```yaml
# server/module.yaml
product: jvm/app

apply:
  - ../kotlin-2.5.module-template.yaml

dependencies:
  - //api
  - $libs.arrow.fx.coroutines
  - $libs.suspendapp
  - $libs.suspendapp.ktor
  - $libs.spine.server
  - $libs.spine.server.arrow
  - $libs.exposed.jdbc
  - $libs.exposed.kotlin.datetime
  - $libs.hikari
  - $libs.flyway.core
  - $libs.flyway.postgresql
  - $libs.postgresql
  - $libs.logback.classic
  - $ktor.server.netty
  - $ktor.server.contentNegotiation
  - $ktor.server.callLogging
  - $ktor.server.config.yaml
  - $ktor.serialization.kotlinx.json
  - $kotlin.serialization.json

test-dependencies:
  - $libs.testballoon.framework.core
  - $libs.spine.client
  - $libs.testcontainers.postgresql
  - $libs.exposed.migration.jdbc
  - $ktor.server.testHost
  - $ktor.client.contentNegotiation

settings:
  ktor: enabled
  jvm:
    mainClass: conduit.MainKt
  kotlin:
    serialization: enabled
    optIns:
      - arrow.core.raise.ExperimentalRaiseAccumulateApi
      - io.ktor.utils.io.ExperimentalKtorApi

test-settings:        # the same TestBalloon block as in api/module.yaml
```

This is what a new application with a typed API uses. The slice that needs more adds it:
`$libs.arrow.resilience` (a retry or a job's `Schedule`), `$ktor.server.auth.jwt`
(`ktor-jwt-auth`), `$ktor.server.sse` (streams). Tally's `server/module.yaml` is the same frame
for server-rendered pages: no Spine or content negotiation, and `$ktor.server.auth`,
`$ktor.server.sessions`, `$ktor.server.csrf` from its sign-in slice.

- `//api` is a module of this project, by its path from the project root.
- `: exported` puts a dependency on the compile classpath of every module that depends on this
  one. Export what appears in the module's public signatures.
- A module in a nested directory names another by relative path (`../../api`).
- `ktor-client-engine-defaults` (new in Ktor 3.6.0) brings the default engine of every platform:
  no `dependencies@jvm`/`dependencies@ios` blocks and no engine named in code. It is not in the
  `$ktor.*` catalog; declare it in `libs.versions.toml` without a version and the Ktor BOM supplies
  3.6.0.
- `$libs.flyway.postgresql` is `flyway-postgresql` in `libs.versions.toml`; dashes become dots.
- `ktor: enabled` provides the `$ktor.*` catalog and the Ktor BOM, in `kmp/lib` modules too.
  `serialization: enabled` applies the serialization plugin; the JSON library is the dependency
  `$kotlin.serialization.json` from the built-in `$kotlin.*` catalog (`: exported` in `api`).
- `test-settings` configures test compilation and test runs only. Every module with tests carries
  the TestBalloon block (`testballoon-tests`).
- `test-dependencies@jvm` and `dependencies@ios` apply to one platform.

