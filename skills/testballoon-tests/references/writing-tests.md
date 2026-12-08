# Writing tests and the registration rule

Applies when writing a suite, parameterising tests over data, or a test sees the wrong value of a suite variable.

```kotlin
val ValidationTest by testSuite {
  test("a username is trimmed") {
    assertEquals("ada", valid { Username(" ada ") }.value)
  }

  test("decoding does not validate") {
    assertEquals("   ", Json.decodeFromString(Username.serializer(), "\"   \"").value)
  }
}
```

- A suite is a top-level `val Name by testSuite { }`, one per file, named like the file. No
  classes, no `@Test`, no `@BeforeTest`.
- A test body is a `suspend` lambda: call suspending code directly. No `runTest`, no
  `runBlocking`.
- Names are sentences that state the behaviour: "only the author edits and deletes an article".
  They may contain spaces and punctuation on every target.
- Keep suites flat: tests directly in the suite, no nested `testSuite("...")` levels. Group by
  file, not by nesting.
- No test relies on running after, before or apart from another. The server module runs its
  suites and tests concurrently (`TestConfig.invocation(Concurrent)` in its `TestSession`,
  `postgres-testcontainers`); `api` and `app/shared` are still run one after another, which no
  test of theirs may rely on either.

## Comparing several values

Compare several values in one assertion with collection literals, where the expected type is
known:

```kotlin
assertEquals([true, false], [model.isSeller, model.canBid])
assertEquals([HttpStatusCode.Created, HttpStatusCode.Created], [first.status, again.status])
```

The first failing position shows in the message. Do not write `listOf(` or `Pair` for this. A
`mapOf` stays: Kotlin has no map literal, and `to` there is fine.

## The registration rule

A suite body runs once, before any test, to register tests. Test lambdas run later.

```kotlin
val RulesTest by testSuite {
  val cases = mapOf("" to "cannot be blank", "x".repeat(26) to "is too long (maximum is 25 characters)")   // registration
  for ((input = key, message = value) in cases) {
    test("username '$input' is rejected: $message") {                                                        // execution
      assertEquals(InvalidField("username", nonEmptyListOf(message)), raised { Username(input) })
    }
  }
}
```

- A table of cases is a `mapOf(input to expected)`, looped with the entry destructured by name:
  `for ((input = key, expected = value) in cases)` (`api/test/SalesTest.kt`). A value class with
  named properties replaces `Pair`/`Triple` for a case with more parts.
- Parameterised tests are plain loops over immutable data, one `test` per case, with the case in
  the name.
- Never mutate a variable of the suite body and read it inside a test: every test would see the
  final value. Build the data first, then loop.
- The suite body cannot suspend and must not start containers, open connections or do IO. That
  belongs inside a test, or in a lazily initialised shared object (`postgres-testcontainers`).
