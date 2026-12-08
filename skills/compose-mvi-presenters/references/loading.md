# Loading and several calls in flight

Applies when a presenter loads data on start, refreshes, reloads on a changed key, or has more than one call running.

```kotlin
context(client: HttpClient)
@Composable
fun feedPresenter(events: Flow<FeedEvent>): FeedModel {
  var model by remember { mutableStateOf<FeedModel>(FeedModel.Loading) }
  var refreshes by remember { mutableStateOf(0) }

  LaunchedEffect(events) { events.collect { if (it == FeedEvent.Refresh) refreshes++ } }
  LaunchedEffect(refreshes) {
    model = FeedModel.Loading
    model = attempt({ ... }) { problem: CallProblem -> FeedModel.Failed(problem) }
  }
  return model
}
```

- Loading starts when the presenter starts; there is no `init` and no "load" event from the
  screen.
- A key of `LaunchedEffect` restarts the work and cancels the previous run. That is how refresh,
  a changed filter or a changed id reload.
- Latest-wins cancellation is for reads such as search/refresh. Writes use a separate child job
  with an explicit duplicate-submit policy, as above. Cancelling the client call does not prove
  the server rolled back; reconcile before retrying non-idempotent writes.
- The write job still belongs to the presenter: leaving the entry cancels it. For work that must
  survive navigation, define an app-owned operation with explicit status and lifetime.

## Several calls in flight

Apply a result to the model as it is when the call returns (`update { loaded -> ... }`), not to a
snapshot taken when the call started; the examples above build states from a snapshot and are for
one call at a time. For a screen that pages, streams or refreshes after another screen's write, see
Gavel's `app/shared/src/gavel/app/listings/FeedPresenter.kt` and `ListingDetailPresenter.kt`.

A wait between attempts (a reconnect, a re-read while the server settles something) is an Arrow
`Schedule` parameter, not a `delay` loop. The presenter takes the first step with `schedule.step`
and continues with `step = step.await(input) ?: break`; `await` waits and returns the next step,
or `null` when the schedule is done (`listingPresenter`'s `confirm`, with `confirmPolicy` in
`ListingDetailLive.kt`). A test passes a schedule that does not wait.
