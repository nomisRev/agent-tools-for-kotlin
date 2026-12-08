# Registration, login and passwords

Applies when writing registration or login, or hashing and comparing passwords.

## Registration and login

```kotlin
context(persistence: Persistence, hasher: PasswordHasher, tokens: Tokens, secrets: SessionSecrets, clock: Clock)
fun Route.userRoutes(rules: SessionRules) {
  routeWithRaise(Api.Users.register) {
    val registration = Registration(body)
    val password = hasher.hash(registration.password)                  // outside the transaction
    val session = secrets.sessionId()
    val refreshToken = secrets.refreshToken()
    val now = clock.now()
    val user = persistence.transact {
      register(registration, password).also { openSession(it.id, session, refreshToken.hash(), rules, now) }
    }
    respond(user.session(session, refreshToken, rules, now), HttpStatusCode.Created)
  }

  routeWithRaise(Api.Sessions.create) {
    val credentials = Credentials(body)
    val session = secrets.sessionId()
    val refreshToken = secrets.refreshToken()
    val now = clock.now()
    val stored = persistence.transact { storedCredentials(credentials.email) }
    val matches = hasher.matches(credentials.password, stored?.password)   // also for an unknown email
    if (stored == null || !matches) raise(WrongCredentials)
    val (user, password) = stored
    // Opens the sign-in only if `password` is still the stored hash (share-locks the user's row).
    persistence.transact { signIn(user.id, password, session, refreshToken.hash(), rules, now) }
    respond(user.session(session, refreshToken, rules, now), HttpStatusCode.Created)
  }
}

context(tokens: Tokens)
fun User.session(session: SessionId, refreshToken: RefreshToken, rules: SessionRules, now: Instant): SessionResponse =
  SessionResponse(tokens.issue(id, session, now + rules.accessLifetime), refreshToken, toResponse())
```

The routes are Gavel's (`server/src/gavel/users/UserRoutes.kt`), written here with the companion
`invoke` and one failure type; this form was not run in this harness.

- The use cases raise what the endpoints declare: `register` is
  `context(_: Transaction, _: Raise<UserConflict>)`, `signIn` raises `WrongCredentials`. Both types
  live in `api`; there is no server-side twin and no `mapX` wrapper (`spine-routes`).
- `PasswordHasher` and `Tokens` are collaborators: context parameters of the route function, passed
  by name in `Application.app` (`ktor-service-lifecycle`). The use cases get the hash as data.
- Login answers one failure, `WrongCredentials`, for an unknown email and for a wrong password.
- Both start a sign-in: its id and first refresh token are made before the transaction and stored
  by `openSession` ([refresh-tokens](refresh-tokens.md)); the access token is issued in the route,
  after the transaction committed. Login's second transaction (`signIn`) checks that the hash it
  verified is still stored, so a login cannot outlive a password change that committed in between.

## Passwords

`Password` (`validated-values`) is never serialized or printed. Store a salted, slow hash, never
the password (Tally `server/src/tally/users/PasswordHasher.kt`):

```kotlin
class PasswordHash(val hash: ByteArray, val salt: ByteArray)

/** Salted PBKDF2-HMAC-SHA512. */
class PasswordHasher(private val iterations: Int) {
  private val random = SecureRandom()
  private val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA512")

  private val unknownUser: PasswordHash =
    salt().let { salt -> PasswordHash(derive("no account has this password".toCharArray(), salt), salt) }

  suspend fun hash(password: Password): PasswordHash = withContext(Dispatchers.Default) {
    val salt = salt()
    PasswordHash(derive(password.reveal().toCharArray(), salt), salt)
  }

  /**
   * Without a [stored] hash, compares against a fixed one and answers false: an unknown username
   * costs what a wrong password does.
   */
  suspend fun matches(password: Password, stored: PasswordHash?): Boolean = withContext(Dispatchers.Default) {
    val against = stored ?: unknownUser
    val equal = MessageDigest.isEqual(derive(password.reveal().toCharArray(), against.salt), against.hash)
    equal && stored != null
  }

  private fun salt(): ByteArray = ByteArray(16).also(random::nextBytes)

  private fun derive(password: CharArray, salt: ByteArray): ByteArray =
    factory.generateSecret(PBEKeySpec(password, salt, iterations, 512)).encoded
}
```

- The iteration count is configuration, with no default in the class: `Env.Passwords(val
  iterations: Int)`, `passwords: { iterations: 210000 }` in `application.yaml` (OWASP's figure for
  PBKDF2-HMAC-SHA512), and `PasswordHasher(env.passwords.iterations)` in `dependencies`. The test
  harness's `Env` says `Env.Passwords(iterations = 1)`, so no test waits for a hash.
- Both functions suspend and run on `Dispatchers.Default`: hashing is slow on purpose and must
  never run inside `persistence.transact`, where it would hold a connection; a non-suspending
  transaction block cannot call them.
- Compare with `MessageDigest.isEqual` (constant time).
- An unknown user is compared with a fixed hash built at construction, so the response time does
  not tell which names exist; the lookup answers null rather than raising before the comparison.
  Every attempt then costs a full hash: a public login needs a rate limit.

## In the app

The client sends the access token on every request through its configuration; see `spine-client`.
