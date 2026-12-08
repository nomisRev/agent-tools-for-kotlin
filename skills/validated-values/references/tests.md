# Tests

Applies when testing a value's rules.

## Tests

TestBalloon suites in `api/test/` (`testballoon-tests`), run with `tack test api` and
`-p iosSimulatorArm64`:

```kotlin
val RulesTest by testSuite {
  val cases = mapOf("" to "cannot be blank", "x".repeat(26) to "is too long (maximum is 25 characters)")
  for ((input = key, message = value) in cases) {
    test("username '$input' is rejected: $message") {
      assertEquals(InvalidField("username", nonEmptyListOf(message)), raised { Username(input) })
    }
  }

  test("a username is trimmed") {
    assertEquals("ada", valid { Username(" ada ") }.value)
  }
}
```

One test per rule and boundary, generated from a list. `raised { }` returns what the block
raised, `valid { }` the value (`api/test/Raised.kt`).
