---
name: exposed-queries
description: Write Exposed JDBC joins, bounded paging, child collections, aggregates and conflict-safe writes without N+1 queries; add row locks, isolation levels and a contention retry to transactions.
---

# Exposed queries

Verification scope: [evidence matrix](../../verification/EVIDENCE.md).

Written against: exposed 1.6.0.

Operations are extensions on a table with `context(_: Transaction)`; see `exposed-tables` for the
model and imports. Examples use `ArticleTable` (foreign key `author` to `UserTable`),
`ArticleTagTable(article, tag)` and `FavoriteTable(article, user)`. Those tables exist in no
application here: each reference says which of its code runs in Gavel and which is not run in
this harness.

## Rules

- Join to read a parent; never join to read a collection (it multiplies rows and breaks `limit`).
- Load child collections and counts with one `inList` statement per collection; never run a query
  inside `rows.map { }`.
- Order every paged query and end the order with a unique column; `limit` and `offset` arrive validated.
- The time is a parameter, never read inside the operation. Use `instant(...)`, never `timestamp()`.
- A read followed by a write is not a lock; keep uniqueness constraints and prove locks with a test.

## Read when

| When you are … | Read |
|---|---|
| joining tables, or filtering on an optional parameter or a child | [joins-and-filters](references/joins-and-filters.md) |
| paging a list endpoint or counting the total | [paging](references/paging.md) |
| loading rows with tags, counts or flags | [child-collections](references/child-collections.md) |
| inserting, upserting, deleting, checking existence or storing timestamps | [writes](references/writes.md) |
| writing something that can conflict with another writer, taking a row lock, or adding an isolation level or a retry to `transact` | [concurrent-changes](references/concurrent-changes.md) |
