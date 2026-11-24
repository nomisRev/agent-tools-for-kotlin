---
name: exposed-tables
description: Define Exposed JDBC tables with typed columns and CHECK constraints, write their operations, map constraint violations, and preserve transaction rollback boundaries.
---

# Exposed tables and operations

Verification scope: [evidence matrix](../../verification/EVIDENCE.md).

Written against: exposed 1.6.0, arrow 2.3.0.

Exposed 1.6.0 (`org.jetbrains.exposed.v1.*`) on PostgreSQL 17. Each reference names the test that
runs its code, or says that none does.

## Rules

### The model

- A table is an `object` extending `Table`. It describes columns and constraints, nothing else.
- A column keeps its domain type; the cheap part of the type's rule is also a CHECK constraint.
- Every operation is a top-level extension on that table with `context(_: Transaction)`. It takes
  and returns typed values and entities.
- An operation never opens a transaction. The route does, around one use case, with
  `persistence.transact { }` on the `Persistence` collaborator.
- An expected failure (already exists) is a `Raise` context on the operation.

Tables and operations of a feature live in `<feature>/<Entity>Table.kt`.


### Not used

- The DAO API (`Entity`, `EntityClass`, `IntIdTable` with entities).
- Repository interfaces and classes. A table plus its extensions is the repository.
- `SchemaUtils.create`, anywhere. Migrations own the schema, in tests too.
- H2 or any other database than PostgreSQL.

## Read when

| When you are … | Read |
|---|---|
| adding the persistence layer to a service (copy [assets/Persistence.kt](assets/Persistence.kt) and [assets/Database.kt](assets/Database.kt): `Persistence`, `Transaction`, `stored`, `SqlCondition`, `violatesUnique`, `instant`) | [setup](references/setup.md) |
| declaring a table, a typed column, a CHECK constraint, a unique index or a row mapper, or changing a value's rule | [table-and-row-mapping](references/table-and-row-mapping.md) |
| writing insert, find, update or delete, or translating a constraint violation | [operations](references/operations.md) |
| choosing what goes inside `transact`, or recovering from a failed statement | [transaction-boundaries](references/transaction-boundaries.md) |
