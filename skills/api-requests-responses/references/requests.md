# Requests

Read when writing a raw request and its validated type, or choosing how a field is validated.

```kotlin
@Serializable
data class RegisterUserRequest(val username: String, val email: String, val password: String)

value class Registration private constructor(val username: Username, val email: Email, val password: Password) {
  companion {
    context(_: Raise<InvalidRequest>)
    operator fun invoke(request: RegisterUserRequest): Registration = validateRequest {
      val username by accumulating { Username(request.username) }
      val email by accumulating { Email(request.email) }
      val password by accumulating { Password(request.password) }
      Registration(username, email, password)
    }
  }
}
```

- Request fields are `String`, `Int`, `Boolean`, lists of them. Never a validated value class:
  decoding does not run its rule, so the server would accept anything.
- The validated form is a value class named for what it is (`Registration`, `NewBid`,
  `Credentials`, `ListingChanges`), not `ValidatedXRequest`. It is what use cases take. Its
  constructor is private: the companion `invoke` holds the validation and is the only way in,
  `Registration(request)`. There is no `request.validated()` extension. With one field the class is
  `@JvmInline value class`; with several it is a plain `value class` (flag `-Xfull-value-classes`)
  that has no `copy` and no `componentN` but destructures by name: `val (username, email) = registration`.
- `by accumulating { }` runs every field even when an earlier one failed. Reading the delegated
  value is what stops, so read them only in the final constructor call.
- `Registration(RegisterUserRequest(" ", "nope", "short"))` raises
  `InvalidRequest({username=[cannot be blank], email=['nope' is not an email address],
  password=[is too short (minimum is 8 characters)]})`.
- `invoke` depends on the request alone. Who is calling, what is stored and whether the
  action is allowed are the server's business and never parameters of it. The one exception is
  time: a rule such as "closes in the future" takes it, `NewListing(request, now)`, with the server
  and the app each passing their clock. A header sent with the request is the same kind of input,
  raw: `NewBid(request, idempotencyKey)`.

| Field | Write |
|---|---|
| Optional | `val bio by accumulating { request.bio?.let { Bio(it) } }` |
| List | `val tags = request.tags.map { tag -> accumulating { Tag(tag) } }`, then `tags.map { it.value }` in the constructor call; every element's errors end up under the one field name |
| Free text with no rule | pass it through: `NewArticle(title, request.body, ...)` |
| Number with a range | `val limit by accumulating { validate("limit") { request.limit.also { ensureOrAccumulate(it in 1..100) { "must be between 1 and 100" } } } }` |

The app calls the same `invoke` before sending, to show the same messages next to the fields:
`Registration(request)` raises `InvalidRequest`; the presenter handles it with `recover`.
