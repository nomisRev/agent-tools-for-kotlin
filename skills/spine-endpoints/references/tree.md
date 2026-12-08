# The endpoint tree

Read when declaring or changing resources and endpoints in the shared Spine tree in `api`.

```kotlin
// api/src/conduit/api/Api.kt
object Api : RootResource("api") {                                     // /api
  object Users : StaticResource<Api>("users", Api) {                   // /api/users
    val register by post()                                             // POST /api/users
      .request<RegisterUserRequest>()
      .response<SessionResponse>()
      .failure<InvalidRequest>(HttpStatusCode.UnprocessableEntity)
      .failure<UserConflict>(HttpStatusCode.Conflict)

    val login by post("login")                                         // POST /api/users/login
      .request<LoginRequest>()
      .response<SessionResponse>()
      .failure<InvalidRequest>(HttpStatusCode.UnprocessableEntity)
      .failure<InvalidCredentials>(HttpStatusCode.Unauthorized)

    val current by get("current")                                      // GET /api/users/current
      .response<UserResponse>()
      .failure<Unauthenticated>(HttpStatusCode.Unauthorized)
  }

  object Articles : StaticResource<Api>("articles", Api) {
    val list by get()
      .parameters(::ListArticles)
      .response<ArticlesPage>()
      .failure<InvalidRequest>(HttpStatusCode.UnprocessableEntity)

    object Article : DynamicResource<Articles>("slug", Articles) {     // /api/articles/{slug}
      val get by get()
        .response<ArticleResponse>()
        .failure<ArticleMissing>(HttpStatusCode.NotFound)

      val update by put()
        .request<UpdateArticleRequest>()
        .response<ArticleResponse>()
        .failure<InvalidRequest>(HttpStatusCode.UnprocessableEntity)
        .failure<ArticleMissing>(HttpStatusCode.NotFound)
        .failure<NotTheAuthor>(HttpStatusCode.Forbidden)
        .failure<Unauthenticated>(HttpStatusCode.Unauthorized)

      val delete by delete()                                           // no body: the response is Unit
        .failure<ArticleMissing>(HttpStatusCode.NotFound)
        .failure<NotTheAuthor>(HttpStatusCode.Forbidden)
        .failure<Unauthenticated>(HttpStatusCode.Unauthorized)

      object Favorite : StaticResource<Article>("favorite", Article) { // /api/articles/{slug}/favorite
        val add by post()
          .response<ArticleResponse>()
          .failure<ArticleMissing>(HttpStatusCode.NotFound)
          .failure<Unauthenticated>(HttpStatusCode.Unauthorized)
      }
    }
  }
}
```

- `StaticResource` is a fixed path segment, `DynamicResource` a path parameter. The parent is
  given twice: as type argument and as constructor argument.
- `get()`, `post()`, `put()`, `patch()`, `delete()` start an endpoint. `post("login")` adds a
  trailing segment without a nested resource.
- `HttpStatusCode` comes from `io.ktor.http`, which Spine's `api` brings along.
- Imports: `opensavvy.spine.api.{RootResource, StaticResource, DynamicResource}`.
