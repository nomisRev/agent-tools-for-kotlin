# Calling the server

Applies when a presenter calls an endpoint and maps its answers and failures to model states.

```kotlin
context(client: HttpClient)
private suspend fun register(request: RegisterUserRequest, onSignedIn: (SessionResponse) -> Unit): SignUpModel.Status =
  attempt(
    {
      client.request(Api / Api.Users / Api.Users.register, request).handle(
        { invalid: InvalidRequest -> SignUpModel.Status.Invalid(invalid.fields) },
        { conflict: UserConflict -> SignUpModel.Status.Taken(conflict) },
        { session: SessionResponse -> onSignedIn(session); SignUpModel.Status.Editing },
      )
    },
  ) { problem: CallProblem -> SignUpModel.Status.Failed(problem) }
```

`attempt` has two forms (`app/shared/src/gavel/app/mvi/Calls.kt`): the one above, with the call and
what a problem becomes, for a presenter that maps everything to a state; and `attempt { }` in a
`Raise<CallProblem>` context, composed with `withError` where the caller has its own failure type
(`fetch` in `FeedPresenter.kt`):

```kotlin
withError({ problem: CallProblem -> FeedProblem.Call(problem) }) {
  attempt { client.request(...).handle({ _: Unauthenticated -> raise(FeedProblem.SignedOut) }, { page: ListingsPage -> page }) }
}
```

A `handle` lambda may `raise` the caller's failure instead of returning a state.

- Validate locally first by building the validated type (`Registration(request)`): the same rules and messages as the
  server, no request sent. Still handle `InvalidRequest` from the server.
- `handle` maps every declared failure to a model state; `when` over a sealed failure is
  exhaustive, so a failure added on the server stops the app compiling.
- `attempt` classifies known transport and protocol failures into `CallProblem.Unreachable`
  or `CallProblem.Unexpected`, using Arrow's cancellation-safe `catch`. `IOException` and request
  timeouts are `Unreachable`. A 200 body that does not decode (Ktor's `ContentConvertException`),
  a `SerializationException` and a `SpineReceptionException` (an undeclared status) are
  `Unexpected`.

  Keep this classification narrow: programming errors and cancellation still propagate. Test
  real engine behavior on each shipped platform, including malformed 2xx and error bodies.

  Catch a named exception type with `arrow.core.raise.catch`. Never `runCatching` and never
  `catch (e: Exception)` around a suspending call: both swallow cancellation.
- The presenter holds typed state, never display text: the screen turns `Taken(UsernameTaken)` into
  the message on the username field (Gavel: `app/shared/src/gavel/app/users/SignUp.kt`).
- Tested: an invalid form sends no request; 409 becomes `Taken`; 201 signs in; a
  500, a 200 with a body that does not decode, and a thrown `IOException` all become `Failed`, not
  a crash.
