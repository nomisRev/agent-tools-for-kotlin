# Query parameters

Read when adding or changing a query parameter or a `Parameters` class (filters, paging, `limit`).

```kotlin
class ListArticles(data: ParameterStorage) : Parameters(data) {
  var author: String? by parameter()
  var tag: String? by parameter()
  var limit: Int? by parameter()      // typed for the client; the server reads the raw strings
  var offset: Long? by parameter()
}

value class ArticleFilter private constructor(val author: Username?, val tag: Tag?, val limit: Int, val offset: Long) {
  companion {
    context(_: Raise<InvalidRequest>)
    operator fun invoke(parameters: ListArticles): ArticleFilter = validateRequest {
      val author by accumulating { parameters.once("author")?.let { Username(it) } }
      val tag by accumulating { parameters.once("tag")?.let { Tag(it) } }
      val limit by accumulating { parameters.limit(default = 20, maximum = 100) }
      val offset by accumulating {
        val raw = parameters.once("offset")
        validate("offset") {
          val number = raw?.toLongOrNull()
          ensureOrAccumulate(raw == null || (number != null && number >= 0)) { "must be a non-negative whole number" }
          number ?: 0L
        }
      }
      ArticleFilter(author, tag, limit, offset)
    }
  }
}
```

- Do not read a typed parameter on the server (`var limit: Int by parameter(default = 20)`, then
  `parameters.limit`): Spine's typed read throws on `limit=abc` and on a repeated parameter (read in
  its source), which is a 500, not a 422. Declare the property nullable for the client and let
  the companion `invoke` read the raw strings in `data[name]`. Gavel's `ListingQuery` in
  `api/src/gavel/api/listings/Listings.kt` does; `server/test/BrowseTest.kt` receives 422 for
  `limit=abc`, `limit=` and repeated values.
- Spine writes parameters in hash order: sort them in request assertions.
- Spine reads and writes parameters of type `String`, `Boolean`, the integer and floating-point
  types and `Uuid`. Anything else throws `UnsupportedOperationException` when accessed, so a
  parameter cannot be a value class.
- Treat the parameter class like a request: raw fields, and a validated type whose companion
  `invoke` takes it, `ArticleFilter(parameters)` in the route (`api-requests-responses`). Always
  bound `limit`.
- Imports: `opensavvy.spine.api.{ParameterStorage, Parameters, getValue, setValue, provideDelegate}`.

## `once` and `limit`

Add these to `Validation.kt` when the first endpoint reads query parameters (imports:
`arrow.core.nonEmptyListOf`, `opensavvy.spine.api.Parameters`):

```kotlin
/** The single raw value of the parameter [name]; a repeated parameter is invalid. */
context(raise: Raise<InvalidField>)
internal fun Parameters.once(name: String): String? {
  val values = data[name] ?: return null
  return values.singleOrNull()
    ?: raise.raise(InvalidField(name, nonEmptyListOf("must be given once")))
}

/** [default] when absent, otherwise a whole number from 1 to [maximum], given once. */
context(_: Raise<InvalidField>)
internal fun Parameters.limit(default: Int, maximum: Int): Int =
  validate("limit") {
    val text = data["limit"]
    when {
      text == null -> default
      text.size != 1 -> {
        ensureOrAccumulate(false) { "must be given once" }
        0
      }
      else -> {
        val number = text.single().toIntOrNull()
        ensureOrAccumulate(number != null && number in 1..maximum) {
          "must be a whole number from 1 to $maximum"
        }
        number ?: 0
      }
    }
  }
```
