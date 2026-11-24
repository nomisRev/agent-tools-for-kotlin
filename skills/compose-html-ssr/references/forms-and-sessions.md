# Forms, sign-in sessions and cross-site requests

Applies when writing a form, a page that needs a sign-in, the session cookie or the check of
cross-site requests. Built and tested in Tally's slice 1 (accounts): `server/src/tally/accounts/`,
`server/src/tally/sessions/`, `server/src/tally/page/LocalPath.kt`, `server/test/AccountsTest.kt`,
`server/test/CrossSiteTest.kt`, `browser-checks/accounts.mjs` in `~/Developer/tally`. Copy from
there; this file is the rules and what the libraries do not say.

## A form: Post/Redirect/Get

The raw form is a class of strings in `api`; its validated type is built by that type's companion
`invoke`, `Registration(form)` (`api-requests-responses`). The form is filled from
`call.receiveParameters()`; a missing field counts as empty, so its rule reports it.

```kotlin
post("/register") {
  val fields = call.receiveParameters()
  val next = LocalPath(fields["next"])
  val form = RegisterForm(fields["username"].orEmpty(), fields["email"].orEmpty(), fields["password"].orEmpty())
  when (call.visitor) {
    is SignedIn -> call.seeOther(next)
    Anonymous -> call.submitRegistration(form, next)
  }
}

context(persistence: Persistence, hasher: PasswordHasher, clock: Clock)
private suspend fun ApplicationCall.submitRegistration(form: RegisterForm, next: LocalPath) {
  val registration =
    recover({ Registration(form) }) { invalid: InvalidRequest ->
      return registerAgain(HttpStatusCode.UnprocessableEntity, form, next, invalid.fields)
    }
  val password = hasher.hash(registration.password) // slow: before the transaction
  val now = clock.now()
  val user =
    recover({ persistence.transact { register(registration, password, now) } }) {
      conflict: RegistrationConflict ->
      return registerAgain(HttpStatusCode.Conflict, form, next, fieldsOf(conflict))
    }
  startSession(user)
  seeOther(next)
}
```

- The handler branches on who is asking with a `when` over the sealed `Visitor`; the work of the
  anonymous branch is a function of its own, so it leaves a failure with a plain `return`.
- `register` raises `RegistrationConflict`, which lives in `api`: the use case raises what the
  page answers, with no server-side twin of it.
- Success answers `303 See Other` with a `Location` (`seeOther`), so a reload does not post again.
- A failure renders the same form again with its status, not a redirect: 422 for broken rules, 409
  for a conflict, 401 for a refused sign-in. Each field's messages are in an element whose id the
  input names with `aria-describedby`, the input has `aria-invalid="true"`; a message that belongs
  to no field is a `role="alert"` paragraph. What was typed is sent back in `value`, a password
  never.
- Every conflict at once: PostgreSQL reports only the first unique constraint an insert breaks, so
  look up the other columns in the same transaction before the insert, and keep the constraint
  mapping (`violatesUnique`) for a race.
- The Compose HTML renderer escapes text and attribute values; a page escapes nothing itself
  (tested with `"><b>x` typed back into a 422 page).
- A GET never changes anything. Sign-out is a form with a button, `POST /sign-out`.

## Where to go next

`next` (a query parameter of the GET, a hidden field of the form) is accepted only as a
`LocalPath`: it starts with `/`, not `//` or `/\`, and holds no control character (browsers drop
tabs and newlines, so `/\t/evil.com` becomes `//evil.com`). Anything else becomes `/`.

## The session: Ktor's typed session auth

Do not write a session store, cookie or plugin of your own: `ktor-server-auth`,
`ktor-server-sessions` and `ktor-server-csrf` (3.6.0) cover them. The typed API is
`@ExperimentalKtorApi`: opt in with `io.ktor.utils.io.ExperimentalKtorApi` in the module's
`optIns`.

```kotlin
// server/src/tally/sessions/UserSession.kt
@Serializable data class UserSession(val user: UserId)

sealed interface Visitor
data class SignedIn(val user: User) : Visitor
data object Anonymous : Visitor

typealias Visitors = SessionAuthenticationScheme<UserSession, Visitor>
typealias VisitorContext = OptionalPrincipalContext<Visitor>

context(persistence: Persistence, storage: SessionStorage)
fun visitors(secureCookie: Boolean): Visitors =
  session<UserSession, Visitor>(SESSION_COOKIE) {
    transport =
      SessionTransportType.CookieId(storage) {
        // Ktor 3.6.0's default, URI_ENCODING, answers a cookie that is no URL encoding with a 500.
        cookie.encoding = CookieEncoding.RAW
        cookie.path = "/"
        cookie.httpOnly = true
        cookie.secure = secureCookie
        cookie.sameSite = SameSite.Lax
        cookie.maxAgeInSeconds = SESSION_LIFETIME.inWholeSeconds
      }
    validate { session ->
      val user = persistence.transact { UserTable.findById(session.user) }
      if (user == null) {
        call.sessions.clear<UserSession>()
        Anonymous
      } else {
        SignedIn(user)
      }
    }
  }

context(_: VisitorContext)
val ApplicationCall.visitor: Visitor
  get() = principalOrNull ?: Anonymous

fun ApplicationCall.startSession(user: User) {
  sessions.set(UserSession(user.id))
}

fun ApplicationCall.endSession() {
  sessions.clear<UserSession>()
}
```

```kotlin
// Application.app
routing {
  val visitors =
    visitors(dependencies.site.secureCookie, persistence = persistence, storage = dependencies.sessions)
  install(visitors)
  homeRoutes(visitors)
  accountRoutes(visitors, persistence = persistence, hasher = dependencies.hasher, clock = clock)
}
```

- The principal is a `Visitor`: `SignedIn(user)` or `Anonymous`. `validate` answers `Anonymous` for
  a session whose account is gone, after `call.sessions.clear<UserSession>()`, and never null:
  `authenticateWithOptional` lets a request through without a principal only when it sent no
  credentials, and sends a rejected one to the unauthorized handler. `orAnonymous` does not help: in
  3.6.0 it exists only on `SimpleAuthenticationScheme` and falls back only without credentials.
- The scheme's collaborators are context parameters (`persistence`, the session `storage`), passed
  by name; `secureCookie` is a setting, a plain parameter. Route functions take the scheme as a
  plain parameter: `fun Route.homeRoutes(visitors: Visitors)`.
- A page that shows who is signed in is in `authenticateWithOptional(visitors) { … }`; its routes
  are `context(_: VisitorContext)` and read `call.visitor`. A page that needs a sign-in is in
  `authenticateWith(users, onUnauthorized = signInFirst)`, where `users` is
  `visitors.mapPrincipal { … }` with a `when` over the two cases answering the user or null
  (`accounts/AccountRoutes.kt`); the mapped scheme shares the provider, and its null answers
  `signInFirst` (clears the session, 303 to `/sign-in?next=<path and query>`). Keep the two blocks
  siblings, so `validate` runs once per request.
- The cookie carries Ktor's id only (`generateSessionId`, 256 bits) and the session value only the
  user's id.
- The storage owns expiry (`sessions/InMemorySessionStorage.kt`): it records when each entry was
  written, `read` refuses an entry `lifetime` after that (by the `Clock` it was built with, not
  extended by use), and a write drops the ended ones; Ktor's `SessionStorageMemory` never does.
  An expired session therefore never reaches `validate`: Ktor finds no session and clears the
  cookie. `read` signals "no such session" with `NoSuchElementException`, which is what Ktor
  3.6.0's `SessionTrackerById` expects. Ktor's `Max-Age` uses wall time and only tells the browser.
- Ktor 3.6.0 keeps the id a request presented for a new session only while the storage still finds
  it. A sign-in after an expired or unknown session gets a new id from Ktor itself; sign-out
  deletes the entry.
- Deleting an account must delete its sessions (Tally has no deletion yet): the storage still finds a
  session whose account row is gone, so the next sign-in from that browser would be stored under
  the same id, and Ktor has no public way to issue a new one.
- The cookie header ends in `; $x-enc=RAW`; browsers ignore it.

## Cross-site requests

```kotlin
install(CSRF) {
  allowOrigin(dependencies.site.origin.toString()) // a setting, not the Host header
  onFailure { respond(HttpStatusCode.Forbidden) } // default: 400
}
```

Installed on the application, so it also covers the unauthenticated register and sign-in posts
(the scheme's own `csrfProtection` covers only its routes). It exempts GET, HEAD and OPTIONS. Without
`Origin` it compares the `Referer` with its path cut but its query kept, so a POST from a page with
a query is refused; browsers send `Origin` on every form POST. Test that a refused POST changed
nothing, not only its 403.

The origin is an `io.ktor.http.Url` field of the `@Serializable` `Env`, decoded from the YAML.
`Url` (Ktor 3.6.0) refuses no text and the plugin compares the texts: with a trailing slash, a
path, an uppercase host or no scheme the server starts and refuses every POST. Write it as the
browser sends it, `https://tally.example.com`.

## Tests

The test client of a form keeps cookies, does not follow redirects and sends the origin:

```kotlin
createClient {
  followRedirects = false // a form's answer is the 303 the test reads
  install(HttpCookies)
  if (origin != null) defaultRequest { header(HttpHeaders.Origin, origin) }
}
```

A second `defaultRequest` keeps the test host's base URL. Post with `submitForm`. The harness
builds each test's `Dependencies(...)` from the shared `persistence` and `hasher`, a `TestClock`
and an `InMemorySessionStorage(clock, SESSION_LIFETIME)` on that clock (`server/test/Harness.kt`). Per
form: the success (303, `Location`, the whole `Set-Cookie`), each broken rule (422, the message
beside its field, the values kept, no password in the document), each conflict, a refused POST
(403, nothing created), an unsafe `next`, expiry by the clock and sign-out ending the session.

In a browser check, a document answered with 422 or 401 is logged by Chrome as "Failed to load
resource"; `withBrowser` ignores that for documents and the check asserts the page.

## The Compose HTML EAP (0.0.2+dev8)

- It is binary-only: `tack dep find` and `tack dep src` find nothing in it. Read a signature with
  `tack dep javap` on `html-core-eap-jvm` (the DOM builders are in `org.jetbrains.compose.web.dom`).
- Some names differ from the HTML tag: a description list is `DList`, `DTerm`, `DDescription`.
  `Input` takes `attr("name", …)`, `attr("value", …)`.
- The renderer writes `class` after every other attribute, whatever the order in code: a test that
  asserts exact markup writes `… aria-describedby="x" class="input">`.
- `border(width, style, color)` takes a `StylePropertyString`; `property("border", "1px solid #888")`
  is simpler.
