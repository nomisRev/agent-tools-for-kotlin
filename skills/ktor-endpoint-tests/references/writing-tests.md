# What to test where, and a test

Applies when writing an endpoint test or deciding which kind of test a subject needs.

## What to test where

| Subject | Test | Module |
|---|---|---|
| A value's rules, a validated type's `invoke` (`Registration(request)`), the JSON of a failure | plain test (`validated-values`, `api-requests-responses`) | `api` |
| An endpoint: statuses, failures, bodies, authentication | `conduit("...") { }` | `server` |
| A use case or table operation with behaviour worth isolating | `database("...") { persistence -> }` | `server` |
| The schema | the schema test (`postgres-migrations`) | `server` |
| A presenter, a screen | `compose-testing` | `app/shared` |

The endpoint test is the default. It runs the real route, validation, transaction, SQL, mapping
and serialization, and it stops compiling when the contract changes.

## A test

```kotlin
val ArticlesTest by testSuite {
  conduit("only the author edits and deletes an article") {
    val ada = signedIn()
    val grace = signedIn()
    val article = ada.publish("Typed errors")
    val path = Api / Api.Articles / article(article.slug)

    suspend fun HttpClient.edit(request: UpdateArticleRequest): Any =
      request(path / Article.update, request).handle({ it }, { it }, { it }, { it }, { it })
    suspend fun HttpClient.delete(): Any =
      request(path / Article.delete).handle({ it }, { it }, { it }, { it })

    assertEquals(NotTheAuthor, grace.edit(UpdateArticleRequest(body = "mine now")))
    assertEquals(Unauthenticated, anonymous.edit(UpdateArticleRequest(body = "mine now")))
    assertEquals(InvalidRequest(mapOf("title" to ["cannot be blank"])), ada.edit(UpdateArticleRequest(title = " ")))
    val edited = assertIs<ArticleResponse>(ada.edit(UpdateArticleRequest(body = "better")))
    assertEquals(["Typed errors", "better"], [edited.title.value, edited.body])

    assertEquals(NotTheAuthor, grace.delete())
    assertEquals(Unit, ada.delete())
    assertEquals(ArticleMissing(article.slug), ada.delete())
  }
}

private suspend fun HttpClient.publish(title: String, vararg tags: String): ArticleResponse =
  request(Api / Api.Articles / Api.Articles.create, CreateArticleRequest(title, "body", tags.toList())).bodyOrThrow()
```

Inside `conduit { }` the receiver is `Conduit`:

| Member | Is |
|---|---|
| `anonymous` | a client without a token |
| `signedIn()` | registers a new user and returns a client that sends its token |
| `session()` | registers a new user and returns the `SessionResponse`; `session().user` is who the test compares with |
| `persistence` | the application's database, for a row the API cannot show |
| `clock` | the test's own `TestClock`; `clock.advance(1.hours)` |
| `clientOf(session)` | a client for an existing session |
| `register(name, email, password)` | registers in a `Raise<Any>` context, raising `InvalidRequest` or `UserConflict`; `valid { register(name) }` or `raised { register(name) }` |

`unique("ada")`, top-level in `Harness.kt`, is a name no other test has, for a test whose subject
is the name itself.

- `conduit` starts the real `Application.app(dependencies)` in `runTestApplication`, with the
  shared database and the test's own clock, and runs the block beside every other test. A test
  never builds the application itself.
- Every user is new, with a generated name: no `signedIn("ada")`, no literal email or id. Compare
  with what the server answered: `UserConflict.UsernameTaken(ada.user.username)`,
  `"""{"id":${id.value},…}"""`.
- Assert only on what the test made: this author's articles, this article's comments. A list of
  everything (a global feed) is filtered to the test's own rows, or, when its exact content or end
  is the subject, tested with `conduit("...", ownDatabase = true)` (`postgres-testcontainers`).
- Requests go through the Spine client and the endpoint declarations, never through hand-written
  paths and JSON. Assertions compare typed values: the failure itself, not a status code and a
  body string.
- One client per actor (`ada`, `grace`, `anonymous`). Name the variable after the actor; the user's
  name in the database is generated.
- `handle({ it }, ..., { it })` returns whichever branch ran, typed `Any`; compare it with the
  expected failure or `assertIs` the response. `bodyOrThrow()` for calls that are only set-up.
- Set state up through the API (register, publish), not by inserting rows.
- Compare several values at once as bracket literals,
  `assertEquals([a, b], [actual.a, actual.b])`, not as `Pair`s. A map of failures stays
  `mapOf("title" to ["cannot be blank"])`: there is no map literal.
- Shorten a deep path with an import of the nested resource
  (`import conduit.api.Api.Articles.Article`), not by assigning the resource to a `val`.

Every endpoint gets at least: the success, each declared failure, and for a protected endpoint the
call without a token (`Unauthenticated`).
