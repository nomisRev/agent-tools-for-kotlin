# Environment

Applies when you check the SDK, devices or adb, or build the APK.

| Want | Run |
|---|---|
| SDK location, CLI version, devices | `android info` |
| Installed and available SDK packages | `android sdk list` |
| Install a package | `android sdk install <package>` |
| Virtual devices | `android emulator list` |
| Search the Android documentation | `android docs ...` |

`adb` is in `<sdk>/platform-tools` and is not on `PATH` by default:
`export PATH=$PATH:$HOME/Library/Android/sdk/platform-tools`.

## Build

```
tack build android
```

The debug APK is written to `build/tasks/_android_buildAndroidDebug/gradle-project-debug.apk`.
The module set-up is in `compose-app-modules`.
