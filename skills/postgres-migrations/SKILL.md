---
name: postgres-migrations
description: Evolve PostgreSQL with Flyway and verify schema agreement with Exposed tables, keys, indexes and CHECK constraints.
---

# PostgreSQL migrations

Verification scope: [evidence matrix](../../verification/EVIDENCE.md).

Written against: flyway 13.12.2, exposed 1.6.0.

Flyway 13.12.2 (`flyway-core` and `flyway-database-postgresql`, both required), Exposed 1.6.0,
PostgreSQL 17. Migrations own the schema: in production, in local runs and in every test.

A schema change is always two edits made together: the table object and the next migration file.

## Rules

- Change the table object and add the next `V<n>__<what>.sql` together; an applied file is never edited.
- Name every constraint the same in SQL and Kotlin: `<table>_<column>_key`, `<table>_<column>_fkey`,
  `<table>_<column>_check`. A CHECK is declared in both.
- State `onDelete` and `fkName` on every `reference`; use `timestampWithTimeZone`, never `timestamp()`.
- Add every new table object to the schema test; an empty list of statements is the only pass.

## Workflow

1. Change the table object.
2. Run `tack test server`; read the statements the schema test prints.
3. Write them, tidied, as the next `V<n>__*.sql`.
4. Run the test again, then the feature's tests.

## Read when

| When you are … | Read |
|---|---|
| declaring a table, a reference, an index or a timestamp column | [table-objects](references/table-objects.md) |
| writing the SQL file, mapping an Exposed column or check to SQL, altering a table with rows, or tightening a value's rule | [migration-sql](references/migration-sql.md) |
| running Flyway at service start-up | [startup](references/startup.md) |
| adding a table to the schema test, or reading its failure | [schema-test](references/schema-test.md) |
