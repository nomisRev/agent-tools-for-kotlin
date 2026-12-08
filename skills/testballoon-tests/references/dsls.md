# Project DSLs and typed errors in assertions

Applies when several tests share a set-up, or when a test asserts a raised error.

## Project DSLs

When several tests share a set-up, write a function that registers a test, not a base class or a
fixture hierarchy:

```kotlin
/** One test per invalid request: the input, and every field with every broken rule. */
@TestRegistering
fun TestSuite.rejects(request: RegisterUserRequest, fields: Map<String, List<String>>) =
  test("$request is rejected for ${fields.keys}") {
    assertEquals(InvalidRequest(fields), raised { Registration(request) })
  }

val ValidationTest by testSuite {
  rejects(
    RegisterUserRequest(" ", "nope", "short"),
    mapOf(
      "username" to ["cannot be blank"],
      "email" to ["'nope' is not an email address"],
      "password" to ["is too short (minimum is 8 characters)"],
    ),
  )
}
```

- An extension on `TestSuite` (`de.infix.testBalloon.framework.core.TestSuite`) that calls
  `test(name) { }`, annotated `@TestRegistering`
  (`de.infix.testBalloon.framework.shared.TestRegistering`) so the IDE shows it as a test.
- Give the block a receiver or parameter that carries what the tests need (`Conduit`, `Persistence`,
  `SignUp`), so the test reads as a script.
- The DSLs of this project: `conduit("...") { }` and `database("...") { }` on the server
  (`ktor-endpoint-tests`, `postgres-testcontainers`), and one per presenter in the app
  (`compose-testing`).
- Write a DSL when the second test needs the same set-up. Do not write one for a single test.

## Typed errors in assertions

Each test module's DSL file has two helpers (`arrow-typed-errors`): `valid { Username("ada") }`
returns the value or fails the test, and `raised { block }` returns what the block raised, or null
when it returned. `raised` takes its error type from the expected value of `assertEquals`; elsewhere,
as the value of an `async`, give it: `raised<EditError> { editListing(...) }`, or `raised<Any>` for
a use case that raises several unrelated errors: `raised<Any> { persistence.transact { placeBid(...) } }`.
