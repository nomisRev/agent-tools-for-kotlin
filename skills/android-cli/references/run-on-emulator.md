# Run on an emulator

Applies when you run or drive the app on an emulator or device, reach the server from it, or the emulator will not start.


```
tack stack up && tack stack seed ada      # PostgreSQL and the server on the host
tack device up                               # emulator if no device, tack build android, install, adb reverse, launch
tack device up fresh                         # the same after an uninstall: no app data, no grants
tack device tap to-sign-up && tack device type username dora \
  && tack device type password 'correct horse' && tack device keyboard hide \
  && tack device tap submit && tack device wait 'Signed in as dora'
tack device tree                             # one line per node: tag | text | bounds
tack device rotate landscape                 # or portrait
tack device scroll down                      # one swipe; a node that is only a strip at the edge cannot be tapped
tack device kill && tack device launch    # process death with saved state, then restore
tack device keyboard                         # "shown <top edge y>" or "hidden"
tack device bounds place-bid                 # left top right bottom
tack device shot build/run/listing.png
tack device down                             # removes the port mapping; stops the emulator only if `up` started it
```

The header of `tack device` lists every command. A target is a test tag, otherwise an exact
text. A step that does not reach its target prints one `FAILED: ...` line and exits 1.

## Reaching the server

- A debuggable build's base URL is `http://localhost:8080`: the device itself.
  `adb reverse tcp:8080 tcp:8080` maps that port to the host; `adb reverse --list` shows the
  mapping, and `tack device up` sets it on every run. Tested on the emulator; a physical device
  over USB was not tested.
- Loopback needs no permission on API 37: the app requests `INTERNET` only
  (`adb shell dumpsys package gavel.android`, "requested permissions"). A private address such as
  the emulator's host alias `10.0.2.2` does need `android.permission.ACCESS_LOCAL_NETWORK`,
  declared and granted, so the app does not use it.
- Plain http is allowed for `localhost` and `127.0.0.1` only, by
  `app/android/res/xml/network_security_config.xml` (`compose-app-modules`). A build that is not
  debuggable does not call localhost at all.
- Without the mapping, or without the server, the app shows "No connection".
- `toybox nc` against Netty prints nothing even when the request arrives; read
  `build/run/server.log`.

## What `tack device` relies on

- `MainActivity` sets `testTagsAsResourceId` on the root, so a Compose test tag is the node's
  `resource-id` in `android layout`. That semantics property exists on Android only.
- `android layout` waits for the UI to be idle and lists what is on screen: a node scrolled out of
  view or covered by the keyboard is absent (seen for the bid button under the keyboard). Its
  first output on a device is prefixed by "Installing layout instrumentation server...". It exposes
  password text; `tree` prints `<password>` instead.
- `adb shell input text` sent before the tapped field has focus loses its first characters. `type`
  waits for the node's `FOCUSED` state and the keyboard, and afterwards until the field holds the
  text. It clears the field with select-all and delete (`input keycombination KEYCODE_CTRL_LEFT
  KEYCODE_A`, then `KEYCODE_DEL`), whatever its length. `input text` reads `%s` as a space and has
  no escape for it: a space is sent as `%s`, and a literal `%s` as two texts, `…%` and `s…`.
  It sends printable ASCII only; `type` refuses anything else.
- The keyboard is read from `adb shell dumpsys window`, the `InsetsSource ... type=ime` line
  (`frame=[left,top]...`, `visible=true|false`); anything else is a failure, not "hidden". Back
  closes a shown keyboard without navigating; `keyboard hide` sends it only then.
- `am kill` kills only a process in the background, so `kill` presses Home first. `launch` uses the
  launcher intent, which brings the saved task back; `stop` (`am force-stop`) discards it.
- Rotation is `settings put system user_rotation 0|1` with `accelerometer_rotation 0`; `down` sets
  auto-rotate back to what it was.
- `android install --apks=...` installs without launching; `android run` installs and starts the
  activity.
- Every adb and Android CLI call names one device (`-s`, `--device=`): the only one connected, or
  `ANDROID_SERIAL`; with several and no `ANDROID_SERIAL` every command fails. Each call is ended
  after a limit (30 s for adb, 60 s for the CLI), so a hanging device fails the step.
- `down` stops the emulator only when `up` started it and it is still that emulator
  (`build/run/device.emulator` holds its name and serial).
- `adb` is taken from `PATH`, else `$ANDROID_HOME/platform-tools`, else
  `~/Library/Android/sdk/platform-tools`.
- A snapshot boot that leaves adb unresponsive: `android emulator start <name> --cold`.

## When the emulator does not start

`android emulator start` printing "Emulator process has exited early" means: read
`~/.android/<name>/emulator.log`.

| In the log | Cause | Fix |
|---|---|---|
| "system-images/android-NN/.../ is not a valid directory", "Cannot find AVD system path" | the device's system image is not installed | `android sdk install "system-images;android-NN;google_apis;arm64-v8a"`, with the path the log names; ask before a download this large |
