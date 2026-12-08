---
name: compose-mvi-presenters
description: Write composable MVI presenters, typed events and immutable models; handle form edits, submissions, loading and network failures.
---

# MVI presenters

Verification scope: [evidence matrix](../../verification/EVIDENCE.md).

Written against: molecule 2.2.0, lifecycle 2.11.0, arrow 2.3.0, toolchain 0.14.0.

## Rules

- Events are a sealed interface named for what the user did; one event per field edit, carrying
  only that field's new value.
- The model is one immutable value; states that exclude each other are a sealed type, never
  booleans and nullables.
- The presenter is a top-level lower-case `@Composable` function returning the model. It takes
  `events` and data as parameters; a collaborator with its own type (`HttpClient`, `Clock`) is a
  `context(client: HttpClient, clock: Clock)` parameter. No class, no interface, no DI framework.
- The screen is a stateless `Screen(model, send, modifier)` that holds no logic.
- Each declared failure becomes its own state through `handle`; no `Error(message: String)`.
- Never `runCatching` or `catch (e: Exception)` around a suspending call; use `attempt`.
- Waits and retries are Arrow `Schedule`s passed as parameters, not `delay` loops.

A small screen is three declarations in one file, `<feature>/<Screen>.kt`. One role per file is
the rule; at about 300 lines, check whether the file holds two roles. A large screen is split by
role: `<Screen>.kt` holds the events and the model, `<Screen>Presenter.kt` the presenter,
`<Screen>Calls.kt` the calls and their outcome types (what each server answer does to the model;
only when the presenter file outgrows the size), `<Screen>Live.kt` the stream and reconnect
helpers when the screen has a stream, `<Screen>Screen.kt` the composables
(`listings/ListingDetail*.kt`).


```kotlin
/** One event per thing the user does. An edit carries the new value of one field, never the whole form. */
sealed interface SignUpEvent {
  data class Username(val value: String) : SignUpEvent
  data class Email(val value: String) : SignUpEvent
  data class Password(val value: String) : SignUpEvent
  data class Submit(val request: RegisterUserRequest) : SignUpEvent
}

data class SignUpModel(
  val form: RegisterUserRequest = RegisterUserRequest("", "", ""),
  val status: Status = Status.Editing,
) {
  sealed interface Status {
    data object Editing : Status
    /** Broken rules per field, found locally or by the server: the same rules and messages. */
    data class Invalid(val fields: Map<String, List<String>>) : Status
    data class Taken(val conflict: UserConflict) : Status
    data object Submitting : Status
    data class Failed(val problem: CallProblem) : Status
  }
}

context(client: HttpClient)
@Composable
fun signUpPresenter(events: Flow<SignUpEvent>, onSignedIn: (SessionResponse) -> Unit): SignUpModel {
  var form by remember { mutableStateOf(RegisterUserRequest("", "", "")) }
  var status by remember { mutableStateOf<SignUpModel.Status>(SignUpModel.Status.Editing) }
  val signedIn by rememberUpdatedState(onSignedIn)

  LaunchedEffect(events) {
    events.collect { event ->
      // The screen disables the form while submitting; the presenter enforces one write in flight.
      if (status == SignUpModel.Status.Submitting) return@collect
      // A field reported with its current value (a restored screen does that) keeps the status.
      fun edit(changed: RegisterUserRequest) {
        if (changed != form) { form = changed; status = SignUpModel.Status.Editing }
      }
      when (event) {
        is Username -> edit(form.copy(username = event.value))
        is Email -> edit(form.copy(email = event.value))
        is Password -> edit(form.copy(password = event.value))
        is Submit -> {
          val request = event.request // snapshot read directly from the fields at the click
          form = request
          recover(
            {
              val _ = Registration(request) // the check only; the raw request is sent
              status = SignUpModel.Status.Submitting
              launch { status = register(request) { signedIn(it) } }
            },
          ) { invalid: InvalidRequest ->
            status = SignUpModel.Status.Invalid(invalid.fields)
          }
        }
      }
    }
  }
  return SignUpModel(form, status)
}
```

## Read when

| When you are … | Read |
|---|---|
| copying the MVI assets, or wiring a presenter into a navigation entry | [references/pieces.md](references/pieces.md) |
| designing events, model, presenter or screen, or reviewing them against the full rules | [references/rules.md](references/rules.md) |
| calling an endpoint and mapping its answers and failures to states | [references/server-calls.md](references/server-calls.md) |
| building a form with text fields and a submit button | [references/text-fields.md](references/text-fields.md) |
| loading, refreshing or reloading data, or running several calls at once | [references/loading.md](references/loading.md) |
| touching the ViewModel host, `key`, rotation, a shared `StateFlow`, or asking what is unverified | [references/host-and-session.md](references/host-and-session.md) |

Assets: [assets/Presenter.kt](assets/Presenter.kt) is the `Presenter` typealias, `PresenterHost`
and `present`; [assets/Calls.kt](assets/Calls.kt) is `attempt` and `CallProblem`.
