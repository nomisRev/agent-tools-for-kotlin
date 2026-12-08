---
name: android-cli
description: Build, run and inspect the Android app with the Kotlin Toolchain, Android CLI and adb; use for emulator setup or device-specific verification.
---

# Android CLI

Verification scope: [evidence matrix](../../verification/EVIDENCE.md).

Written against: toolchain 0.14.0.

Android CLI 1.0 (`android`), Android SDK at `~/Library/Android/sdk`, Kotlin Toolchain 0.14.0.

## Rules

- Build with `tack build android`; `adb` is not on `PATH` by default.
- Drive the device with `tack device` (`up`, `wait`, `tap`, `type`, `tree`, `rotate`, `kill`,
  `keyboard`, `down`); every step waits for its target, so no sleeps and no hand-written adb.
- The server runs on the host (`tack stack up`). A debuggable build calls `http://localhost:8080`, and
  `adb reverse tcp:8080 tcp:8080` (part of `tack device up`) maps the device's loopback to it.
  Loopback needs no permission and no grant; the manifest declares `INTERNET` only.
- There are no Android tests; Android-specific behaviour is checked on a device, presenter logic in
  `tack test shared`.

## Read when

| When you are … | Read |
|---|---|
| checking the SDK, devices or adb, or building the APK | [environment-and-build](references/environment-and-build.md) |
| running or driving the app on a device, reaching the server from it, or an emulator will not start | [run-on-emulator](references/run-on-emulator.md) |
| deciding or reporting what a device must show, and what was verified | [device-checks](references/device-checks.md) |
| considering tests on Android | [tests-on-android](references/tests-on-android.md) |
