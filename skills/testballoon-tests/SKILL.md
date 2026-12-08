---
name: testballoon-tests
description: Configure, write and run flat TestBalloon suites with tack test and reusable test DSLs.
---

# TestBalloon tests

Verification scope: [evidence matrix](../../verification/EVIDENCE.md).

Written against: testballoon 1.2.0, toolchain 0.14.0.

TestBalloon 1.2.0 with Kotlin Toolchain 0.14.0 and Kotlin 2.5.0-RC. Run on the JVM (`api`, `server`,
`app/shared`) and on the iOS simulator (`api`, `app/shared`). Assertions are `kotlin.test`.
Documentation: https://infix-de.github.io/testBalloon/latest/.

## Rules

- A suite is a top-level `val Name by testSuite { }`, flat, one per file. No classes, `@Test`,
  `runTest` or `runBlocking`; test bodies are `suspend` lambdas.
- The suite body only registers tests: no IO, no containers, no shared mutable variables.
- A test passes alone, beside any other test and in any order. The server's suites run
  concurrently (`postgres-testcontainers`); a suite is not made sequential to repair a test.
- Run tests only with `tack test`, never `./kotlin test`.

## Running

| Want | Run |
|---|---|
| Every test of a module | `tack test server` |
| One suite | `tack test server UsersTest` |
| The tests of a suite whose name contains a word | `tack test server UsersTest login` |
| Tests in any suite whose name contains a word | `tack test server '*' article` |
| Another platform | `tack test api -p iosSimulatorArm64` |
| Several modules, one block each | `tack test api,server,shared`, or `tack test all` for every module with tests |
| Is it flaky? | `tack test shared -n 10`: one line per run, then each failing test with its count |
| Lines of the log | `tack test server -g 'stream opened'` after the run; `tack test server -L -g 'Caused by'` reads the last log again without a run, `-F` the last failed run's (kept until the next failure) |

## Not used

`@Test` classes, `runTest`, JUnit lifecycle annotations, mocking libraries, nested suites, Kotest
assertions. A compartment only for a test that needs the whole JVM (`postgres-testcontainers`).

## Read when

| When you are … | Read |
|---|---|
| adding TestBalloon to a module, or suites are not found | [references/setup.md](references/setup.md) |
| writing a suite, or looping a test over cases | [references/writing-tests.md](references/writing-tests.md) |
| sharing set-up between tests, or using `raised { }` in an assertion | [references/dsls.md](references/dsls.md) |
| reading a `tack test` result or failure, or installing the wrapper | [references/running.md](references/running.md) |
| changing selection, the report, or hitting a JUnit incompatibility | [references/runner.md](references/runner.md) |

Assets: [assets/TestReport.kt](assets/TestReport.kt) is the per-module report that `tack test`
reads.
