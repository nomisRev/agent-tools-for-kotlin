# Joins and optional filters

Applies when joining tables or building an optional filter condition. The snippets are not run in
this harness; the two-reference join is Gavel's (`ListingTable.kt`).

## Joins

```kotlin
(ArticleTable innerJoin UserTable).selectAll().where { UserTable.username eq author }
```

- `innerJoin` and `leftJoin` find the condition from the `reference` between the tables. When a table
  references the same table twice (seller and highest bidder), that fails: write
  `join(UserTable, JoinType.INNER, seller, UserTable.id)` and
  `join(UserTable.alias("highest_bidder"), JoinType.LEFT, ...)`, reading `alias[UserTable.username]`.
- A row of a join is read with either table's columns: `row[ArticleTable.title]`,
  `row[UserTable.username]`.
- Join to read a parent (the author of an article). Do not join to read a collection (its tags):
  it multiplies the rows and breaks `limit`.

## Optional filters

```kotlin
val conditions = listOfNotNull(
  filter.author?.let { UserTable.username eq it },
  filter.tag?.let { tag ->
    exists(ArticleTagTable.select(ArticleTagTable.article).where {
      (ArticleTagTable.article eq ArticleTable.id) and (ArticleTagTable.tag eq tag)
    })
  },
)
val where: Op<Boolean> = conditions.reduceOrNull { a, b -> a and b } ?: Op.TRUE
```

- "Has a child matching" is `exists(subquery)`, correlated by comparing the child's foreign key
  with the outer table's key. It does not change the number of rows.
- Columns are transformed, so `UserTable.username eq it` takes a `Username` and
  `ArticleTagTable.tag eq tag` a `Tag`. A filter value has already been validated.


