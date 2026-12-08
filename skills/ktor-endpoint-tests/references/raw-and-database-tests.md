# Raw requests, use-case tests and what is not used

Applies when sending what the typed client cannot, testing a use case or table operation, or checking what tests avoid.

## Raw requests

Only for what the typed client cannot send:

```kotlin
conduit("a malformed body never reaches the route") {
  val missingField = anonymous.post("/api/users") { contentType(ContentType.Application.Json); setBody("""{"username":"ada"}""") }
  assertEquals(HttpStatusCode.BadRequest, missingField.status)
}
```

## Use-case and table tests

```kotlin
database("update translates the unique violation") { persistence ->
  val ada = persistence.user()      // registers unique("user")
  val grace = persistence.user()
  val taken = raised<UserConflict> { persistence.transact { UserTable.updateEmail(grace.id, ada.email) } }
  assertEquals(UserConflict.EmailTaken(ada.email), taken)
}
```

A function that opens its own transactions declares `Persistence` as a context parameter and gets it by name, as the edge does:
`settleDueListings(now, onSettled, persistence = persistence)`. A test never wraps the call in
`with(...)` or `context(...) { }`. A result the test does not need is discarded with `val _ =`.

- `raised { }` *around* `transact` observes the rollback a raise causes; a `recover` inside the
  block makes the error a value there and the transaction commits (`arrow-typed-errors`).
- Build inputs through the real constructors:
  `valid { Registration(RegisterUserRequest(name, "$name@example.com", "correct horse")) }`.

## Not used

Mocks of the database or of use cases, H2, `SchemaUtils.create`, a pool per test, a database per
test as the default (`ownDatabase` is for a whole-table operation), `TRUNCATE` or any clean-up
between tests, `@Test` classes, `testApplication { }` written out in a test, tests that depend on
another test's data or on tables being empty.
