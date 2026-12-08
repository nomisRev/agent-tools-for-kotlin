# Test runner internals

## How it works

Two parts, both small. Set them up once per project and once per module.

**The report, in Kotlin.** Copy [assets/TestReport.kt](../assets/TestReport.kt) into each module's
test sources and change the package, the module name and the root package:

```kotlin
class ModuleTestSession : TestSession(testConfig = TestConfig.executionReport(FailureSummary(module = "server", ownPackage = "conduit")))

class FailureSummary(private val module: String, private val ownPackage: String) : TestExecutionReport() {
  override suspend fun add(event: TestElement.Event) { ... }   // collects results, prints the block when the session finishes
}
```

- `TestConfig.executionReport` is TestBalloon's public hook for custom reports. The report runs
  inside the test run, so it needs no second process, and it is common code: the same file works
  on the JVM and on iOS.
- TestBalloon finds the one `TestSession` subclass of a test module by itself. A module may have
  only one; put other session-wide configuration in the same class.
- The block it prints starts with `=== TESTS` and ends with `=== END`. Change what a failure shows
  by editing `summary()` in that file, not the script.

**`tack test`.** It does what cannot be done from inside the test run:

- **Selects tests.** TestBalloon ignores JUnit's selectors; its engine says so in its source. It
  selects by the environment variable `TESTBALLOON_INCLUDE_PATTERNS`, which must be set before the
  run starts. `tack test server UsersTest login` sets it to `*UsersTest↘*login*`: a pattern is the path
  of a test (the suite's qualified name, `↘`, the test's name) with `*` as wildcard. Without the
  variable a run fails with "Test selectors for another test engine were detected, skipping".
  Never set it in `module.yaml`: a value there cannot be overridden.
- **Hides the toolchain's own output.** `./kotlin test` prints every stack trace in full, about
  200 lines per failure. The script sends all of it to the log file and prints only the block.
- **Reports when nothing ran**, with the toolchain's error lines.

Neither needs anything beyond what `./kotlin` already needs.

- `--include-classes` and `--include-test` of `./kotlin test` do not select TestBalloon tests, and
  JUnit fails the run with "ClassSelector resolution failed".
- The JUnit XML files in `build/reports/<module>/jvm/` contain no TestBalloon results, only empty
  entries for the JUnit engines. Do not look for results there.

