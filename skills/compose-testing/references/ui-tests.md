# UI tests

Applies when testing that a stateless screen shows a model and sends events, or a screen together with its presenter.

UI tests are in `app/shared/test@jvm/` and run on the JVM with Compose's desktop renderer, off screen.

```kotlin
@OptIn(ExperimentalTestApi::class)
val SignUpScreenTest by testSuite {
  test("errors are shown under their field and typing sends one event") {
    val sent = mutableListOf<SignUpEvent>()
    runComposeUiTest {
      setContent {
        SignUpScreen(SignUpModel(status = SignUpModel.Status.Invalid(mapOf("email" to ["is already registered"]))), sent::add)
      }
      onNodeWithText("email is already registered").assertExists()
      onNodeWithTag("username").performTextInput("ada")
      waitForIdle()
    }
    assertEquals(SignUpEvent.Username("ada"), sent.last()) // initial buffer values are reported too
  }
}
```

- Test the stateless screen with a model you construct and a list that records events. No
  presenter, no client.
- Give the nodes a test will touch a `Modifier.testTag("name")`; find text by the text the user
  sees.
- `onNodeWithTag`, `performTextInput`, `performClick`, `waitForIdle` are in
  `androidx.compose.ui.test`, from `$compose.uiTest`; `runComposeUiTest` is imported from
  `androidx.compose.ui.test.v2` (the one in `androidx.compose.ui.test` is deprecated). The API
  needs `@OptIn(ExperimentalTestApi::class)`.
- Keys and the keyboard's action: `performKeyInput { pressKey(Key.Enter) }` and
  `performImeAction()` on the field's node (`app/shared/test@jvm/BidFieldsTest.kt`).
- The JVM tests need `$compose.desktop.currentOs` (`compose-app-modules`).

To test a screen together with its presenter, run the presenter in the test's composition and wait
for the model, never for time:

```kotlin
val events = Channel<SignUpEvent>(capacity = 64)
val eventFlow = events.receiveAsFlow()
setContent {
  val models = remember { moleculeFlow(RecompositionMode.Immediate) { signUpPresenter(eventFlow, client = client) { } } }
  val model by models.collectAsState(SignUpModel())
  latest = model
  SignUpScreen(model, { check(events.trySend(it).isSuccess) })
}
"kotlin".forEach { onNodeWithTag("username").performTextInput(it.toString()) }
waitUntil(timeoutMillis = 5_000) { latest.form.username == "kotlin" }
onNodeWithTag("username").assertTextContains("kotlin")
```
