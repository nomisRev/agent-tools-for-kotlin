# A route

Applies when writing or changing a route that implements a Spine endpoint.

```kotlin
// users/UserRoutes.kt
context(persistence: Persistence, hasher: PasswordHasher, clock: Clock)
fun Route.userRoutes() {
  routeWithRaise(Api.Users.register) {
    val registration = Registration(body)
    val password = hasher.hash(registration.password)
    val now = clock.now()
    val user = persistence.transact { register(registration, password, now) }
    respond(user.session(…), HttpStatusCode.Created)   // the session and its tokens: ktor-jwt-auth
  }
}

// articles/ArticleRoutes.kt
context(persistence: Persistence, tokens: Tokens)
fun Route.articleRoutes() {
  authenticateWith(tokens.scheme) {
    routeWithRaise(Api.Articles.Article.update) {
      val slug = Slug(idOf(Api.Articles.Article))
      val changes = ArticleChanges(body)
      val article = persistence.transact { edit(slug, call.principal.user, changes) }
      respond(article.toResponse())
    }

    routeWithRaise(Api.Articles.Article.delete) {
      val slug = Slug(idOf(Api.Articles.Article))
      persistence.transact { delete(slug, call.principal.user) }
      respond(Unit)
    }
  }
}

fun Article.toResponse(): ArticleResponse =
  ArticleResponse(id, slug, title, body, author, tags, favorites, favorited, createdAt)
```

A route:

- validates the input at the boundary: `Registration(body)`, `ArticleFilter(parameters)`,
  `Slug(idOf(...))`. These raise `InvalidRequest`, which the endpoint declares;
- calls use cases inside `persistence.transact { }`. They raise the endpoint's declared failures
  ([error-mapping](error-mapping.md)). Usually one transaction around one use case; a route that
  must work between two (compare a password hash, then write) opens two, and the second checks
  that what the first read still holds (`Api.Me.Password.change` in
  `server/src/gavel/users/UserRoutes.kt`);
- does outside `transact` what must not hold a connection (`hasher.hash`, a remote call) and what
  must follow the commit (issuing a token, a callback such as `onBid`);
- converts the result: `respond(result.toResponse())`.

It holds no rule about stored data or the caller: that is the use case's (`domain-use-cases`).

Inside the block:

| Member | Is |
|---|---|
| `body` | the deserialized request, typed by `.request<T>()` |
| `parameters` | the query parameters class |
| `idOf(Api.Articles.Article)` | the raw `String` of a path parameter; wrap it at once |
| `call` | the Ktor call; `call.principal` inside `authenticateWith` (`ktor-jwt-auth`) |
| `respond(value)` | `opensavvy.spine.server.respond`; only accepts the declared response type; answers 200 |
| `respond(value, HttpStatusCode.Created)` | 201, for a `post()` that creates |
| `respond(Unit)` | 204, for an endpoint without a response type |
| one `Raise<F>` per declared failure | raising `F` answers with the status declared for `F` |

- In a nested resource every path parameter is read by its own resource:
  `idOf(Api.Articles.Article)` and `idOf(Api.Articles.Article.Comments.Comment)` in one route.
- A numeric path parameter is parsed in the route. A segment that is not a number names nothing
  and cannot come from the typed client; answer a bare 404 with Ktor's own `respond`, imported
  under another name because the file already imports Spine's:

  ```kotlin
  import io.ktor.server.response.respond as respondRaw

  val id = idOf(Api.Articles.Article.Comments.Comment).toLongOrNull()?.let(::CommentId)
    ?: return@routeWithRaise call.respondRaw(HttpStatusCode.NotFound)
  ```

- A route function declares the collaborators it uses as named context parameters, not
  `Dependencies`; a value it needs (a callback such as `onBid`, a `CancellationPolicy`) is a plain
  parameter. `Application.app` passes the collaborators by name, which
  `-Xexplicit-context-arguments` allows, with no `with(...)` or `context(...) { }` wrapper:

  ```kotlin
  bidRoutes(onBid = { placed -> live.publish(placed.bid.listing, placed.bid.toLiveEvent()) },
    persistence = persistence, tokens = tokens, clock = clock)
  ```

  Register it in `Application.app` (`ktor-service-lifecycle`).
- An endpoint that declares no failure uses Spine's own `route(endpoint) { }`.
- A request body that is not valid JSON for the request type never reaches the route: a missing
  field and a wrongly typed one answer `400 Bad Request` (`server/test/ListingsTest.kt`,
  `server/test/UsersTest.kt`).
