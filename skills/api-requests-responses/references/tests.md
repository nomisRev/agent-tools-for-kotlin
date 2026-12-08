# Tests

Read when testing request validation or pinning the JSON of a sealed failure.

```kotlin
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

  test("sealed failures are written by their serial name") {
    assertEquals(
      """{"type":"username_taken","username":"ada"}""",
      Json.encodeToString(UserConflict.serializer(), UserConflict.UsernameTaken(username)),
    )
  }
}
```

`raised` and `valid` are in `api/test/Raised.kt` (`testballoon-tests`). One `rejects` call per invalid request (a `Map`, not `Pair`s); pin the JSON of every sealed failure, because the app's
presenter tests answer with those strings (`testballoon-tests`, `compose-testing`).
