# Exceptions at the edge

Applies when turning an exception, such as a constraint violation, into a typed error.

## Exceptions at the edge

Turn an exception into a typed error only where it means something in the domain, and only for
that case. Rethrow everything else.

```kotlin
catch({
  insertRow(registration)
}) { e: SQLException ->
  if (e.violatesUnique("users_username_key")) raise(UsernameTaken(registration.username)) else throw e
}
```

When the block's value is not wanted, `catch` returns it anyway and the unused result is a compile
error: write `val _ = catch({ ... }) { ... }` (`CancellationTable.insert`).

`catch` rethrows cancellation and fatal errors by itself. Never write `catch (e: Exception)`,
`catch (e: Throwable)` or `runCatching` around code that can raise or suspend: all three swallow
`CancellationException`, and a raise travels as one.
