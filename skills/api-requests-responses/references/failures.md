# Failures

Read when writing a wire failure type, a sealed failure or `@SerialName`, or touching `InvalidRequest`.

```kotlin
@Serializable
data class ArticleMissing(val slug: Slug)

@Serializable
data object Unauthenticated

@Serializable
data object NotTheAuthor

@Serializable
sealed interface UserConflict {
  @Serializable
  @SerialName("username_taken")
  data class UsernameTaken(val username: Username) : UserConflict

  @Serializable
  @SerialName("email_taken")
  data class EmailTaken(val email: Email) : UserConflict
}
```

- A failure is its own type, named for what the client sees, and carries the values the client
  needs to react. It carries no message; the app writes the text.
- The server's use case raises this same type (`domain-use-cases`); there is no second, server-side
  copy of it.
- Two outcomes with the same status code on one endpoint are one sealed type.
- Give every subtype of a sealed wire type a `@SerialName`. Without it the discriminator is the
  fully qualified class name and moving a file changes the contract. Wire form:
  `{"type":"username_taken","username":"ada"}`.
- `InvalidRequest(fields: Map<String, List<String>>)` is in `Validation.kt`. The asset declares it
  without `@Serializable`; add the annotation when the first endpoint sends it as a failure. Wire
  form: `{"fields":{"password":["is too short (minimum is 8 characters)"]}}`.
- Which failure goes with which status is declared on the endpoint; see `spine-endpoints`.
