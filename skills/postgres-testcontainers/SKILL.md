---
name: postgres-testcontainers
description: Run concurrent database and endpoint tests against one shared PostgreSQL database with data unique to each test, using production dependency wiring.
---

# PostgreSQL in tests

Verification scope: [evidence matrix](../../verification/EVIDENCE.md).

Written against: testcontainers 2.0.5, flyway 13.12.2, postgresql 42.7.14.

## The rule

**One container, one database, one shared dependency graph per test JVM; nothing is emptied
between tests, and they run concurrently.** Tests use an unpooled `PGSimpleDataSource`; each
transaction closes its connection. Do not create a pool per test.

Isolation comes from the data: a test reads and changes only the rows it made, and passes
whatever other rows exist and whatever runs beside it. A test that only passes on empty tables,
alone or in a given order is a wrong test; do not add a `TRUNCATE`, a clean-up or a sequential
suite to make it pass.

- Every value a table holds unique is new in each test: `unique("ada")`, and helpers built on it.
  No literal username, email or id; compare with what the server answered.
- No statement over a whole table: count, read and delete by the test's own key.
- Tests go through `database("...")` and `conduit("...")`; a test body takes `persistence` from
  them, never from `TestEnvironment.dependencies()`.
- An operation that is over every row by its nature (a clean-up job, a feed of everything) is
  tested in a database of its own, `ownDatabase = true`: same container, still concurrent. It is
  the exception, named in the test for that operation only.
- The schema comes from migrations, never `SchemaUtils.create`.
- The harness builds what a test needs: a test `Env` for `dependencies(env, dataSource)`, and a
  per-test `Dependencies(...)` with a `TestClock`. Production code gets no parameter, default or
  overload for it.
- After a change to the harness, or to anything a test waits on, `tack test server -n 10`: one green
  concurrent run says little. Three timing faults of Gavel's stream helper showed only on repeats.

## The pattern

The harness is five parts, whatever the application holds:

1. **One container per test JVM**, started on first use, and an unpooled data source to it.
2. **The production graph, once**: a test `Env` and `resource { dependencies(env, dataSource) }
   .allocate()`, so migrations and wiring are the ones production runs. It is never released.
3. **A per-test graph by the constructor**: `Dependencies(...)` from the shared parts that hold
   the database and the test's own parts (a `TestClock`, anything built from the clock, an
   in-memory store). A test then moves its time or its state without touching another test's.
4. **Two test functions**, `database(name) { persistence -> }` and `<application>(name) { }`,
   which hand that graph to the body; the second starts the application on it.
5. **A database of its own** on the same container for the rare whole-table subject.

[Harness.kt](assets/Harness.kt) is these parts for `Dependencies(persistence, clock)`. An
application adds its collaborators in 2 and 3 and its helpers on the class its test function
hands out; Tally's `server/test/Harness.kt` is one for forms and cookies.

## Read when

| When you are … | Read |
|---|---|
| adding the harness (copy [Harness.kt](assets/Harness.kt)) or asking how the container and graph are built | [setup](references/setup.md) |
| writing a database or endpoint test | [using](references/using.md) |
| a database test fails to start, or asking what is not verified | [failures](references/failures.md) |
