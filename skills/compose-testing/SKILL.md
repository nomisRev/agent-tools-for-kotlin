---
name: compose-testing
description: Test presenter sequences with Molecule, Turbine and MockEngine; test Compose screens and measured recomposition behavior.
---

# Testing the app

Verification scope: [evidence matrix](../../verification/EVIDENCE.md).

Written against: molecule 2.2.0, toolchain 0.14.0.

Tests are TestBalloon suites (`testballoon-tests`). Presenter tests are common code in
`app/shared/test/` and run on the JVM and the iOS simulator. UI tests are in `app/shared/test@jvm/`
and run on the JVM with Compose's desktop renderer, off screen.

| Subject | Test |
|---|---|
| What a presenter does with events and server answers | presenter test, the default |
| That a screen shows a model and sends the right events | UI test of the stateless screen |
| That a composable skips | UI test with a composition counter |
| The server's behaviour | not here: `ktor-endpoint-tests` |

Most logic is in presenters, so most tests are presenter tests. They need no UI.

## Rules

- Drive the real presenter with `moleculeFlow` and Turbine against MockEngine; no fake API layer.
- Wait on deferred gates and awaited emissions, never on sleeps or `delay`.
- Confine presenter tests to one thread, or iOS runs flake.
- Test the stateless screen with a constructed model and a list that records events.

## Not used

A mocking library, fake repositories or API interfaces (there is no such layer to fake), `delay`
or sleeps, screenshot tests, tests of a ViewModel.

## Read when

| When you are … | Read |
|---|---|
| writing a presenter test, or one is flaky on iOS or misses an in-flight state | [references/presenter-tests.md](references/presenter-tests.md) |
| testing a screen's nodes and events, or a screen together with its presenter | [references/ui-tests.md](references/ui-tests.md) |
| asserting that a composable skips or an edit recomposes only one field | [references/recomposition.md](references/recomposition.md) |
