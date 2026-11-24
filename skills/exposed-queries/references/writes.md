# Existence, writes and timestamps

Applies when inserting, upserting or deleting rows, checking existence, or storing timestamps.
`select(id)…limit(1).any()` and `insertIgnore` are used in Gavel (`BidTable.kt`,
`ListingTable.kt`); `batchInsert`, `upsert` and `insertReturning` are from Exposed's documentation
and not run in this harness.

## Existence

```kotlin
context(_: Transaction)
fun ArticleTable.existsBySlug(slug: Slug): Boolean =
  select(id).where { ArticleTable.slug eq slug }.limit(1).any()
```

## Writes

A row and its children:

```kotlin
context(_: Transaction)
fun ArticleTable.insert(author: UserId, slug: Slug, new: NewArticle, now: Instant): ArticleId {
  val row = insert {
    it[ArticleTable.slug] = slug
    it[title] = new.title
    it[body] = new.body
    it[ArticleTable.author] = author.value
    it[createdAt] = now
  }
  val article = row[id]
  val _ = ArticleTagTable.batchInsert(new.tags) { tag ->
    this[ArticleTagTable.article] = article
    this[ArticleTagTable.tag] = tag
  }
  return ArticleId(article)
}
```

- `batchInsert(collection) { element -> this[column] = ... }`: note `this[...]`, not `it[...]`.
- An unused result is a compile error (`-Xreturn-value-checker=full`): `batchInsert` returns the
  inserted rows, and `val _ = ` says the caller does not want them.
- The time is a parameter (`now`), never read inside the operation.
- A reference column holds the key's primitive: `it[author] = author.value`.

Insert unless present, for a link table (`ON CONFLICT DO NOTHING`):

```kotlin
context(_: Transaction)
fun FavoriteTable.add(article: ArticleId, user: UserId): Boolean =
  insertIgnore {
    it[FavoriteTable.article] = article.value
    it[FavoriteTable.user] = user.value
  }.insertedCount > 0

context(_: Transaction)
fun FavoriteTable.remove(article: ArticleId, user: UserId): Boolean =
  deleteWhere { (FavoriteTable.article eq article.value) and (FavoriteTable.user eq user.value) } > 0
```

Both are idempotent: adding twice or removing twice is not an error, and no failed statement
aborts the transaction.

| Want | Write |
|---|---|
| Insert or update on a unique column | `Table.upsert(Table.uniqueColumn) { it[...] = ... }` (`org.jetbrains.exposed.v1.jdbc.upsert`) |
| Database-generated columns back in one statement | `Table.insertReturning { it[...] = ... }.single()` (`org.jetbrains.exposed.v1.jdbc.insertReturning`) |


## Timestamps

`instant("created_at")` (`timestampWithTimeZone`, see `postgres-migrations`) holds a `kotlin.time.Instant`; never `timestamp()`, which depends on the JVM zone. PostgreSQL stores microseconds and rounds: an
`Instant` with nanoseconds does not compare equal after a round trip. Return what was read back,
and in tests compare against the response, not against the value passed in.

