# Paging

Applies when paging a list endpoint or counting a filtered list. The offset page below is not run
in this harness; keyset paging is Gavel's, run by `BrowseTest`.

```kotlin
value class Page<A>(val items: List<A>, val total: Long)

context(_: Transaction)
fun ArticleTable.list(filter: ArticleFilter, viewer: UserId?): Page<Article> {
  val where: Op<Boolean> = ...
  val total = (ArticleTable innerJoin UserTable).selectAll().where { where }.count()
  return Page(articles(viewer, filter.limit, filter.offset) { where }, total)
}
```

- A page is two results, so it is a small class with named properties, not a `Pair`. It has
  several fields, so it is a `value class` without `@JvmInline` (`-Xfull-value-classes`); read it by
  name (`val (items, total) = page`). Use a `data class` only where `copy` is needed.
- The total uses the same condition and the same joins as the page.
- Always order a paged query and end the order with a unique column, or rows move between pages:
  `.orderBy(ArticleTable.createdAt to SortOrder.DESC, ArticleTable.id to SortOrder.DESC)`.
- `limit` and `offset` arrive validated and bounded (`ArticleFilter` from the `api` module). An
  operation never accepts an unbounded limit from a request.
- Keyset (cursor) paging with a stable order is in Gavel's `server/src/gavel/` listings queries and
  `FeedCursor` and `HistoryCursor` in `api/src/gavel/api/listings/Listings.kt`. A keyset key must be
  a value that never changes, or a row whose key moves between two pages is lost or repeated: the
  feed pages by id (`openPage`). When the wanted order uses a column that moves for some rows (a
  closing time, while the listing is open), split the list where it stops moving and let the cursor
  carry the instant of the first page: `historyPage` reads the listings not settled at that instant
  by id, then those settled by then by (closing time, id), which is fixed once settled. The split
  holds only while no row can be stamped at or before that instant after the first page was read,
  so the read first settles every due row of the list (`browseSettled`). The regression
  tests pick their row from what the first page showed, so they hold for any order (`BrowseTest`).


