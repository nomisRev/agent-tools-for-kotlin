# Counting recompositions

Applies when asserting that a composable skips or that an edit recomposes only the field that changed.

```kotlin
@Composable
private fun CountedField(name: String, value: String, counts: MutableMap<String, Int>, onChange: (String) -> Unit) {
  SideEffect { counts[name] = (counts[name] ?: 0) + 1 }
  OutlinedTextField(value, onChange, Modifier.testTag(name))
}

test("an event per field recomposes only the field that changed") {
  val counts = mutableMapOf<String, Int>()
  runComposeUiTest {
    val state = MutableStateFlow(Form())
    setContent {
      val form by state.collectAsState()
      FieldEvents(form, send = { event -> state.update { it.apply(event) } }, counts)
    }
    "kotlin".forEach { onNodeWithTag("username").performTextInput(it.toString()) }
    waitForIdle()
  }
  assertEquals(mapOf("username" to 7, "email" to 1, "password" to 1), counts)
}
```

`SideEffect` counts successful compositions. Prefer asserting that an unrelated sibling's
count did not increase after an edit; exact totals can change with compiler/runtime versions.
The counts above are an illustrative fixture, not a universal Compose guarantee.
