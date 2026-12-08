# Where things go

Applies when deciding which module, file or package a piece of code belongs in.

## Where things go

| It is | Module | File |
|---|---|---|
| A rule about one input value (length, format) | `api` | the value's constructor, `<feature>/<Feature>s.kt` |
| A request, a response, a failure | `api` | `<feature>/<Feature>s.kt` |
| A path, a status code | `api` | `Api.kt` |
| HttpClient configuration | `app/shared` | `ApiClient.kt` |
| A screen: events, model, presenter, composable | `app/shared` | `<feature>/<Screen>.kt` |
| A route, the back stack, a shared dependency | `app/shared` | `App.kt`, `Graph.kt` |
| An entity | `server` | `<feature>/<Entity>.kt` |
| A rule that needs stored data or the caller's identity | `server` | a use case, `<feature>/<Feature>s.kt` |
| A query or a write | `server` | an extension on the table, `<feature>/<Entity>Table.kt` |
| Turning an entity into a response | `server` | `<feature>/<Entity>Routes.kt` |
| A schema change | `server` | the next `resources/db/migration/V<n>__*.sql` |
| Something two features need (a table, a use case, a wire failure) | the feature that owns it; the other imports it |

```
api/src/conduit/api/
  Api.kt  Validation.kt
  users/Users.kt  articles/Articles.kt
server/src/conduit/
  Main.kt
  env/Env.kt  env/Dependencies.kt
  persistence/Database.kt  persistence/Persistence.kt
  auth/Tokens.kt
  users/     User.kt  UserTable.kt  Users.kt  UserRoutes.kt
  articles/  Article.kt  ArticleTable.kt  Articles.kt  ArticleRoutes.kt
server/resources/
  application.yaml  logback.xml  db/migration/V1__users_and_articles.sql
server/test/
  Harness.kt  UsersTest.kt  ArticlesTest.kt  PersistenceTest.kt
app/shared/src/conduit/app/
  App.kt  Graph.kt  Session.kt  SessionStore.kt  ApiClient.kt  ApiHeaders.kt
  mvi/Presenter.kt  mvi/Calls.kt
  users/SignUp.kt  articles/Feed.kt
app/shared/test/  app/shared/test@jvm/
```
