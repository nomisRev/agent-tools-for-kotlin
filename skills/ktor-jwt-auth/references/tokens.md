# Tokens

Applies when issuing or verifying JWTs or defining the authentication scheme.

```kotlin
// auth/Session.kt
@JvmInline value class SessionId(val value: Uuid)

/** Who makes an authenticated call: the principal of the scheme, read from the access token. */
value class Caller(val user: UserId, val session: SessionId)

// auth/Tokens.kt
class Tokens(private val env: Env.Auth, private val clock: Clock) {
  private val algorithm = Algorithm.HMAC256(env.secret)

  val scheme: AuthenticationScheme<Caller, Unit> = jwt<Caller>("conduit") {
    val required = JWT.require(algorithm).withIssuer(env.issuer)
      .withClaimPresence("exp").withClaimPresence("uid").withClaimPresence("sid")
    verifier((required as JWTVerifier.BaseVerification).build(VerifierClock(clock)))
    validate { credential ->
      val user = credential.payload.getClaim("uid").asLong()
      val session = credential.payload.getClaim("sid").asString()?.let(Uuid::parseOrNull)
      if (user != null && session != null) Caller(UserId(user), SessionId(session)) else null
    }
    onUnauthorized = UnauthorizedHandler { call.respond(HttpStatusCode.Unauthorized, Unauthenticated) }
  }

  fun issue(user: UserId, session: SessionId, expiresAt: Instant): Token = Token(
    JWT.create()
      .withIssuer(env.issuer)
      .withClaim("uid", user.value)
      .withClaim("sid", session.value.toString())
      .withExpiresAt(expiresAt.toJavaInstant())
      .sign(algorithm)
  )
}

private class VerifierClock(private val clock: Clock) : java.time.Clock() {
  override fun instant(): java.time.Instant = clock.now().toJavaInstant()
  override fun getZone(): ZoneId = ZoneOffset.UTC
  override fun withZone(zone: ZoneId): java.time.Clock = this
}
```

- `jwt` is `io.ktor.server.auth.jwt.jwt`. Its type argument is the principal: a domain value, not
  a JWT type. `validate` answers null for a claim it cannot read: that call is unauthenticated.
- java-jwt checks `exp` only when the token has one: `withClaimPresence("exp")` refuses a signed
  token that never expires. Tested with tokens signed by the test's secret that lack `exp`, `uid`
  or `sid` (Gavel `server/test/SessionsTest.kt`).
- `onUnauthorized` answers with the `Unauthenticated` failure the endpoints declare for 401, so
  the client's `handle` receives a missing, malformed or expired token as that failure. Tested
  with no token, a garbage token and an expired one (Gavel `UsersTest`, `SessionsTest`).
- `UnauthorizedHandler { ... }` runs with the routing context as receiver: `call` is in scope, the
  cause is the lambda's parameter.
- Expiry follows the application's clock. `JWT.require(...).build()` reads the system clock; only
  `JWTVerifier.BaseVerification.build(java.time.Clock)` takes one, hence the cast and the adapter.
  A token is refused from its `exp` second on.
- `Tokens` is a property of `Dependencies`, built once in `dependencies` as
  `Tokens(env.auth, clock)` with the clock `Dependencies` holds, and passed by name to the route
  functions. A test that moves time builds `Tokens(env.auth, clock)` with its own clock in the
  harness's per-test `Dependencies(...)` (`postgres-testcontainers`). Gavel's `Tokens` takes its
  clock differently; this form was not run in this harness.
- The expiry is data: the route computes `now + rules.accessLifetime` from the `Clock` it has and
  passes it to `issue`. `rules` holds the `auth` lifetimes, typed `Duration` fields of `Env.Auth`
  read as they are (`ktor-service-lifecycle`, configuration).
- `Token` is a value class in the `api` module; `SessionResponse(accessToken, refreshToken, user)`
  returns it from register, login and refresh ([refresh-tokens](refresh-tokens.md)).
- Put in the token only ids. Everything else is loaded when needed.
