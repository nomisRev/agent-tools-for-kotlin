# Declaring and handling

Applies when declaring a function that can fail, or handling its error with `recover`, `withError` or `retry`.

## Declaring

```kotlin
context(_: Transaction, _: Raise<UserNotFound>)
fun currentUser(id: UserId): User =
  ensureNotNull(UserTable.findById(id)) { UserNotFound(id) }
```

- The return type is the success value. The error is a requirement on the caller.
- Three ways to fail: `raise(error)`, `ensure(condition) { error }`,
  `ensureNotNull(value) { error }`.
- Calling a function that raises `E` from one that declares `Raise<E>`, or a supertype of `E`,
  needs no syntax at all.
- Declare the narrowest error. Not `Either` in a return type, not a nullable for "it went wrong",
  not an exception.

## Handling

Whoever handles the error supplies the `Raise`:

| Want | Write |
|---|---|
| A fallback value | `recover({ block() }) { e: E -> fallback }` |
| The error as a value, such as a model's status | `recover({ Ok(block()) }) { e: E -> Failed(e) }` |
| Success or the error as null | `recover({ block() }) { _: E -> null }` |
| The same failure as another type | `withError({ e: Inner -> Outer(e) }) { block() }` |
| Another try while a `Schedule` allows | `retry(schedule) { block() }` on a `Raise` (`arrow.resilience.retry`) |
| A declared failure in a route | nothing: the use case raises the endpoint's own type (`spine-routes`) |

Stay in `Raise` until the boundary that handles the error; `Either` is only where `raise` cannot
cross a `@Composable` boundary. A test reads the error with `raised { }` (SKILL.md).

## Handling a sealed error

```kotlin
recover({ persistence.transact { register(registration, password, now) } }) { conflict: RegistrationConflict ->
  when (conflict) {
    is UsernameTaken -> listOf("username")
    is EmailTaken -> listOf("email")
    is UsernameAndEmailTaken -> listOf("username", "email")
  }
}
```

- The `when` lists every case and has no `else`; ignored or shared cases are listed together,
  `A, B, is C ->`. `else` stays for a subject-less boolean `when { }` and an open subject
  such as an HTTP status.
- Branches are unqualified (`is UsernameTaken`, `Loading, is LoadFailed`). A same-named type
  imported or declared in the file makes the compiler report an ambiguity; the qualifier stays
  only there.

## Unused results

The return-value checker is on in full and an unused result is an error. A call whose value is
not needed, but whose effect or raise is, assigns it to nothing: `val _ = currentUser(bidder)`,
`val _ = persistence.transact { exec("SELECT 1") }`. A function that is meant to be called for
its effect alone is marked `@IgnorableReturnValue` (`ensureOrAccumulate` in `gavel.api`).
