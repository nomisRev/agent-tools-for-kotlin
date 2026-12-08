# Rules for events, model, presenter and screen

Applies when shaping a new feature's events, model, presenter or screen, or reviewing one.

1. **Events are a sealed interface, named for what the user did** (`Submit`, `Refresh`,
   `Username(value)`), not for what should happen. One event per field edit, carrying only that
   field's new value. Measured: with one `Edit(wholeForm)` event, typing six characters in one of
   three fields recomposed all three fields 7 times each; with an event per field the other two
   composed once (`compose-state-and-recomposition`).
2. **The model is one immutable value**, a `data class` or a sealed interface. States that exclude
   each other are a sealed type (`Loading | Loaded | Failed`, `Editing | Submitting | Failed`),
   never a set of booleans and nullables.
3. **The presenter is a top-level `@Composable` function, lower-case, that returns the model.**
   It takes `events` and its data as parameters (ids, callbacks, a `Schedule` for a wait); the
   `HttpClient` and the `Clock` are `context(client: HttpClient, clock: Clock)` parameters. No
   class, no interface, no DI framework. State inside it is `remember { mutableStateOf(...) }`;
   work is in `LaunchedEffect`. A wait or retry is an Arrow `Schedule` parameter with a default,
   stepped with `schedule.step` and `await` (`listingPresenter`'s `reconnect` and `confirm`,
   `ListingDetailLive.kt`), so a test passes a schedule that does not wait.
4. **The screen is a stateless composable `Screen(model, send, modifier)`** in the same file. It
   reads the model, calls `send(event)`, and holds no logic. It never sees the `HttpClient`, the
   graph or the host.
5. **Failures are precise.** Each declared failure of the endpoint becomes its own state through
   `handle`. No `Error(message: String)`; the screen writes the text from the typed state.
6. **Collaborators are context parameters, data is parameters.** The `HttpClient` and the `Clock`
   come from the graph and are passed by name where the presenter is called
   (`signInPresenter(events, signedOutBy, graph.session::noticed, graph.session::signIn, client = graph.client)`); the `Session`'s
   functions and lambdas for navigation are ordinary parameters. No API or repository class wraps
   the client (`spine-client`).
7. **`when` over a sealed type has no `else`.** List the ignored cases (`Editing, is Invalid ->
   {}`) so a new state stops the build. Branches are written unqualified (`is Username ->`) unless
   the file imports or declares a same-named type.
