# Background jobs and schedules

Applies when launching work that outlives a request, repeating it, retrying or reconnecting.

## Work that outlives a request

The slice that starts the first background job adds a scope to `main`, acquired after
`dependencies` and before the server. Release runs in reverse: the server stops and drains, the
scope cancels its jobs and waits for them, the pool closes.

```kotlin
suspend fun ResourceScope.backgroundScope(): CoroutineScope =
  install({ CoroutineScope(SupervisorJob() + Dispatchers.Default) }) { scope, _ ->
    scope.coroutineContext.job.cancelAndJoin()
  }

resourceScope {
  val dependencies = dependencies(env)
  val background = backgroundScope()
  val _ = server(Netty, host = env.server.host, port = env.server.port) { app(dependencies) }
  val _ = background.launch {
    settlement(
      Schedule.spaced(env.sales.settlementInterval),
      onSettled = ::announce,
      persistence = dependencies.persistence,
      clock = dependencies.clock,
    )
  }
  awaitCancellation()
}
```

Where the scope is held does not matter (Gavel keeps it in `Dependencies`); the order of
acquisition does: after everything its jobs use, before the server.

`settlement` is `context(persistence: Persistence, clock: Clock) suspend fun settlement(schedule:
Schedule<Unit, *>, …)` in Gavel's `server/src/gavel/sales/Settlement.kt`. Its collaborators are
context parameters, passed by name at the edge.

- Not in `Application.app`, not in `dependencies()`, not in the `SuspendApp` scope.
- `SupervisorJob` keeps one failed job from cancelling the others.
- Handle failure inside the launched block (Arrow's `catch`, `recover`, or log): a raise or an
  exception has no caller to arrive at there. `settlement` logs a failed round and goes on; it
  ends by cancellation or when the schedule is done.
- This is best-effort work: a process crash can lose it. For guaranteed delivery after a database
  commit, persist an outbox record in the transaction and process it with idempotency and bounded
  retries. Do not describe launch-after-commit as atomic.

## Waits and retries are schedules

A `Schedule<Input, Output>` (`arrow.resilience`) decides whether to continue and how long to wait
first; the code does not call `delay` in a loop.

| Need | Schedule | Where |
|---|---|---|
| a job every interval | `Schedule.spaced(interval)` with `schedule.repeat { }` | `repeatRounds` in Gavel's `server/src/gavel/persistence/Rounds.kt` |
| retry a transaction after a serialization failure or a deadlock | | `exposed-queries`, [concurrent-changes](../../exposed-queries/references/concurrent-changes.md) |
| ask again a bounded number of times | exponential, `doWhile` the waits add up to a minute | `confirmPolicy` in `app/shared/src/gavel/app/listings/ListingDetailLive.kt` |

- A schedule is a parameter only when the job's caller chooses it: `main` builds
  `Schedule.spaced(interval)` from configuration, so `settlement` takes it. A schedule nobody
  chooses is a `val` beside the code that uses it. Neither a schedule nor a `Random` becomes a
  parameter for a test.
- A test of a job whose schedule is a parameter may pass one it steps, so that no test sleeps
  (`onTick` in Gavel's `server/test/Harness.kt`, used by `SalesTest`).
- Arrow 2.3.0's `delayed` and `jittered` change only the first wait. To cap or jitter every wait,
  use `mapDecision` (`waiting` in `ListingDetailLive.kt`).
- Code that is not a repeat or a retry but waits step by step (the app's stream) takes the
  schedule's `step` and asks it per round; `ScheduleStep.await` in `ListingDetailLive.kt` delays as
  the decision says, cancellably, and returns the next step or `null` when the schedule is done.
