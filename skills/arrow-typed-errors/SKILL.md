---
name: arrow-typed-errors
description: Use Arrow Raise with Kotlin context parameters for expected failures, error mapping, accumulation and cancellation-safe exception handling.
---

# Typed errors with Raise

Verification scope: [evidence matrix](../../verification/EVIDENCE.md).

Written against: arrow 2.3.0.

Kotlin 2.5.0-RC. Import the context-parameter API from `arrow.core.raise.context`:
`Raise`, `raise`, `ensure`, `ensureNotNull`, `withError`. `recover` and `catch` are
`arrow.core.raise.recover` and `arrow.core.raise.catch`; `retry` is `arrow.resilience.retry`.

## Rules

- The return type is the success value; the error is a requirement on the caller: `context(_: Raise<E>)`. Declare the narrowest error.
- Prefer `Raise`. No `Either` in code (return types, locals, tests), except where `raise` cannot
  cross a `@Composable` boundary, or, rarely, where the order of effects needs the error as a value
  at a boundary. Not a nullable for "it went wrong", not an exception.
- Before keeping an `Either`, find the `Raise` operation: `recover` (handle, or turn into a
  value), `catch`, `withError`, `merge`, `ensureNotNull`, `zipOrAccumulate`, `Raise.retry`.
- Where the error is handled decides what a transaction does, so each site chooses by the
  semantics it needs; there is no blanket rule:
  ```kotlin
  recover({ persistence.transact { raise(e) } }) { … }  // the raise leaves the block: rolled back
  persistence.transact { recover({ raise(e) }) { … } }  // the error became a value inside: committed
  ```
- Tests use the helpers in each test module's DSL file: `valid { Username("ada") }` returns the
  value or fails the test; `raised { block }` returns what was raised or null,
  `assertEquals(InvalidRequest(fields), raised { Registration(request) })`.
- One error type per failure: a use case raises the failure its endpoint declares, and no function
  exists only to turn one error type into another. Convert with `withError`, inline, only where
  two types really differ (`spine-routes`).
- Never `catch (e: Exception)`, `catch (e: Throwable)` or `runCatching` around code that can raise or suspend; use Arrow's `catch`, and only for an exception that means something in the domain.
- With two or more `Raise` contexts, `ensure`, `ensureNotNull` and `withError` do not compile; write `if (!c) raise(...)`.
- A `when` over a sealed error has no `else`: list the cases, and write the branches unqualified
  (`is UsernameTaken ->`). Qualify only where the compiler reports an ambiguity with a same-named
  type in the file.
- An unused result is a compile error (`-Xreturn-value-checker=full`). A call kept for its effect
  or its raise discards the value on purpose: `val _ = currentUser(id)`.

## Read when

| When you are … | Read |
|---|---|
| declaring a failing function, or handling an error with `recover`, `withError` or `retry` | [declaring-and-handling](references/declaring-and-handling.md) |
| turning an exception such as a constraint violation into a typed error | [exceptions-at-the-edge](references/exceptions-at-the-edge.md) |
| writing a Spine route with several `Raise` contexts, or seeing "Multiple potential context arguments" or "No context argument for Raise" | [multiple-raise](references/multiple-raise.md) |
| accumulating input errors, or raising inside `persistence.transact { }` | [accumulating-and-transactions](references/accumulating-and-transactions.md) |
