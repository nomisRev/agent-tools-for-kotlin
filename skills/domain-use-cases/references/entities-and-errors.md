# Entities and failures

Read when adding a server entity, or deciding where a failure type lives.

## Entities

```kotlin
// users/User.kt
data class User(val id: UserId, val username: Username, val email: Email)

// articles/Article.kt
data class Article(
  val id: ArticleId,
  val slug: Slug,
  val title: Title,
  val body: String,
  val author: Username,
  val authorId: UserId,
  val tags: List<Tag>,
  val favorites: Long,
  val favorited: Boolean,
  val createdAt: Instant,
)
```

- An entity is what the server works with: built from rows, passed between use cases, never
  serialized. The response is a separate type in the `api` module.
- What must not leave the server (a password hash) is not a property of the entity. Return it
  next to the entity from the one query that needs it:
  `UserTable.findWithPassword(username): StoredUser?` (`value class StoredUser(val user: User, val
  password: PasswordHash)`, destructured by name: `val (user, password) = stored`). Not a `Pair`.
- Carry what rules need (`authorId` for the ownership check), even when the response omits it.

## Failures

A failure the client is told is declared once, in `api`, next to the feature's requests
(`api-requests-responses`), and the server raises that type:

```kotlin
// api: users/Users.kt
sealed interface RegistrationConflict
data class UsernameTaken(val username: Username) : RegistrationConflict
data class EmailTaken(val email: Email) : RegistrationConflict
data class UsernameAndEmailTaken(val username: Username, val email: Email) : RegistrationConflict

data object WrongCredentials

// server: users/Users.kt
context(_: Transaction, _: Raise<RegistrationConflict>)
fun register(registration: Registration, password: PasswordHash, now: Instant): User {
  UserTable.conflictOf(registration)?.let { raise(it) }
  return UserTable.insert(registration, password, now)
}
```

Tally's `api/src/tally/api/users/Users.kt`, `server/src/tally/users/Users.kt` and `UserTable.kt`
(the insert raises the same type for a violated unique index). Sent by a Spine endpoint, the types
are also `@Serializable` (`api-requests-responses`).

- No second, server-side copy of a failure and no function that turns one into the other.
- A server-only error type exists only when it really differs: it carries what must not leave the
  server, or one internal failure answers differently per endpoint. The route converts it inline
  (`spine-routes`).
- No root error type spanning features, no generic `NotFound(message)`. A failure carries values,
  not messages.
- A function declares the narrowest failure it can raise: `Raise<UsernameTaken>` can be called
  where `Raise<RegistrationConflict>` is in context.
- Do not tell a caller more than it may know: an unknown user and a wrong password are both
  `WrongCredentials`.
