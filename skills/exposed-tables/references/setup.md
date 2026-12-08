# Setup, once per service

Applies when adding the Exposed persistence layer to a service.

Copy [assets/Persistence.kt](../assets/Persistence.kt) and [assets/Database.kt](../assets/Database.kt)
into `server/src/<root>/persistence/` and change the package:

```kotlin
class Persistence(database: Database) {                                 // Persistence.kt
  suspend fun <A> transact(block: Transaction.() -> A): A
}

typealias Transaction = JdbcTransaction                                 // Database.kt
context(_: Table)
inline fun <A> stored(block: context(Raise<InvalidField>) () -> A): A   // a stored value that fails its rule is a bug
class SqlCondition(sql: String) : Op<Boolean>                           // a CHECK the typed columns cannot express
fun SQLException.violatesUnique(name: String): Boolean                  // SQL state 23505 on the constraint called name
fun Table.instant(name: String): Column<Instant>                        // timestamptz as kotlin.time.Instant
```

- `Transaction` in a signature makes the compiler reject a call outside a transaction; Exposed
  alone finds that out at run time. The alias pins it to JDBC.
- `Persistence` is a collaborator with its own type, so a use case or route receives it as
  `context(persistence: Persistence)`; the edge passes it by name (`persistence = persistence`),
  as do tests, which use the real one over the test database. It is the only place that opens a
  transaction and the only place that moves to `Dispatchers.IO`. The block is not `suspend`, so
  nothing can suspend while a connection is held.
- Connect with Exposed's own retry off:
  `Database.connect(dataSource, databaseConfig = DatabaseConfig { defaultMaxAttempts = 1 })`
  (`ktor-service-lifecycle`). By default Exposed re-runs a block on any `SQLException`, three
  attempts, with `Thread.sleep` on the calling thread.
- An isolation level or a retry is added by the first use case that takes a lock or runs
  serializable: `exposed-queries`, [concurrent-changes](../../exposed-queries/references/concurrent-changes.md).
- `stored` is `context(_: Table)`: it can be called only in a table object, where a failure means
  a bad row.
- `violatesUnique` reads the constraint name from the PostgreSQL driver's error
  (`PSQLException.serverErrorMessage.constraint`), not from the message text.
- Dependencies: `exposed-jdbc`, `exposed-kotlin-datetime`, `postgresql`.
