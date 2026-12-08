# First-slice Android lifecycle gate

Run as soon as the reference application has registration/sign-in and one editable authenticated
screen. This is a release gate for that slice, not evidence that the checks already passed.
`Update` end-to-end coverage belongs to that application's API/persistence tests.

Current prerequisites (2026-11-14): create the application modules; provision an emulator image
or connect a physical device. `amper-37` references an absent Android 37.0 Google APIs arm64 image.
Installing it is a large download: obtain approval under AGENTS.md before doing so. Then use
`android-cli` to build, install, launch, read semantics and capture screenshots.

| Scenario | Observe and record |
|---|---|
| Cold launch and network | The app reaches the host server at its own `localhost:8080` through `adb reverse` (`tack device up`), with `INTERNET` as its only permission; signed-out screen loads; no crash |
| Immediate type/submit | Final keystroke is in the submitted request; no stale form value or dropped text |
| Duplicate submit | Hold the server response using a development/test gate; two submits create one write |
| Rotate while submitting | Request is not duplicated, UI remains usable, result reaches the current screen/callback |
| Navigate away and back | Per-entry state and cancellation follow the declared policy; no stale navigation callback |
| Background and resume | In-flight result and loading/error states remain coherent |
| Process recreation | Restore only intended non-secret state; distinguish this from rotation; document session policy |
| Sign out during request | A late response cannot restore the old session or show another user's data |
| Delayed prefill/reset | Old load results do not overwrite newer edits; explicit reset updates all field buffers |
| Keyboard/compact layout | Focus and submit controls remain reachable; no clipping or lost text with IME visible |

Use deterministic response gates rather than arbitrary sleeps. Capture server request/write counts
for duplicate-write checks; screenshots alone cannot prove that only one request was issued.
Restore emulator rotation/other settings changed by the test and stop only processes it started.

Add each result to EVIDENCE.md with the app revision (or source fingerprints if no Git revision),
SDK/system image, commands, observations, and screenshots/logs with credentials redacted. Failed
cases need a regression test at the lowest layer that reproduces the cause, plus a device recheck.
