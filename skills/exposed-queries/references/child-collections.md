# Child collections and counts

Applies when loading rows with their child collections, counts or flags without N+1 queries.
Not run in this harness.

One statement per collection: load the page of rows, then each collection for all of them at once with `inList`. The number of
statements is fixed, whatever the page size.

```kotlin
context(_: Transaction)
private fun articles(viewer: UserId?, limit: Int? = null, offset: Long = 0, where: () -> Op<Boolean>): List<Article> {
  val rows = (ArticleTable innerJoin UserTable)
    .selectAll()
    .where { where() }
    .orderBy(ArticleTable.createdAt to SortOrder.DESC, ArticleTable.id to SortOrder.DESC)
    .let { if (limit != null) it.limit(limit).offset(offset) else it }
    .toList()
  val ids = rows.map { it[ArticleTable.id] }

  val tags: Map<Long, List<Tag>> = ArticleTagTable.selectAll()
    .where { ArticleTagTable.article inList ids }
    .orderBy(ArticleTagTable.tag)
    .groupBy({ it[ArticleTagTable.article] }, { it[ArticleTagTable.tag] })

  val favoriteCount = FavoriteTable.user.count()
  val favorites: Map<Long, Long> = FavoriteTable.select(FavoriteTable.article, favoriteCount)
    .where { FavoriteTable.article inList ids }
    .groupBy(FavoriteTable.article)
    .associate { it[FavoriteTable.article] to it[favoriteCount] }

  val favorited: Set<Long> = if (viewer == null) [] else
    FavoriteTable.select(FavoriteTable.article)
      .where { (FavoriteTable.article inList ids) and (FavoriteTable.user eq viewer.value) }
      .mapTo(mutableSetOf()) { it[FavoriteTable.article] }

  return rows.map { row ->
    val id = row[ArticleTable.id]
    row.toArticle(tags[id].orEmpty(), favorites[id] ?: 0, id in favorited)
  }
}
```

- Never run a query inside `rows.map { }`.
- Write this once per entity, private to the table file, and build the public operations on it:
  `findBySlug(slug, viewer) = articles(viewer) { ArticleTable.slug eq slug }.singleOrNull()` and
  `list` above. One place then decides how an `Article` is assembled.
- An aggregate is a value: keep `FavoriteTable.user.count()` in a `val`, select it, and read it
  from the row with the same `val`. `groupBy(column)` on a query is SQL `GROUP BY`; `groupBy { }`
  on the result is Kotlin's.
- `select(columns)` instead of `selectAll()` when only a key or an aggregate is needed.
- `toList()` (or any terminal operation) runs the statement. A query that leaves the `transact`
  block unexecuted fails when it is iterated.


