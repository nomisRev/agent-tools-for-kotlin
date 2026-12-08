# Reacting to the session

Applies when the app depends on who is signed in, on sign-out or expiry, or on keeping the session across recreation and restarts.


## Three states

```kotlin
// app/shared/src/gavel/app/Session.kt
sealed interface SessionState {
  data object Restoring : SessionState                       // the store has not answered yet
  data class SignedOut(val by: By = By.User) : SessionState { enum class By { User, Server } }
  data class SignedIn(val refreshToken: RefreshToken, val user: UserResponse, val accessToken: Token?, val signIn: Int) : SessionState
}
```

- `Restoring` stays inside `App`: no screen and no presenter is composed until the store answered,
  so presenters only ever meet signed in or signed out. The read takes milliseconds; `App` draws
  the empty themed surface for it, no spinner.
- `SignedIn.accessToken` is null from a restore until the first refresh: the store keeps the
  refresh token and the user, never the access token.
- Why the session is signed out is part of the state, not a second flag. `By.Server` (a refused
  refresh, or a 401 nothing could refresh) makes the sign-in screen say "Your session ended. Sign
  in again."; `By.User` (signed out, or never signed in) says nothing.
- `SignedIn.signIn` numbers the sign-ins of the process: a sign-in or a restore starts one, a
  refresh and a changed profile continue it. Tokens change within a sign-in, so this number is
  what tells a late answer for an earlier sign-in from the current one.

```kotlin
@Composable
fun App(graph: Graph) {
  val state by graph.session.current.collectAsStateWithLifecycle()
  MaterialTheme {
    Surface(Modifier.fillMaxSize()) {
      // One call for signed in and signed out: its back stack lives across the two.
      if (state != SessionState.Restoring) Screens(graph, state)
    }
  }
}

@Composable
private fun Screens(graph: Graph, session: SessionState) {
  val user = (session as? SessionState.SignedIn)?.user
  val signedIn = user != null
  val backStack = rememberNavBackStack(routes, if (signedIn) Route.Home else Route.SignIn)
  LaunchedEffect(signedIn) {
    if (backStack.any { (it as Route).signedIn != signedIn }) {
      val root = if (signedIn) Route.Home else Route.SignIn
      backStack.add(root)            // the new root first, so the stack is never empty
      backStack.removeAll { it != root }
    }
  }
  // NavDisplay ...
}
```

Each route says whether it belongs to the signed-in graph (`val signedIn: Boolean`); see `App` and
`Screens` in `app/shared/src/gavel/app/App.kt`. `Screens` is called from one place for both
states: two calls (one per `when` branch) would be two compositions, and signing in would start
with a new back stack. Never edit the back stack during composition; do it in a callback or a
`LaunchedEffect`.

A back stack that Navigation 3 saved before the process died is restored when `Screens` first
composes, after the restore, and the effect above then checks it against the restored session:
signed in, the user is back on the screen they left; signed out, on the sign-in screen.

## Signing out, and a session the server ended

A presenter that receives `Unauthenticated` from an endpoint ends the sign-in it was shown for,
through a callback; the effect above then moves the app to the sign-in screen:

```kotlin
val signedInAs = session as? SessionState.SignedIn      // in Screens
val unauthenticated: () -> Unit = { signedInAs?.let(graph.session::unauthenticated) }
// entry: profilePresenter(events, client = graph.client, onUnauthenticated = unauthenticated, ...)
```

`session.unauthenticated(from)` does nothing when `from.signIn` is not the current sign-in: a 401
that arrives late, for the session before a sign-out and a new sign-in, must not end the new one
(and so clear it from the store). `ended(from)` and `refreshed(from, next)` guard the same way,
by the refresh token.

An expired access token is not that case: the client refreshes the session and sends the request
again before any presenter hears of it (`spine-client`, configuration). `Unauthenticated` reaches a
presenter only when the refresh was refused, and then the client has signed out already
(`session.ended(from)`, `By.Server`); the callback covers a 401 that nothing could refresh.

The sign-in presenter is given the reason and reads it once, as its first status; an edit or a
submit replaces it like any other status (`signInPresenter` in `users/SignIn.kt`). The reason is
used up at that moment, and when the user leaves the screen (`SignInEvent.Left`): the presenter
drops the line and calls `onNoticed`, and `session.noticed()` turns `By.Server` into `By.User`.
Both are needed. The way back from the sign-up screen shows the same entry, whose presenter kept
its status; and where sign-up is the only entry, "Sign in" builds a new entry, whose presenter
reads the reason from the session.

```kotlin
entry<Route.SignIn> {
  val (model, send) = present<SignInEvent, SignInModel> { events ->
    signInPresenter(events, signedOutBy, graph.session::noticed, graph.session::signIn, client = graph.client)
  }
  SignInScreen(model, send, onSignUp = { send(SignInEvent.Left); backStack.add(Route.SignUp) })
}
```

The Sign out button tells the server too, in a scope that outlives the screen it is on:

```kotlin
val scope = rememberCoroutineScope()                     // in Screens, above NavDisplay
val signOut: () -> Unit = { scope.launch { signOut(graph.session, client = graph.client) } }
```

`signOut` forgets the session first (`By.User`), so the redirect happens at once and whatever the
server answers; see `signOut` in `app/shared/src/gavel/app/ApiClient.kt`.

## Keeping the session: the store

```kotlin
// app/shared/src/gavel/app/SessionStore.kt
value class StoredSession(val refreshToken: RefreshToken, val user: UserResponse)

data object StoreUnavailable              // locked or denied, no keychain service, a keystore failure

interface SessionStore {
  context(raise: Raise<StoreUnavailable>) suspend fun load(): StoredSession?   // null: nothing stored
  context(raise: Raise<StoreUnavailable>) suspend fun save(session: StoredSession)
  context(raise: Raise<StoreUnavailable>) suspend fun clear()
}

fun sessionStore(
  read: suspend Raise<StoreUnavailable>.() -> String?,
  write: suspend Raise<StoreUnavailable>.(String) -> Unit,
  delete: suspend Raise<StoreUnavailable>.() -> Unit,
): SessionStore

// app/shared/src/gavel/app/Session.kt, in Session
context(store: SessionStore)
suspend fun keep(restoreTimeout: Duration = RESTORE_TIMEOUT, retry: Schedule<StoreUnavailable, *> = WRITE_RETRY): Nothing
context(store: SessionStore, _: Raise<StoreUnavailable>)
suspend fun save()   // `keep` runs it as `recover({ this.retry(retry) { save() } }) { _: StoreUnavailable -> }`; `this.`, because the `retry`
                    // parameter, a `Schedule` and so a `fun interface` with `invoke`, shadows the function
```

- The store is a collaborator: a function that uses it takes `context(store: SessionStore)`, and
  it is passed by name at the edge (`Graph.create(baseUrl, store = keychainSessionStore(baseUrl))`)
  and in tests. Each platform builds its own over `sessionStore(read, write, delete)`, which owns
  the JSON form and the rule that text which is not a session counts as nothing stored and is deleted:

  | Platform | File | Keeps the text in |
  |---|---|---|
  | desktop | `app/desktop/src/gavel/desktop/KeychainSessionStore.kt` | the OS keychain (`compose-app-modules`, desktop) |
  | Android | `app/android/src/gavel/android/EncryptedFileSessionStore.kt` | a file in `filesDir`, AES-GCM with a key in the Android Keystore |
  | iOS | `app/shared/src@ios/gavel/app/KeychainSessionStore.kt` | a generic password in the Keychain (compiled, not run) |

- Store the refresh token and what the UI needs before its first call (the user). Never the access
  token, never a password, and no token in a route or in saved state.
- **Two answers that are not a session, kept apart.** "Nothing stored" is null. "The storage did
  not do it" is `StoreUnavailable`, raised, and nothing is removed for it: a platform store deletes
  only data it knows to be bad (text that does not decode, a file that fails authentication),
  never because the keychain or keystore failed this once. A platform store also turns its
  platform's fatal errors into `StoreUnavailable` itself (a native library that does not load is a
  `LinkageError`, which Arrow's `catch` rethrows by design); the common code catches the rest.
- **`session.keep()` is what the graph runs** ([app-graph](app-graph.md)): it restores, then writes
  through, until cancelled.
- **Restore** replaces `Restoring` by signed in (no access token, no request) or signed out. The
  start is also signed out, with the store untouched, when the store is unavailable, throws, or
  has not answered after `restoreTimeout` (5 s: the operating system may be asking the user for
  access to the keychain, and the window must not stay blank). The read runs beside the wait
  (`async`, then `withTimeoutOrNull { await() }`), not inside it: a store that blocks its thread
  does not hear a cancellation. A sign-in after such a start is saved like any other.
- **Write through in one place**: `Session.save()` compares the session with what it last read or
  wrote and saves or clears. `keep` calls it for every change of `current` (`collectLatest`), so a
  sign-in, a changed profile, a sign-out and an ended session need no code of their own, and no
  presenter knows of the store.
- **After a refresh, save before the waiting call is sent.** The server replaces the refresh token
  at every refresh, so the client's `refresh` calls `session.save()` itself (a refusing store is recovered from, the write-through tries again), under the same lock,
  before it returns. If the process dies between the server's answer and the save, the store
  holds the replaced token: the server honours it once more within its grace (60 s), after that
  the next start ends with "Your session ended".
- **A refused write does not end the running session, and is tried again**: `keep` retries it by
  the `retry` schedule (after 1, 2, 4 and 8 s), because after a sign-out there may be no next
  change to carry the clear, and after a refresh the next one may be a token lifetime away. Each
  try writes the session as it is then, never as it was when the write failed, and a change in
  between starts over with that change: a sign-in during the retries of a clear ends with the new
  session stored. When the schedule is used up, the next change is the next try, and what is lost
  is the next start: it finds what was stored before.
- The timeout and the schedule are parameters: tests pass a schedule without waits
  (`Schedule.recurs(4)`), and one test runs the defaults on a `TestScope` it advances.

## A signed-in session never sends a request anonymously

Public routes answer a signed-in caller differently (a listing, the feed), so "no access token,
401, refresh" does not protect them: without a token they answer 200 for nobody. A restored
session has no access token, so the client gets one before the request is sent: a small plugin
installed before `Auth` (`signedInRequests` in `ApiClient.kt`) runs the same `refresh`, under the
same lock, as a 401 does. Requests that start together share one refresh; the ones that waited
find the new pair in the session and ask nothing.

- Without a connection that refresh throws: the request fails as `CallProblem.Unreachable`, the
  screen shows its "no connection" state, the session and the store are untouched, and the next
  call tries again.
- A refused refresh signs out (`By.Server`) and clears the store; the request then goes out as the
  signed-out request it has become, and the redirect discards its screen.

## Tests

`app/shared/test/RestoreTest.kt`, with `StoreDouble` (`StoreDouble.kt`), an in-memory
`sessionStore` that can be made unavailable, throwing or silent when read, and to refuse the next
writes. `calls(answer, signedIn = null, stored = storing(first)) { }` starts the session as the
graph does (`keep`); `scenario` does the same and starts the presenter once the restore is over.
Assert the order of requests and their
`Authorization` (`[first.refreshing(), "GET /api/me"]`, `[null, second.bearer()]`), and the store
with `stored.holds()`; a write the collector makes is awaited with `stored.awaitHolds(...)`, the
save of a refresh is not: it has happened when the call returns. Cover: nothing stored, a stored
session, a refused refresh, no connection, undecodable text, a store that is unavailable, throws
or does not answer, refused writes that then succeed, a sign-in during those retries, a late 401
for an earlier sign-in (`SessionTest`), the line not shown twice, a public call, several calls at
once.

A presenter survives activity recreation but its originally captured callbacks can reference the
old composition. Do not retain an activity or a composition-owned back stack in a long-lived
callback. Deliver navigation outcomes to the current entry, or update callback references when
reattaching the host; verify rotation during a request on Android.

## Verified, and not

- Desktop (macOS Keychain) against the real server: restart signed in with the refresh before the
  first call, sign-out then restart signed out, a server that no longer knows the sign-in ends on
  the sign-in screen with the line and an empty keychain, a token replaced during the run is the
  one found at the next start.
- Android emulator: `am kill` on the profile screen returns to the profile screen, signed in;
  force-stop returns signed in at the feed; sign-out removes the file. The file holds no readable
  token or email.
- The iOS store compiles for both targets; no iOS app ran it.
- Not verified: deep links, bottom navigation with a stack per tab, transitions, and a keychain
  that is locked, denied or asking the user on a real machine (tests use the store double).
