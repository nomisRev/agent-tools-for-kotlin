# Tests on Android

Applies when you consider running tests on Android.


There are none, on purpose for now.

- The UI is common code. Its tests run on the JVM with Compose's desktop renderer
  (`compose-testing`) and exercise the same composables Android shows.
- TestBalloon suites are not discovered by the toolchain's Android unit-test task: it reports
  "no tests were discovered" even with the include pattern set. `tack test` therefore runs shared
  modules on the JVM by default, and on iOS with `-p iosSimulatorArm64` (`testballoon-tests`).
- TestBalloon documents Android support (unit tests, instrumented tests, and Compose tests through
  JUnit 4 rules such as `createComposeRule()`), but through its Gradle plugin, which this project
  does not have.
- Until that changes, Android-specific behaviour is checked on a device with the three points
  above.
