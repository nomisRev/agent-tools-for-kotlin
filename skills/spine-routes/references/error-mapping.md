# Failures in a route

Applies when a route calls a use case that can fail, or when an endpoint gains a failure.

`routeWithRaise` gives the block one `Raise<F>` per failure the endpoint declares. The use case
declares the same types (they live in `api`), so the call needs nothing around it:

```kotlin
// users/Users.kt
context(_: Transaction, _: Raise<UserConflict>)
fun register(registration: Registration, password: PasswordHash, now: Instant): User

// users/UserRoutes.kt, in routeWithRaise(Api.Users.register)
val user = persistence.transact { register(registration, password, now) }
```

- The raise leaves `persistence.transact`, which rolls back, and answers with the status declared
  for the failure.
- A failure added to the endpoint adds a `Raise` to the block; the use case that raises it
  compiles from then on, and the client's `handle` stops compiling until it has a case.
- Tally's `server/src/tally/users/Users.kt` and `UserTable.kt` raise `RegistrationConflict` and
  `WrongCredentials` from `api` this way. Gavel's routes still wrap use cases in `mapX` functions
  over a second error type; do not copy that.

## A server error that differs

A separate server-side error exists only when it carries what must not leave the server, or when
one internal failure answers differently per endpoint: say `UserNotFound(id)` is a 404 where a
profile is requested and `Unauthenticated` where the missing user is the token's own. Convert it
inline:

```kotlin
val user = withError({ _: UserNotFound -> Unauthenticated }) {
  persistence.transact { currentUser(call.principal.user) }
}
```

`withError` (`arrow.core.raise.context.withError`) compiles on an endpoint with one declared
failure. With two or more it cannot choose a `Raise` ("Multiple potential context arguments",
`arrow-typed-errors`); write the same thing with `recover` and `raise`, which is chosen by its
argument:

```kotlin
val user = recover({ persistence.transact { currentUser(call.principal.user) } }) { _: UserNotFound ->
  raise(Unauthenticated)
}
```

Around `transact`, not inside it, so the transaction rolls back. Not run in this harness in this
inline form.
