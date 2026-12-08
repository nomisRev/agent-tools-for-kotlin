# What to check on a device

Applies when you decide or report what a device must show, and what was verified.

**Verified here:** the checks below with `tack device` on the emulator `amper-37` (API 37),
against the real server: `verification/evidence/2026-11-15-android-loopback/` (`device-checks.log`
is the transcript), and for the stored session
`verification/evidence/2026-11-15-session-persistence/device.log`. **Not verified:** a physical
device over USB.

These are the things only a device shows; each is a short `tack device` chain:

| Check | Steps | Passes when |
|---|---|---|
| Reaching the host | `up fresh`, sign up through the form | `tack stack log server -g 'POST /api/users'` shows `201 Created`; `dumpsys package` lists `INTERNET` as the only requested Android permission |
| Rotation | type into a form without sending, `rotate landscape`, `rotate portrait` | the same screen with the typed text; the server log shows no reload and no new stream |
| Process recreation | open a screen below the root, `kill`, `launch` | the same screen, signed in: the saved back stack and the stored session meet. `tack stack log server -g 'POST /api/'` shows `/api/sessions/refresh` before the screen's call |
| A new process | `stop`, `launch` | signed in at the root (force-stop discards the back stack, not the session); after signing out, the sign-in screen |
| What is stored | `adb shell run-as gavel.android ls files`; `adb exec-out run-as gavel.android cat files/session \| grep -a -q <email> && echo yes \|\| echo no` | the file `session` exists while signed in and is gone after signing out; it contains neither the email nor `refreshToken`. Print yes or no, never the bytes |
| Keyboard | `tap` a field, `keyboard shown`, `bounds` of the field and of the submit button | both lie above the keyboard's top edge. On Gavel's bid form the button is covered: `keyboard hide` before `tap place-bid` |

What a presenter decides is not a device check and is tested in `app/shared/test`: a second
submit while one is in flight (`SignUpTest`, `BidTest`, `ProfileTest`), a retry of an unanswered
bid (`BidTest`, `LiveTest`), an answer that arrives after signing out (`SessionTest`), what a form
shows before and after its data loads and when a live update arrives while typing (`ProfileTest`,
`LiveTest`).

Write the transcript of a device check to `verification/evidence/<date>-<what>/`, with passwords
and tokens redacted, and the server log lines that prove the requests.
