# Reading a run, and runner setup

Applies when interpreting `tack test` output or a failure, or installing the wrapper and report in a project.

Run tests with `tack test`, the script in the project root. Do not call `./kotlin test` directly. The
table of commands is in `SKILL.md`.

```
$ tack test server
=== TESTS server: 0 failed, 13 passed

$ tack test server
=== TESTS server: 1 failed, 13 passed
FAILED conduit.BrokenTest↘a failing database test
  AssertionFailedError: expected: <1> but was: <2>
    at conduit.BrokenTestKt$BrokenTest$2$1.invokeSuspend(BrokenTest.kt:7)
    at conduit.HarnessKt$database$1.invokeSuspend(Harness.kt:76)
rerun: tack test server BrokenTest 'a failing database test'
more: tack test server -F -g 'Caused by|Exception'   (the full output of this failed run)
=== TESTS server: 1 failed, 13 passed
```

- The first and the last line are the outcome, so `head` or `tail` on the output still keeps it.
  With several modules the last line is `=== ALL: ok` or `=== ALL: FAILED in <modules>`.
- After a failure, the lines above the last say what to run next. `rerun:` runs the failed test
  again, or its suite when every failure is in one; it is left out when failures are in several
  suites or not all named. `hint:` names a known cause (Docker not running). `more:` reads the full
  output, which also holds each full stack trace. It reads with `-F`: every failed run's log is
  also kept as `build/tb/<module>.failed.log` until the next failure, so a later passing run, or a
  rerun of one test, does not hide it.
- For a failure: the test's path, the exception and its message, and the stack frames in the
  project's own package that have a line number. Read those frames first. A failure that several
  tests share (Docker not running, say) is printed once, followed by `the same failure in N more:`
  and the first three of those tests.
- The exit code is 0 only when tests ran and none failed.
- "No test matched the pattern" means the suite or test name is misspelled.
- "none ran" means the report never started. The lines below it are the toolchain's errors:
  usually a compilation error with its file and line, or Docker not running.
- A multiplatform module (`api`, `shared`) runs on the JVM unless `-p` says otherwise, which also
  keeps the Android unit-test task out (`android-cli`).
- Everything else the run printed, with full stack traces, is in `build/tb/<module>.log`. Read it
  with the `more:` command when the project frames do not explain a failure.

## Runner setup

Copy [assets/TestReport.kt](../assets/TestReport.kt) into each module's test sources; change its
package, module name and root-package filter. The file declares a two-field `value class`, so the
module must compile with `-Xfull-value-classes` (the project's `kotlin-2.5.module-template.yaml`,
see `kotlin-toolchain-project`). A module has one `TestSession`; combine session configuration
there.

For selection internals, report customization and JUnit incompatibilities, read
[runner.md](runner.md). The wrapper and report are a pair; run the wrapper
checks in `verification/` when changing either.
