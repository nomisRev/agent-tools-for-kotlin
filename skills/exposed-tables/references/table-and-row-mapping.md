# Table and row mapping

Applies when declaring a table object, column types, transforms, CHECK constraints or a row mapper.

```kotlin
object UserTable : Table("users") {
  val id = long("id").autoIncrement()
  val username = varchar("username", 25).uniqueIndex("users_username_key")
    .transform({ stored { Username(it) } }, { it.value })
  val email = varchar("email", 254).uniqueIndex("users_email_key")
    .transform({ stored { Email(it) } }, { it.value })
  val passwordHash = binary("password_hash", 64)
  val salt = binary("salt", 16)
  val createdAt = instant("created_at")
  override val primaryKey = PrimaryKey(id)

  // The cheap part of Username's and Email's rules: a row that breaks one cannot be read back.
  init {
    check("users_username_check") { SqlCondition("username ~ '^[a-z][a-z0-9_-]{2,24}$'") }
    check("users_email_check") { SqlCondition("email LIKE '%_@_%._%'") }
  }
}

fun ResultRow.toUser(): User =
  User(UserId(this[UserTable.id]), this[UserTable.username], this[UserTable.email])
```

Tally's `server/src/tally/users/UserTable.kt`, run by its `server/test/UserTableTest.kt`.

## A stored value keeps its type

- `transform(wrap, unwrap)` makes the column carry the typed value: `it[username] =
  registration.username` takes a `Username`, `row[username]` returns one, `UserTable.email eq email`
  compares with an `Email`.
- A value with a rule goes through `stored { }`; a value without one transforms with its
  constructor: `.transform(::Slug, Slug::value)`.
- A row that breaks the rule cannot be read: `stored` throws, and one such row fails every list
  that contains it. So the cheap part of the rule (pattern, length, range) is also a CHECK
  constraint, and the database refuses the row before it exists.
- Declare the check twice, under one name: in the migration (`CONSTRAINT users_username_check
  CHECK (…)`) and on the table object, or the schema test reports it (`postgres-migrations`).
  Write it typed where the columns can express it, as Gavel's `RefreshTokenTable` does:
  `check("refresh_tokens_successor_check") { successor.isNull() or replacedAt.isNotNull() }`.
  Otherwise `SqlCondition("…")` with the SQL of the migration.
- Tightening a rule ships with a migration that repairs or rejects the rows the new rule refuses
  and replaces the constraint (`DROP CONSTRAINT`, `ADD CONSTRAINT`). Loosening a rule replaces
  only the constraint.
- A value whose rule changes often or depends on context (a setting, another row, the time) stays
  raw in the column and is validated where it is used.

## Keys, names and lengths

- Do not `transform` an auto-increment key: the insert succeeds but reading the generated key
  fails with "is not in record set". Keep the column primitive and wrap in the mapper
  (`UserId(row[id])`).
- Name every unique index (`uniqueIndex("users_email_key")`), every foreign key (`fkName`) and
  every check. The names are how a violation is told apart, and what the migration must match
  (`postgres-migrations`).
- A `varchar` length is the maximum the value's rule allows; change them together.
- One `ResultRow.toX()` per entity, next to the table.
- Every table object has a migration; see `postgres-migrations` for column types, foreign keys
  and composite keys.
