# Configuration, in the app's shared module

Applies when creating or changing the app's `HttpClient` configuration, its dependencies or its lifetime.

`dev.opensavvy.spine:client` 0.12.2 on Ktor client 3.6.0. The endpoint tree in `api` plus the
Spine client is the typed client; there is no client module and nothing to generate. Compiled for
JVM, Android and iOS; exercised against the running server in the server's tests and against a
mock engine in the app's presenter tests. Run on an Android emulator against the server in Gavel slice 1 (`android-cli`).

The only code to write is the `HttpClient` configuration, in the common source set of the app's
`shared` module (`app/shared/src/`). Copy [assets/ApiClient.kt](../assets/ApiClient.kt) and change the
package and names:

```kotlin
context(store: SessionStore) fun HttpClientConfig<*>.conduitApi(baseUrl: String? = null, session: Session = Session())
context(store: SessionStore) fun conduitClient(baseUrl: String, session: Session): HttpClient
context(client: HttpClient) suspend fun signOut(session: Session)
// The asset is authoritative for JSON/null handling, timeouts, bearer headers and refreshing.
```

The asset also installs `SSE` (`io.ktor.client.plugins.sse.SSE`) for server-sent event streams; drop it
if the app reads none. OkHttp and Darwin support it. Change the package, imports and names.

- Dependencies of `app/shared`: the `api` module, `spine-client`, `ktor-client-engine-defaults`,
  `$ktor.client.auth`, `$ktor.client.contentNegotiation`, `$ktor.serialization.kotlinx.json`
  (`kotlin-toolchain-project` shows the `module.yaml`).
- `io.ktor:ktor-client-engine-defaults` (Ktor 3.6.0) supplies the engine for every platform, so
  `HttpClient { }` in common code needs no engine argument and no platform source set.
- The `Session` (`compose-navigation`) is the one owner of the access and the refresh token. The
  client reads the access token from it on every request; signing in or out needs no new client.
- The `SessionStore` (`compose-navigation`, session) keeps the refresh token between runs. The
  client needs it for one thing: saving the pair of a refresh before the waiting request is sent.
- Create one client for the app's lifetime, in the app's `Graph`, which also owns the `Session`.

## A 401, refreshing and signing out

The server issues a short-lived access token and a refresh token that is spent by its one use
(`ktor-jwt-auth`). The asset mends an expired access token inside the client, with Ktor's `Auth`
plugin (`io.ktor:ktor-client-auth` 3.6.0, `bearer { }`):

```kotlin
val refreshing = Mutex()                                  // one refresh at a time, whichever path asks
install(signedInRequests(                                 // before Auth: see "never anonymous" below
  needed = { session.current.value.let { it is SessionState.SignedIn && it.accessToken == null } },
  obtain = { client -> val _ = refresh(session, refreshing, store = store, client = client) },
))
install(Auth) {
  bearer {
    cacheTokens = false                                   // the Session owns the tokens
    loadTokens { (session.current.value as? SessionState.SignedIn)?.accessToken?.let { BearerTokens(it.value, null) } }
    refreshTokens { if (refresh(session, refreshing, store = store, client = client)) BearerTokens("", null) else null }
    nonCancellableRefresh = true
  }
}
```

- **A signed-in session never sends a request anonymously.** A session restored from the store
  has a refresh token and no access token, and public routes answer 200 without one, so no 401
  would ever start a refresh. `signedInRequests` is a plugin of a few lines
  (`createClientPlugin { onRequest { } }`) installed before `Auth`: while the session is signed in
  without an access token it runs `refresh` first, in `NonCancellable` like the plugin's refresh,
  and `Auth` then finds the token for the same request. Ktor 3.6.0's `loadTokens` is suspending
  but has no `HttpClient` to call with and, with `cacheTokens = false`, no lock: do not refresh
  there.
- `refresh` takes the lock, reads the session again, and asks the server only if the session still
  holds the refresh token the caller saw; a caller that waited for another's refresh returns at
  once. That is what makes requests that start together after a restore share one refresh, and
  what keeps the two paths (before a request, after a 401) from spending the same token twice.
- After `session.refreshed(from, next)` it calls `session.save()` before returning: the server has
  replaced the refresh token, and the store must have the new one before anything else happens.
  A store that refuses does not undo the refresh (`val _ = session.save()`); the session's
  write-through tries again.

- A request answered 401 waits for one refresh and is sent once more with the new access token.
  Requests answered 401 together share that refresh: the plugin runs `refreshTokens` under a lock
  and the others reuse its result. A request answered 401 again is not refreshed a second time
  (the plugin tries a provider once per request); it ends as the endpoint's `Unauthenticated`.
- `cacheTokens = false`: the plugin otherwise keeps its own copy of the tokens, which outlives a
  sign-out until `clearToken()` is called. With it off, `loadTokens` runs for every request.
- The plugin still keeps what `refreshTokens` returns, across a sign-out, to tell "refreshed" from
  "not"; the request is sent again with what `loadTokens` reads. So `refreshTokens` returns
  `BearerTokens("", null)`, a new instance each time (the requests that waited compare instances),
  and no token exists outside the `Session`.
- The refresh request has its own request timeout of 10 seconds (`REFRESH_TIMEOUT`,
  `timeout { }` on the request); other calls keep 30. The server honours a refresh token it
  replaced once more for 60 seconds (`auth.refreshGrace`), for an answer that was lost: a refresh
  that stalls must fail early enough for the next call to ask again inside those 60 seconds.
  After them, asking again with the replaced token ends the sign-in. Keep the timeout well under the grace.
- The refresh request, and the requests of `signOut`, carry `AuthCircuitBreaker` in their
  attributes (`markAsRefreshTokenRequest()` sets the same): the plugin adds no header to them and
  lets their 401 stand, so a refused refresh is never refreshed in turn.
- The failure lambdas of the refresh raise (`raise(SessionEnded)`), never return `null` ([calling](calling.md)):
  a `null` there turns a refused refresh into `SpineReceptionException`, and nobody is signed out.
- `refresh` reads the pair from the `Session` when it starts and stores the answer with
  `session.refreshed(from, next)`, which only replaces that same pair. After a sign-out during the
  request the answer is dropped and the 401 stands: a late answer signs nobody in.
- A refused refresh (`SessionEnded`) calls `session.ended(from)`, which signs out, and returns
  false: the request ends as the endpoint's `Unauthenticated`, like any 401. Before a request
  (a restored session) the request then goes out without a token, as the signed-out request it is.
- A refresh without a connection throws like any call: the request ends as
  `CallProblem.Unreachable`, the session stays, and the next 401 refreshes again.
- `nonCancellableRefresh = true`: a refresh whose caller is cancelled (the user left the screen)
  still stores its answer. Without it the server has spent the token and the app never heard the
  new one, and the next refresh after the grace ends the sign-in.
- Server-sent event streams connect through the same path: a 401 when connecting is refreshed and
  connected once more. The 401 that is left arrives as `SSEClientException` with
  `response.status == Unauthorized`; map it to its own problem and do not reconnect on it.
- `signOut(session, client = client)` forgets the session first, so the UI reacts at once, then
  sends `DELETE /api/sessions/current` with the access token it held. An expired access token
  cannot name its sign-in: the pair is exchanged once and the delete sent with the new one. Any
  failure is ignored. A restored session without an access token is exchanged first in the same
  way. Launch it in a scope that outlives the screen with the button (a `rememberCoroutineScope()`
  above `NavDisplay`); a presenter's `Unauthenticated` callback is `session.unauthenticated(from)`
  for the sign-in it was shown for (`compose-navigation`, session), which has nothing to tell the server.
- MockEngine has no `SSECapability` and does not apply the SSE plugin's response adapter; a test
  that streams through it needs both (`StreamingMockEngine` and `stream` in
  `app/shared/test/ClientScenario.kt`). The refreshing is tested in `app/shared/test/RefreshTest.kt`,
  a restored session's first calls in `app/shared/test/RestoreTest.kt`.
