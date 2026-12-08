# Presenter tests

Applies when writing or debugging a test of a presenter with Molecule, Turbine and MockEngine.

Use `app.cash.turbine:turbine:1.2.1` with `moleculeFlow`. A test collects the presenter once;
all edits, submissions and retries run in that same instance. `Flow.test` works directly in a
suspending TestBalloon test; no `runTest` wrapper is needed.

```kotlin
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test as testFlow

@TestRegistering
fun TestSuite.signUp(
  name: String,
  respond: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
  script: suspend SignUp.() -> Unit,
) = test(name) {
  val client = HttpClient(MockEngine { respond(it) }) { conduitApi() }
  val events = Channel<SignUpEvent>(capacity = 16)
  val eventFlow = events.receiveAsFlow()
  val signedIn = mutableListOf<SessionResponse>()
  try {
    moleculeFlow(RecompositionMode.Immediate) {
      signUpPresenter(eventFlow, client = client) { signedIn += it }   // the context argument, by name
    }.testFlow {
      SignUp(events, this, signedIn).script()
    }
  } finally {
    events.close()
    client.close()
  }
}

class SignUp(
  private val events: Channel<SignUpEvent>,
  val models: ReceiveTurbine<SignUpModel>,
  val signedIn: List<SessionResponse>,
) {
  suspend fun send(event: SignUpEvent) { events.send(event) }
}
```

Confine the test to one thread, or iOS runs flake. Turbine collects on `Dispatchers.Unconfined` and
Molecule composes in the collector's context, so `withContext(limitedParallelism(1))` around the
collection confines nothing. Put `.flowOn(confined)` on the Molecule flow and `dispatcher = confined`
in the `MockEngine` config. A state that exists only while a call is in flight (`Loading`, `Saving`)
is not guaranteed to be emitted, because a fast answer replaces it before any composition sees it:
make the mock hold every answer behind a gate (`holding { }` in Gavel's
`app/shared/test/Scenario.kt`) and await in-flight states inside it. Evidence: before this, 7 of 10
iOS runs failed a test; after it, 22 consecutive clean runs (`FINDINGS.md`, slice 5).

A scenario starts with `models.awaitItem()`, sends an event, then asserts subsequent models.
For a multi-step test, keep the same `SignUp` receiver throughout:

1. Consume the initial editing model; submit a valid form snapshot.
2. Assert `Submitting`. Hold the mock response with a `CompletableDeferred` to make the
   in-flight state deterministic; send a duplicate submit and assert only one request started.
3. Release a conflict response and assert the field error.
4. Edit the field, consume the editing model, then submit the corrected snapshot.
5. Assert `Submitting`, release success, and assert the signed-in callback.

- Encode a sealed failure with its sealed type in the mock (`reply<UserConflict>(...)`); encoding
  the subclass drops the discriminator.
- With `RecompositionMode.Immediate`, changing a state that composition reads (a `LaunchedEffect`
  retry key) can emit one extra model equal to the previous; skip it with a predicate. Molecule emits
  nothing when a state write equals the current value.
- `expectNoEvents()`, or reading the recorded requests right after `send()`, proves nothing: events
  are handled asynchronously. Send a later probe event with an observable effect and await it. A test
  that ends with a second request still in flight passes on the JVM and fails on iOS ("Unconsumed events").

A presenter that takes a `Clock` gets a fixed one by name (`clock = testClock`). A presenter that
waits takes an Arrow `Schedule`: the test passes one that does not wait (`Schedule.recurs(5)`,
`Schedule.forever<StreamProblem?>()`, `Schedule.recurs(0)` for "never"), and `.log { }` on it
records each step. A policy's own timing is tested without a clock by stepping it:
`var step = schedule.step`, then `when (val decision = step(input)) { is Continue -> ...
decision.delay, decision.step; is Done -> ... }` (`waits` in Gavel's `app/shared/test/ListingTest.kt`).

Several values are asserted at once as bracket literals, expected and actual in the same order:
`assertEquals([true, false], [model.isSeller, model.canBid])`. Use `mapOf(a to b)` for maps.

Consume intermediate form models deliberately. Prefer exact assertions for state transitions;
if a helper skips models, name its predicate and let Turbine's timeout bound the wait. Do not use
`expectMostRecentItem` to skip a failure/submitting transition that the test is meant to verify.
`Flow.test` cancels collection and checks unconsumed events on exit. An infinite presenter does
not complete naturally; do not call `awaitComplete()`. Avoid blanket `cancelAndIgnoreRemainingEvents()`.

Use [standalone Turbines](https://github.com/cashapp/turbine) for callbacks when ordering matters.
Test the real presenter and the app's HTTP configuration against MockEngine; no fake API layer.
Cover success, every declared failure, local validation, timeout/offline, malformed responses,
undeclared statuses, retry after failure, duplicate submit and cancellation. Use deferred gates
and awaited emissions, not sleeps. Close every per-test client.
