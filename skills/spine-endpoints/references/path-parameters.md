# Path parameters

Read when adding a dynamic resource, a typed path helper, or nesting resources under one another.

A path parameter is a `String` in Spine. Give every dynamic resource a typed helper next to the
tree and build paths only with it:

```kotlin
fun article(slug: Slug) = Api.Articles.Article(slug.value)   // import opensavvy.spine.api.invoke
fun comment(id: CommentId) = Api.Articles.Article.Comments.Comment(id.value.toString())
```

A numeric id is written with `toString()` here and parsed in the route (`spine-routes`).

Resources nest to any depth, dynamic under static under dynamic:

```kotlin
object Article : DynamicResource<Articles>("slug", Articles) {
  object Comments : StaticResource<Article>("comments", Article) {       // /api/articles/{slug}/comments
    val list by get()
      .response<CommentsResponse>()
      .failure<ArticleMissing>(HttpStatusCode.NotFound)

    object Comment : DynamicResource<Comments>("id", Comments) {         // /api/articles/{slug}/comments/{id}
      val delete by delete()
        .failure<CommentOrArticleMissing>(HttpStatusCode.NotFound)
        .failure<NotTheAuthor>(HttpStatusCode.Forbidden)
        .failure<Unauthenticated>(HttpStatusCode.Unauthorized)
    }
  }
}
```

The path is `Api / Api.Articles / article(slug) / Comments / comment(id) / Comments.Comment.delete`,
with `import ...Api.Articles.Article.Comments` to keep it short. Under two dynamic resources two
things can be missing with one status, so the 404 failure is one sealed type with a case for each
(`CommentOrArticleMissing.Article(slug)`, `.Comment(id)`), and the use case raises whichever applies.
