---
name: kotlin-toolchain-project
description: Bootstrap and configure Kotlin Toolchain modules, catalogs, targets and compiler settings; build and inspect dependencies without Gradle.
---

# Kotlin Toolchain project

Verification scope: [evidence matrix](../../verification/EVIDENCE.md).

Written against: toolchain 0.14.0.

Verified with Kotlin Toolchain 0.14.0 (defaults Ktor 3.6.0, JDK 25, JUnit 5). The project sets
Kotlin 2.5.0-RC and its compiler flags in `kotlin-2.5.module-template.yaml`, which every module
applies; the IDE needs the `-XXLanguage` lines too (references/modules.md). Documentation:
https://kotlin-toolchain.org/0.14/; print resolved settings with `./kotlin show settings -m <module>`.

## Rules

- Never write a version in `module.yaml`; every third-party version is in `libs.versions.toml`.
- Always pass `-m <module>`; a build of the whole project compiles and links every native target.
- Run tests only through `tack test`; after changing `api`, run `tack build api server shared`.
- Give each module its own root package; keep the project list sorted.
- Do not label an unrun snippet as verified.

## Commands

| Want | Run |
|---|---|
| Compile modules, errors as `file:line:column: error: message` | `tack build server`, `tack build api server shared`, `tack build shared -p jvm` |
| The toolchain's full output of a build | `build/kb/<modules>.log`, written by `tack build` |
| Test one module | `tack test server` |
| Shared tests on the JVM | `tack test api`, `tack test shared` |
| Shared tests on iOS | `tack test api -p iosSimulatorArm64` |
| Run the server | `tack stack up`; by hand `docker compose up -d --wait`, then `<NAME>_ENV=dev ./kotlin run -m server` |
| Run and drive the desktop app | `compose-hot-reload-mcp` |
| Run the Android app | `android-cli` |
| Pass a JVM argument to the run | `./kotlin run -m server --jvm-args=-Dname=value` |
| See what a setting is called or resolves to | `./kotlin show settings -m server` |
| See the dependency graph | `./kotlin show dependencies -m server` |
| See where one library comes from | `./kotlin show dependencies -m server --filter=com.zaxxer:HikariCP` |
| List the main compile dependencies of a target | `tack dep list -m <module> -p <platform> --scope compile --exclude-tests` |
| Trace a target's request for a library | `./kotlin show dependencies -m <module> -p <platform> --scope compile --filter <group:artifact>` |

- `tack test server` needs a running Docker daemon (`docker info`); see
  `postgres-testcontainers`.
- Tests run through `tack test`, which selects suites and tests and prints only failures
  (`testballoon-tests`).
- `tack build shared` compiles every platform of the app's shared code and of `api`; run it after
  changing `api` to know the app still compiles.

## Not verified

Publishing, and running on an iOS device (Android: `android-cli`). Check the documentation before
relying on them.

## Read when

| When you are … | Read |
|---|---|
| starting an application in a new directory (`tack init`) | [bootstrap](references/bootstrap.md) |
| creating `project.yaml`, module directories or packages | [files](references/files.md) |
| writing or changing the `api` or `server` `module.yaml` | [modules](references/modules.md) |
| adding or bumping a dependency version | [version-catalog](references/version-catalog.md) |
| wanting readable compile errors | `tack build`, in the Commands table above |
