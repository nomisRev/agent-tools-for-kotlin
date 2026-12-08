package conduit.app

import arrow.core.raise.recover
import conduit.api.Api
import conduit.api.InvalidRequest
import conduit.api.users.RefreshSessionRequest
import conduit.api.users.SessionEnded
import conduit.api.users.SessionResponse
import conduit.api.users.Token
import conduit.api.users.Unauthenticated
import conduit.app.mvi.CallProblem
import conduit.app.mvi.attempt
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.AuthCircuitBreaker
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.sse.SSE
import io.ktor.client.plugins.timeout
import io.ktor.client.request.bearerAuth
import io.ktor.serialization.kotlinx.json.json
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import opensavvy.spine.api.div
import opensavvy.spine.client.handle
import opensavvy.spine.client.request

/**
 * Everything an [HttpClient] needs to call the API: JSON, the server's address, and [session]'s
 * access token on every request. The token is read per request, so signing in or out needs no new
 * client.
 *
 * A signed-in session never sends a request without its access token: several routes are public and
 * answer a signed-in caller differently, so an anonymous request would not come back as a
 * 401. A session that has none yet (restored from the store) gets one first ([signedInRequests]).
 *
 * A request answered 401 waits for one refresh ([refresh]) and is sent once more with the new
 * access token; the listing streams (LiveClient.kt) connect through the same path. However many
 * requests are answered 401 together, one of them refreshes and the others wait for it. A request
 * that is answered 401 again, or whose refresh was refused, ends with that 401 like any other
 * answer, so callers know of `Unauthenticated` and nothing of refreshing.
 */
context(store: SessionStore)
fun HttpClientConfig<*>.conduitApi(baseUrl: String? = null, session: Session = Session()) {
  install(ContentNegotiation) {
    json(
      kotlinx.serialization.json.Json {
        explicitNulls = true
        encodeDefaults = false
      },
    )
  }
  // Listing streams (LiveClient.kt); the engine must support SSE: OkHttp and Darwin do.
  install(SSE)
  install(HttpTimeout) {
    requestTimeoutMillis = 30_000
    connectTimeoutMillis = 10_000
    socketTimeoutMillis = 30_000
  }
  // One refresh at a time for this client, whichever of the two paths below asks for it.
  val refreshing = Mutex()
  // Before Auth: its token must be there when Auth reads the session for the same request.
  install(
    signedInRequests(
      needed = {
        session.current.value.let { it is SessionState.SignedIn && it.accessToken == null }
      },
      obtain = { client ->
        val _ = refresh(session, refreshing, store = store, client = client)
      },
    ),
  )
  install(Auth) {
    bearer {
      // The session owns the tokens: the plugin asks it for every request and keeps no copy,
      // nor of a refreshed pair ([refresh] hands it a marker without them).
      cacheTokens = false
      loadTokens {
        (session.current.value as? SessionState.SignedIn)?.accessToken?.let {
          BearerTokens(it.value, null)
        }
      }
      refreshTokens {
        if (refresh(session, refreshing, store = store, client = client)) BearerTokens("", null)
        else null
      }
      // The server has spent the refresh token once it answers: the answer is stored even when
      // the call that asked for it is cancelled, such as by leaving its screen.
      nonCancellableRefresh = true
    }
  }
  defaultRequest { baseUrl?.let { url(it) } }
}

/**
 * The app's client. The engine is the one on the platform's classpath (OkHttp on JVM and Android,
 * Darwin on iOS).
 */
context(store: SessionStore)
fun conduitClient(baseUrl: String, session: Session): HttpClient = HttpClient {
  conduitApi(baseUrl, session, store = store)
}

/** How long a refresh may take; see [exchange]. */
val REFRESH_TIMEOUT: Duration = 10.seconds

/**
 * Holds a request back while the session is signed in without an access token ([needed]), and gets
 * it one first ([obtain]): the same refresh, under the same lock, as after a 401, so requests that
 * start together share one. Like that refresh it is not cancelled with the request that asked.
 *
 * Without a connection the refresh throws, so the request fails as any call without a connection
 * and nothing was sent; the session keeps its refresh token and the next request asks again. A
 * refused refresh signs out, and the request goes on as the signed-out request it now is.
 */
private fun signedInRequests(needed: () -> Boolean, obtain: suspend (HttpClient) -> Unit) =
  createClientPlugin("SignedInRequests") {
    val client = client
    onRequest { request, _ ->
      // The refresh itself, and the sign-out's calls, carry what they need.
      if (request.attributes.contains(AuthCircuitBreaker)) return@onRequest
      if (needed()) withContext(NonCancellable) { obtain(client) }
    }
  }

/**
 * Buys a new pair with [session]'s refresh token, keeps it and saves it to the store before
 * anything waiting for it is sent. False (a 401 stands) when nobody is signed in, when the server
 * refuses the token, which also signs out, and when the session is not the one this started from
 * any more: a sign-out during the request wins over its answer. Without a connection it throws like
 * any call and [session] stays, for the next call to try again.
 *
 * Callers that waited for [refreshing] while another refresh ran find its access token in [session]
 * and ask the server nothing: when the session already has a newer pair than the one the caller
 * saw, that is true at once.
 *
 * The Auth plugin is told only "refreshed" or "not" (an empty marker, a new one each time: the
 * requests that waited recognise a refresh by a marker they have not seen); the request is sent
 * again with what `loadTokens` reads from [session], and the tokens stay in [session] alone.
 */
context(store: SessionStore, client: HttpClient)
private suspend fun refresh(session: Session, refreshing: Mutex): Boolean {
  val seen = session.current.value as? SessionState.SignedIn ?: return false
  return refreshing.withLock {
    val from = session.current.value as? SessionState.SignedIn ?: return@withLock false
    if (from.refreshToken != seen.refreshToken) return@withLock true
    val next = exchange(from)
    if (next == null) {
      session.ended(from)
      return@withLock false
    }
    if (!session.refreshed(from, next)) return@withLock false
    // A store that refuses does not undo the refresh; the session's write-through tries again.
    recover({ session.save() }) { _: StoreUnavailable -> }
    true
  }
}

/**
 * `POST /api/sessions/refresh` with the refresh token of [from], which is spent by it; null when
 * the server refuses it. Never refreshed itself: it carries no access token and its 401 stands.
 *
 * It gives up after [REFRESH_TIMEOUT], not the 30 seconds of other calls: the server honours the
 * token it replaced once more for 60 seconds after replacing it (`auth.refreshGrace`), for an
 * answer that was lost. An answer that stalls must fail early enough for the next call to ask again
 * inside that minute; after it, asking again ends the sign-in.
 */
context(client: HttpClient)
private suspend fun exchange(from: SessionState.SignedIn): SessionResponse? =
  recover(
    {
      client
        .request(
          Api / Api.Sessions / Api.Sessions.refresh,
          RefreshSessionRequest(from.refreshToken.reveal()),
        ) {
          attributes.put(AuthCircuitBreaker, Unit)
          timeout { requestTimeoutMillis = REFRESH_TIMEOUT.inWholeMilliseconds }
        }
        .handle(
          // Not null: Spine reads a handler's null as "not this failure" and throws for the status.
          { _: InvalidRequest -> raise(SessionEnded) },
          { ended: SessionEnded -> raise(ended) },
          { next: SessionResponse -> next },
        )
    },
  ) { _: SessionEnded ->
    null
  }

/**
 * Signs out: here at once, then on the server, which stops honouring the sign-in's refresh tokens.
 * What the server answers, or that it cannot be reached, changes nothing here. An access token that
 * has expired cannot name its sign-in, and a restored session has none, so the refresh token is
 * exchanged once for one that can.
 */
context(client: HttpClient)
suspend fun signOut(session: Session) {
  val ended = session.signOut() ?: return
  attempt(
    {
      val revoked = ended.accessToken?.let { revoke(it) } ?: false
      if (!revoked) exchange(ended)?.let { revoke(it.accessToken) }
    },
  ) { _: CallProblem ->
  }
}

/**
 * `DELETE /api/sessions/current` with [accessToken], outside the refreshing: false when it is not
 * accepted.
 */
@IgnorableReturnValue
context(client: HttpClient)
private suspend fun revoke(accessToken: Token): Boolean =
  client
    .request(Api / Api.Sessions / Api.Sessions.Current / Api.Sessions.Current.delete) {
      attributes.put(AuthCircuitBreaker, Unit)
      bearerAuth(accessToken.value)
    }
    .handle({ _: Unauthenticated -> false }, { _: Unit -> true })
