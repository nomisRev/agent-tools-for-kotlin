# Commands

Applies when you build, test or run the app modules, or need to know what was verified.


| Want | Run |
|---|---|
| Compile the shared app code for every target | `tack build shared` |
| Fast compile check | `tack build shared -p jvm` |
| Presenter and UI tests | `tack test shared` |
| Presenter tests on iOS | `tack test shared -p iosSimulatorArm64` |
| Run the desktop app with PostgreSQL and the server | `tack stack up desktop` (`tack stack down` stops all) |
| Run only the desktop app (server running, see `ktor-service-lifecycle`) | `./kotlin run -m desktop` |
| Build the Android app | `tack build android` |

`./kotlin run -m desktop` starts the app under Compose Hot Reload with a dev-tools process next
to it. An agent can inspect and drive the running app (`compose-hot-reload-mcp`). The Android app
is installed and inspected with the Android CLI (`android-cli`).

## Verified and not verified

Gavel was installed and run on an API 37 emulator (`amper-37`, `FINDINGS.md` slice 1, evidence in
`build/run/android/`, which does not survive a clean) and its calls reached the server there.

Not verified: an iOS app project (`ios/app`) around `app/shared`, Compose resources (`settings.compose.resources`), web targets, and release builds.
