# Accumulating and transactions

Applies when reporting every input error instead of the first, or raising inside `persistence.transact { }`.

## Accumulating

Reporting every error instead of the first (`accumulate`, `accumulating`, `ensureOrAccumulate`) is
used for input validation only; see `validated-values` and `api-requests-responses`.

## Transactions

A raise that leaves `persistence.transact { }` rolls the transaction back, and arrives at the
caller's `Raise`. A `recover` inside the block makes the error a value there, and the transaction
commits. Which one a site needs is its own semantics: a failure that must undo the writes before it
is handled outside; one whose writes stand (a recorded attempt) is handled inside. A retry `Schedule` passed to `persistence.transact` is asked only about a
`SQLException`; a raise leaves the transaction at once and is never retried. See `exposed-tables`.
