# The pieces

Applies when copying the MVI assets into an app or wiring a presenter into a navigation entry.

```
UI   send(event) ──────────────▶ presenter(events): Model      composable function, run by Molecule
UI   Screen(model, send) ◀────── StateFlow<Model>              hosted in a ViewModel per navigation entry
```

Compose Multiplatform 1.12.1, Molecule 2.2.0, `org.jetbrains.androidx.lifecycle` 2.11.0. Compiled
for JVM, Android and iOS; presenter tests run on the JVM and the iOS simulator.

Copy [assets/Presenter.kt](../assets/Presenter.kt) and [assets/Calls.kt](../assets/Calls.kt) into
`app/shared/src/<root>/app/mvi/`:

```kotlin
typealias Presenter<Event, Model> = @Composable (events: Flow<Event>) -> Model

class PresenterHost<Event, Model>(presenter: Presenter<Event, Model>) : ViewModel()   // holds no logic

@Composable
fun <Event, Model> present(key: String? = null, presenter: Presenter<Event, Model>): Presented<Event, Model>

value class Presented<Event, Model>(val model: Model, val send: (Event) -> Unit)   // no componentN: destructure by name

suspend inline fun <A> attempt(call: () -> A, onProblem: (CallProblem) -> A): A         // Unreachable | Unexpected
context(raise: Raise<CallProblem>) suspend inline fun <A> attempt(call: () -> A): A     // raises it, for a caller in Raise
```

`Presented` has two fields, so it is a `value class` without `@JvmInline`, and it is destructured
by name: `val (model, send) = present<...> { }`.

The screen's three declarations (event, model, presenter) are shown in `SKILL.md`.

And where the navigation entry is declared (`compose-navigation`):

```kotlin
val (model, send) = present<SignUpEvent, SignUpModel> { events ->
  signUpPresenter(events, graph.session::signIn, client = graph.client)
}
SignUpScreen(model, send)
```
