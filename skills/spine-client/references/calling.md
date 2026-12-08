# Calling an endpoint

Applies when calling an endpoint from a presenter: paths, `handle`, failures, query parameters, and what stays out of the client.

Calls are made from presenters (`compose-mvi-presenters`), wrapped in `attempt` so that an
unreachable server and an undeclared status become values.

```kotlin
val state = client.request(Api / Api.Users / Api.Users.register, RegisterUserRequest(name, email, password))
  .handle(
    { invalid: InvalidRequest -> SignUpState.Invalid(invalid.fields) },          // 422
    { conflict: UserConflict ->                                                  // 409
      when (conflict) {
        is UsernameTaken -> SignUpState.Invalid(mapOf("username" to ["is already taken"]))
        is EmailTaken -> SignUpState.Invalid(mapOf("email" to ["is already registered"]))
      }
    },
    { session: SessionResponse -> SignUpState.SignedIn(session) },
  )
```

- The path is the resources joined with `/`, ending in the endpoint:
  `Api / Api.Articles / article(slug) / Api.Articles.Article.get`. Dynamic resources go through
  their typed helper (`article(slug)`). Import `opensavvy.spine.api.div`.
- `handle` takes one lambda per declared failure, in declaration order, then the success. All
  return one type, so map each straight to what the caller needs (UI state, a sealed result).
  Tested with one to six failures, which is all Spine provides.
- A failure lambda must not return `null`. `handle` is `failure1(...) ?: failure2(...) ?: success()`:
  a `null` from the lambda that matched the status reads as "not this failure", and `handle` ends
  in `SpineReceptionException` for the status, which `attempt` turns into `CallProblem.Unexpected`:
  a 401 handled with `{ _: Unauthenticated -> null }` signs nobody out and shows nothing. Return a
  value: a sealed case per failure (`Reread` in `ListingDetailLive.kt`), or `raise(...)` in the
  lambda when the caller is in `Raise` (`exchange` in `ApiClient.kt`, `fetch` in `FeedPresenter.kt`).
- `when` over a sealed failure is exhaustive: a failure added on the server stops the app
  compiling until it is handled.
- An endpoint without a response type returns `Unit`; a POST without a body is
  `request(endpoint) { header(...) }`. Spine has no header support: see `spine-endpoints`.
- `bodyOrThrow()` returns the success value and throws `SpineReceptionException` for any other
  status. Use it in tests and where a failure would be a bug, not in app code that has declared
  failures to show.
- A status that is not declared on the endpoint (a 500) makes `handle` throw
  `SpineReceptionException`, and a network failure throws `IOException` from the engine. `attempt`
  classifies these into `CallProblem`: `IOException` and timeouts are `Unreachable`; an undeclared
  status, a failure body Spine cannot read, and a 200 body that does not decode (Ktor's
  `ContentConvertException`) are `Unexpected`. Programming errors and cancellation propagate.
- Imports: `opensavvy.spine.client.{request, handle, bodyOrThrow}`.

| Want | Write |
|---|---|
| Query parameters | `client.request(Api / Api.Articles / Api.Articles.list, parameters = { tag = "kotlin"; limit = 10 })` |
| One request with different settings | `client.request(endpoint, configure = { bearerAuth(other.value) })` |

## Keep out of the client

No hand-written URLs, no `client.get("/api/...")`, no JSON strings, no status-code checks, no DTOs
of the app's own that mirror the responses. If the app needs a call the tree does not have, add
the endpoint to the tree (`spine-endpoints`).
