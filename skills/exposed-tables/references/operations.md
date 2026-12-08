# Operations

Applies when writing an insert, find, update or delete extension on a table. `insert` and
`findById` are Tally's (`server/src/tally/users/UserTable.kt`, run by `UserTableTest`); the
`ArticleTable` operations are not run in this harness.

```kotlin
context(_: Transaction, _: Raise<RegistrationConflict>)
fun UserTable.insert(registration: Registration, password: PasswordHash, now: Instant): User =
  catch({
    val row = insert {
      it[username] = registration.username
      it[email] = registration.email
      it[passwordHash] = password.hash
      it[salt] = password.salt
      it[createdAt] = now
    }
    User(UserId(row[id]), registration.username, registration.email)
  }) { e: SQLException ->
    when {
      e.violatesUnique("users_username_key") -> raise(UsernameTaken(registration.username))
      e.violatesUnique("users_email_key") -> raise(EmailTaken(registration.email))
      else -> throw e
    }
  }

context(_: Transaction)
fun UserTable.findById(id: UserId): User? =
  selectAll().where { UserTable.id eq id.value }.singleOrNull()?.toUser()

context(_: Transaction)
fun ArticleTable.update(id: ArticleId, changes: ArticleChanges): Boolean =
  update({ ArticleTable.id eq id.value }) {
    changes.title?.let { title -> it[ArticleTable.title] = title }
    changes.body?.let { body -> it[ArticleTable.body] = body }
  } > 0

context(_: Transaction)
fun ArticleTable.delete(id: ArticleId): Boolean =
  deleteWhere { ArticleTable.id eq id.value } > 0
```

Imports that are easy to get wrong in 1.x: statements come from `org.jetbrains.exposed.v1.jdbc`
(`insert`, `insertIgnore`, `batchInsert`, `select`, `selectAll`, `update`, `deleteWhere`),
operators and types from `org.jetbrains.exposed.v1.core` (`eq`, `and`, `inList`, `exists`, `count`,
`Op`, `SortOrder`, `Table`, `ResultRow`); `catch` is `arrow.core.raise.catch`.

- Name operations after what they do to the table: `insert`, `findById`, `findBySlug`, `list`,
  `update`, `delete`. Your `UserTable.insert(registration, ...)` and Exposed's `insert { }` are
  different overloads and do not clash.
- Inside the extension the table is `this`, so columns are unqualified in `insert`/`update`
  bodies. Qualify (`UserTable.id`) where a parameter has the same name as a column.
- `findX` returns `T?`. Raising for absence is the use case's decision.
- `update` and `deleteWhere` return the number of rows; return `Boolean` (`> 0`) and let the use
  case decide whether "nothing changed" is an error.
- A partial update sets only present changes. `Update<T>?` distinguishes keep from clear for
  nullable columns (`api-requests-responses`). Skip an update with no assignments.
- Build the result from the input plus generated values instead of selecting the row again,
  when the input holds everything. An entity with joined data or counts is read back through its
  loading function by the use case (`domain-use-cases`).
- Catch `SQLException` only to translate a named constraint, and rethrow the rest.
- An operation that spans tables is an extension on the table it is mainly about and calls the
  other tables' operations; the same `Transaction` context flows through.
- Children declared with `onDelete = ReferenceOption.CASCADE` go with their parent; do not delete
  them by hand.


