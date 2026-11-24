# Protecting routes

Applies when putting routes behind `authenticateWith` or `authenticateWithOptional`, or deciding who may do what.

```kotlin
context(persistence: Persistence, tokens: Tokens, clock: Clock)
fun Route.articleRoutes() {
  authenticateWithOptional(tokens.scheme) {
    routeWithRaise(Api.Articles.list) {
      val filter = ArticleFilter(parameters)
      val page = persistence.transact { ArticleTable.list(filter, viewer = call.principalOrNull?.user) }
      respond(ArticlesPage(page.items.map { it.toResponse() }, page.total))
    }
  }

  authenticateWith(tokens.scheme) {
    routeWithRaise(Api.Articles.create) {
      val new = NewArticle(body)
      val article = persistence.transact { publish(call.principal.user, new, clock.now()) }
      respond(article.toResponse(), HttpStatusCode.Created)
    }
  }
}
```

- Inside `authenticateWith`, `call.principal` (`io.ktor.server.auth.principal`) is the non-null
  `Caller`: `.user` is the `UserId`, `.session` the sign-in. It does not compile outside the block.
- Inside `authenticateWithOptional`, `call.principalOrNull` is `Caller?`: a valid token is used,
  a call without one proceeds. An *invalid* token is still a 401, so those endpoints declare
  `Unauthenticated` too.
- Spine routes nest inside both unchanged.
- Every endpoint inside `authenticateWith` declares
  `.failure<Unauthenticated>(HttpStatusCode.Unauthorized)`, last (`spine-endpoints`).
- Pass the principal's user to the use case as a parameter. Use cases never read the call.

## Who is calling is not what they may do

- The principal proves the token is valid, not that the user still exists. A lookup answers null
  and the route raises the declared failure:

  ```kotlin
  routeWithRaise(Api.Users.current) {
    val user = persistence.transact { currentUser(call.principal.user) } ?: raise(Unauthenticated)
    respond(user.toResponse())
  }
  ```

  A use case that finds the user gone in the middle of its work raises its own `UserNotFound`,
  which the server keeps (it answers 401 here and could answer otherwise elsewhere). The route
  maps it inline: `withError({ _: UserNotFound -> Unauthenticated }) { persistence.transact { … } }`
  (`arrow.core.raise.context.withError`), not a named wrapper.
- Permission ("is this the author?") is a use case's rule, raised as the declared 403 failure; see
  `domain-use-cases`.

## A principal that may be nobody

When most pages serve both visitors and users, the principal is a sealed type and "nobody" is a
value, not null. Tally's cookie sessions do this (`server/src/tally/sessions/UserSession.kt`;
the scheme and its storage are in `compose-html-ssr`, forms-and-sessions):

```kotlin
sealed interface Visitor
data class SignedIn(val user: User) : Visitor
data object Anonymous : Visitor

typealias VisitorContext = OptionalPrincipalContext<Visitor>

context(_: VisitorContext)
val ApplicationCall.visitor: Visitor
  get() = principalOrNull ?: Anonymous

authenticateWithOptional(visitors) { home() }          // context(_: VisitorContext) fun Route.home()

val users = visitors.mapPrincipal { visitor ->
  when (visitor) {
    is SignedIn -> visitor.user
    Anonymous -> null
  }
}
authenticateWith(users, onUnauthorized = signInFirst) { get("/account") { val user = call.principal … } }
```

- Trap, Ktor 3.6.0: a `validate` that answers null is unauthorized even under
  `authenticateWithOptional`. A credential whose account is gone therefore validates as
  `Anonymous`; null is only for a credential that must be refused.
- `mapPrincipal` narrows the scheme for the routes that need a user: null there is unauthorized.
- Run only with Tally's session scheme, not with `jwt`.

## Roles

Not run in this harness; the API is Ktor 3.6.0's (`AuthenticationSchemeWithRoles.kt`, experimental).

```kotlin
enum class Role : AuthenticationRole { Admin }

val admins = tokens.scheme.withRoles { caller -> persistence.transact { rolesOf(caller.user) } }

authenticateWith(admins, roles = setOf(Role.Admin)) {
  routeWithRaise(Api.Users.list) { … }     // call.principal is the Caller
}
```

- `withRoles` resolves the roles after authentication, per request, with the routing context as
  receiver. A principal that lacks a required role is answered 403 by default; pass
  `onForbidden = ForbiddenHandler { call.respond(HttpStatusCode.Forbidden, NotAllowed) }` to
  `withRoles` to answer the failure the endpoints declare. In a Ktor handler `principal.roles` is
  the resolved `Set<Role>`.
- A role is who the caller is. A rule about one row ("is this the author?") stays in the use case.
