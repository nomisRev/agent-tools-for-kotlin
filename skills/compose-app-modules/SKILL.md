---
name: compose-app-modules
description: Configure Compose Multiplatform shared, desktop and Android modules, dependencies and entry points under the Kotlin Toolchain.
---

# Compose app modules

Verification scope: [evidence matrix](../../verification/EVIDENCE.md).

Written against: toolchain 0.14.0, navigation3 1.2.0, lifecycle 2.11.0, molecule 2.2.0.

Kotlin Toolchain 0.14.0 with its default Compose Multiplatform 1.12.1. `app/shared` compiles for
JVM, Android, iOS (arm64 and simulator). The desktop app was run end to end against the server;
the Android app was built and installed on an API 37 emulator (`references/commands.md`); no iOS
app project exists yet. Every module applies `kotlin-2.5.module-template.yaml` (Kotlin 2.5.0-RC
and its experimental flags, `kotlin-toolchain-project`).

```
app/shared/    kmp/lib      everything: Graph, presenters, screens, navigation, client configuration
app/desktop/   jvm/app      main(): a window around App(graph)
app/android/   android/app  MainActivity: setContent { App(graph) }
```

All app code is common code in `app/shared/src/`. An entry-point module contains its entry point
and what only that platform can do: where the session is kept (`KeychainSessionStore.kt` on
desktop, `EncryptedFileSessionStore.kt` on Android).

## Rules

- Do not pin Compose artifacts in `libs.versions.toml`; the version is the toolchain's.
- Lifecycle and navigation artifacts are the `org.jetbrains.androidx` ones.
- The desktop needs `kotlinx-coroutines-swing`, or it fails at start-up.
- Create the Android `Graph` once per process, never in `onCreate` or composition.

## Read when

| When you are … | Read |
|---|---|
| editing `app/shared` `module.yaml`, the catalog, dependencies or the package layout | [shared](references/shared.md) |
| configuring the desktop entry point, or keeping a secret in the OS keychain | [desktop](references/desktop.md) |
| configuring the Android entry point, manifest or emulator networking, or keeping a secret on the device | [android](references/android.md) |
| building, testing or running the modules, or checking what was verified | [commands](references/commands.md) |
