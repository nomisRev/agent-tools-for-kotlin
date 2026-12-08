# The ViewModel host, StateFlow and what is not verified

Applies when touching `PresenterHost`/`present`, keying entries, rotation or back-stack behaviour, or choosing a StateFlow class instead of a presenter.

## Why there is still a ViewModel

`PresenterHost` is the only ViewModel in the app. It exists because something must keep the
presenter running while its screen is not composed:

- On Android an activity is destroyed and recreated on rotation, resize and theme change. State in
  `remember` is lost; a ViewModel survives.
- A screen further down the back stack is not composed. Its ViewModel lives until its entry is
  removed (`compose-navigation`).

It holds no logic, so nothing is written "in a ViewModel". `androidx.lifecycle.ViewModel`,
`viewModel { }` and `collectAsStateWithLifecycle()` are all multiplatform: this compiles and runs
in common code for JVM, Android and iOS.

- `present(...)` reads the model with `collectAsStateWithLifecycle()`, which stops collecting
  while the host is in the background. `collectAsState()` also exists on every platform and keeps
  collecting; use it only where there is no lifecycle, such as a test.
- Pass `key` when one route type shows different entities:
  `present(key = "article-${route.slug.value}") { ... }`. Without it the first entity's presenter
  is reused.
- The presenter runs with `RecompositionMode.Immediate`: every state change produces a model at
  once, with no frame clock. It needs a `Dispatchers.Main`; the desktop app must depend on
  `kotlinx-coroutines-swing` (`compose-app-modules`).
- `present` updates the retained host's presenter lambda when the entry reattaches. Long-lived
  effects use `rememberUpdatedState` for callbacks, as `signUpPresenter` does. Keep client/identity
  stable for an entry; changed entities need a new key. Test rotation during an in-flight request.

## The StateFlow alternative

Acceptable where a presenter function does not fit, for example state shared by the whole app:

```kotlin
class Session {
  val current: StateFlow<SessionResponse?>
    field = MutableStateFlow<SessionResponse?>(null)

  fun signIn(session: SessionResponse) { current.value = session }
  fun signOut() { current.value = null }
}
```

- The explicit backing field replaces the `_state`/`state` pair: the property is a read-only
  `StateFlow` outside the class and the mutable one inside.
- Still one immutable value per flow, changed with assignment or `update { it.copy(...) }`.
- Prefer a presenter for a screen: its state is local variables and its effects are cancelled
  with it, which a class with a scope has to arrange by hand.

## Not verified

Behaviour on an Android device (the desktop app was driven end to end, `compose-hot-reload-mcp`):
surviving an Android rotation and returning to an entry on the back stack
are what ViewModel and Navigation 3 document; they were not exercised here. `rememberSaveable`
inside a presenter is not supported by Molecule and was not tried; state that must survive process
death needs another mechanism.
