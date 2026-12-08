# routeWithRaise version and compile errors

Applies when `routeWithRaise` misbehaves, a failure answers the wrong status, or a route stops compiling.

## `routeWithRaise` needs Spine 0.12.2

`routeWithRaise` gives the block one `Raise` per declared failure and answers a raised failure
with the status declared for it. It exists for one to six failures, the same limit as the
client's `handle`. An endpoint that would need a seventh answers the extra outcome outside the
typed contract (as Gavel does for `428 Precondition Required`), or merges two outcomes with one
status into a sealed type.

Do not use Spine 0.12.1: its `fail(...)`, which `routeWithRaise` calls, sends every failure except
the last declared one with the status of the last declared one (`fail(InvalidRequest(...))`
answered `409 Conflict` on an endpoint declaring 422 then 409). Fixed in 0.12.2. Verified on
0.12.2 by Gavel's endpoint tests, which receive each declared failure of endpoints with one to
six failures through the typed client; a failure sent under another failure's status would not
decode.

## When a route stops compiling

| Symptom | Cause |
|---|---|
| A context argument for `Raise<X>` is missing | the use case raises `X` and the endpoint does not declare it; declare the failure, or, for a server-only error, convert it inline ([error-mapping](error-mapping.md)) |
| "Multiple potential context arguments" | `ensure` or `withError` inside a route with several failures; use `raise`, or `recover` with `raise` |
| Type mismatch at `respond` | the endpoint's `.response<T>()` changed; update `toResponse()` |
| No `routeWithRaise` overload matches | the endpoint declares more than six failures; see above |
