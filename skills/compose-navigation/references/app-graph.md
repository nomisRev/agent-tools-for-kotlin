# The graph: dependency injection by hand

Applies when you add a dependency to the app, or build or close the `Graph` and `Session`.


```kotlin
// app/shared/src/gavel/app/Session.kt
class Session(initial: SessionState = SessionState.SignedOut()) {
  val current: StateFlow<SessionState>
    field = MutableStateFlow(initial)

  fun signIn(session: SessionResponse) { current.value = SessionState.SignedIn(session) }
  @IgnorableReturnValue
  fun signOut(): SessionState.SignedIn? = ...               // By.User; the session that ended, if any
  fun unauthenticated(from: SessionState.SignedIn) { ... }  // By.Server, for a presenter's 401; ignored for an earlier sign-in
  fun noticed() { ... }                                     // the user saw "session ended": By.Server becomes By.User
  fun updated(user: UserResponse) { ... }

  // For the client's refresh (`spine-client`): both only act while the session still holds [from]'s refresh token.
  fun refreshed(from: SessionState.SignedIn, next: SessionResponse): Boolean = ...
  fun ended(from: SessionState.SignedIn) { ... }

  // The store ([session](session.md)): read once, written in one place.
  context(store: SessionStore) suspend fun keep(restoreTimeout: Duration = RESTORE_TIMEOUT, retry: Schedule<StoreUnavailable, *> = WRITE_RETRY): Nothing
  context(store: SessionStore, _: Raise<StoreUnavailable>) suspend fun save()
}

// app/shared/src/gavel/app/Graph.kt
class Graph(
  val session: Session,
  val client: HttpClient,
  private val scope: CoroutineScope = CoroutineScope(SupervisorJob()),
) {
  fun close() { scope.cancel(); client.close() }

  companion {
    context(store: SessionStore)
    fun create(baseUrl: String): Graph {
      val session = Session(SessionState.Restoring)
      val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
      val _ = scope.launch { session.keep() }
      return Graph(session, conduitClient(baseUrl, session), scope = scope)
    }
  }
}
```

- `Graph` is a plain class holding what lives as long as the app. Each platform's entry point
  builds one and passes it to `App(graph)` (`compose-app-modules`).
- No DI framework, no service locator, no `CompositionLocal` for dependencies. `App` reads the
  graph and gives each presenter what it needs: the `HttpClient` and the `Clock` as context
  arguments passed by name (`client = graph.client, clock = Clock.System`), the rest as
  ordinary parameters.
- Add a dependency by adding a property and constructing it in `create`, in dependency order.
- What differs per platform (the `SessionStore`) is built by the entry point and passed to `create`
  by name: `Graph.create(baseUrl, store = keychainSessionStore(baseUrl))`. `create` does not block:
  the session starts as `Restoring` and the graph's own scope runs `session.keep()`, which reads
  the store (for five seconds at most), then writes every change of the session through to it.
- `Session` is the one owner of the access and the refresh token. The `HttpClient` reads the
  access token from it on every request and replaces the pair when it refreshes (`spine-client`),
  so signing in or out needs no new client. Every change is one `StateFlow` update that compares
  with what it started from, so a late answer cannot undo a sign-out.
- The same shape as the server's `Dependencies`: built once, passed down, never looked up.
- Give `Graph` a `close()` that cancels its scope and calls `client.close()`. Desktop owns it until application shutdown;
  tests close it in `finally`. Android's process graph survives activity recreation.
