# The schema test

Applies when adding the schema test or reading its failure. Flyway 13.12.2, Exposed 1.6.0, PostgreSQL 17; migrations own the schema, and a schema change is the table object plus the next migration file.

## The schema test

```kotlin
val PersistenceTest by testSuite {
  database("the migrations produce the schema the tables describe") { persistence ->
    val missing = persistence.transact {
      MigrationUtils.statementsRequiredForDatabaseMigration(UserTable, ArticleTable, ArticleTagTable, FavoriteTable, withLogs = false)
    }
    assertEquals([], missing)
  }
}
```

- `database("...") { }` hands the test the run's `Persistence`; the database under it was migrated by the service's
  own start-up code (`postgres-testcontainers`).
- `MigrationUtils` is `org.jetbrains.exposed.v1.migration.jdbc.MigrationUtils` from
  `exposed-migration-jdbc`, a test dependency.
- Add every new table object to the list.
- When it fails, the message is the SQL that would make the database match the tables. A missing
  column or table is the body of your next migration. A `DROP CONSTRAINT`/`ADD CONSTRAINT` pair
  means a name or rule differs between the SQL and the table object; make them equal.
- No statement is filtered out. An empty list is the only passing result.
- It compares CHECK constraints by name: a check that exists only in SQL is reported as a `DROP`, so
  declare it on the table object too (`SqlCondition` when typed columns cannot express it;
  `exposed-tables`).
- A transformed `varchar` with `.default()` yields a spurious `SET DEFAULT`; drop the SQL default and
  set the value on insert. The test also matches composite `uniqueIndex(name, a, b)`,
  `optReference(..., RESTRICT)` and `integer(...).default(0)`; name RESTRICT explicitly on both sides.


