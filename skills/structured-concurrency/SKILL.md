---
name: structured-concurrency
description: Bound concurrent request work and define cancellation, timeout and background-job lifetimes in the server.
---

# Structured concurrency in the service

Verification scope: [evidence matrix](../../verification/EVIDENCE.md).

Written against: coroutines 1.11.0, arrow 2.3.0.

kotlinx.coroutines and Arrow (`arrow-fx-coroutines`, `arrow-resilience` for `Schedule`).

## Rules

- No `GlobalScope`, no `runBlocking` inside the service, no `launch` on the `Application`.
- Bound fan-out: `parMap(concurrency = n)`, with `n` below the pool size; never `map { async { } }`
  over unbounded input.
- Waiting and retrying is an Arrow `Schedule`, not a hand-written `delay` loop. It is a parameter
  only when the job's caller chooses it, never for a test.
- Work that outlives a request is launched in a background scope that `main` acquires after
  `dependencies`, not on the `Application`. Handle its failure inside the block: nobody is there
  to receive a raise or an exception.
- Do not let a raise cross a boundary that is not structured: a `launch` in another scope, a
  callback, a `Flow` collected elsewhere. Handle it inside and pass the value.
- Never catch `CancellationException` without rethrowing it; use Arrow's `catch`
  (`arrow-typed-errors`).
- Cleanup that must run during cancellation goes in a resource release, or in
  `withContext(NonCancellable) { }`.
- A timeout is `withTimeout(duration) { }` around the suspending call, not a thread sleep or a flag.
- Blocking JDBC runs inside `persistence.transact`, which moves it to `Dispatchers.IO`. Code in the
  transaction block is not `suspend`, so nothing can suspend while a connection is held. Any other
  blocking call names its dispatcher.
- Retrying a transaction is `exposed-queries` (concurrent-changes).

## Read when

| When you are … | Read |
|---|---|
| running independent work in one request, fanning out over a collection, writing two `transact` calls, wrapping a callback API or a blocking call, or making a CPU loop cancellable | [request-work](references/request-work.md) |
| launching a periodic or background job, retrying, reconnecting, or deciding whether a schedule is a parameter | [background-and-schedules](references/background-and-schedules.md) |

## Evidence

`request-work` is not run in this harness. `background-and-schedules` names Gavel's code and the
suites that run it (`SalesTest`, `SessionCleanupTest`).
