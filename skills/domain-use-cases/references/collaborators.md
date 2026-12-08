# Collaborators and outcomes that are not errors

Read when a use case needs a collaborator (hasher, clock, client), or when choosing between a sealed result and `T?`.

## Collaborators

```kotlin
class PasswordHasher(private val iterations: Int) {
  suspend fun hash(password: Password): PasswordHash                       // on Dispatchers.Default
  suspend fun matches(password: Password, stored: PasswordHash?): Boolean  // null: a full hash, then false
}
```

- A collaborator performs an effect and has its own type: `Persistence`, `PasswordHasher`,
  `Tokens`, `Clock`, `LiveUpdates`. It is built once in `dependencies` and reaches the function
  that uses it as a named context parameter, passed by name in `Application.app`:
  `userRoutes(persistence = persistence, hasher = hasher, clock = clock)`. The four forms are in
  `fullstack-kotlin-architecture`.
- A use case inside a transaction takes no suspending collaborator: the transaction block is not
  suspending. The route calls the collaborator and hands the use case its result (`now`, a
  `PasswordHash`), or the use case takes `persistence` and opens the transaction itself
  ([use cases](use-cases.md)).
- A constructor has the parameters production sets, without defaults: `iterations` comes from
  configuration (`Env.Passwords(iterations)`). Nothing exists only for a test: no default, overload,
  `open` member or injectable `Random`. A test builds its dependencies in the test harness, with
  its own configuration or a test clock (`postgres-testcontainers`, `ktor-endpoint-tests`).
- Introduce an interface only when the collaborator needs one.

## Outcomes that are not errors

When every branch is a normal result, return a sealed type and let `when` be exhaustive. Use `T?`
only when absence is the single, obvious alternative (`findById`).
