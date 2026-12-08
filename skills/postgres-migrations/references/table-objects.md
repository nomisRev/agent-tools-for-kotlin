# Table objects

Applies when declaring or changing an Exposed table object, its keys, indexes or timestamp columns. Flyway 13.12.2, Exposed 1.6.0, PostgreSQL 17; migrations own the schema, and a schema change is the table object plus the next migration file.

## Table objects

```kotlin
object ArticleTable : Table("articles") {
  val id = long("id").autoIncrement()
  val slug = varchar("slug", 200).uniqueIndex("articles_slug_key").transform(::Slug, Slug::value)
  val title = varchar("title", 150).transform({ stored { Title(it) } }, { it.value })
  val body = text("body")
  val author = reference("author_id", UserTable.id, onDelete = ReferenceOption.CASCADE, fkName = "articles_author_id_fkey")
  val createdAt = instant("created_at")
  override val primaryKey = PrimaryKey(id)
}

object ArticleTagTable : Table("article_tags") {
  val article = reference("article_id", ArticleTable.id, onDelete = ReferenceOption.CASCADE, fkName = "article_tags_article_id_fkey")
  val tag = varchar("tag", 30).transform({ stored { Tag(it) } }, { it.value })
  override val primaryKey = PrimaryKey(article, tag)
}

object FavoriteTable : Table("favorites") {
  val article = reference("article_id", ArticleTable.id, onDelete = ReferenceOption.CASCADE, fkName = "favorites_article_id_fkey")
  val user = reference("user_id", UserTable.id, onDelete = ReferenceOption.CASCADE, fkName = "favorites_user_id_fkey")
  override val primaryKey = PrimaryKey(article, user)
}
```

- Table names are plural snake case, objects are `<Entity>Table`, column properties are named for
  what they hold (`author`, not `authorId`); the SQL name carries the `_id`.
- `reference(name, OtherTable.id, onDelete = ..., fkName = ...)` declares the foreign key and
  enables `innerJoin`. Always state `onDelete` and `fkName`.
- A many-to-many or a set of values is a table with a composite primary key and no surrogate id.
- Not Exposed's `timestamp()`: it converts through the JVM's default zone into a `TIMESTAMP` (9 hours
  off with the JVM zone set to Asia/Tokyo). Use `timestampWithTimeZone` (`exposed-kotlin-datetime`)
  transformed to `kotlin.time.Instant`: `Table.instant(name)` in Gavel's
  `server/src/gavel/persistence/Database.kt`. Converting existing columns needs an explicit zone:
  `USING col AT TIME ZONE '...'` (Gavel's V5 passes it as a Flyway placeholder).
- A table of one feature may reference a table of another (`articles` references `UserTable`).


