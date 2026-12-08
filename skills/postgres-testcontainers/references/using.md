# Using it

Applies when writing a test against the database or deciding how tests are isolated.

## Using it

```kotlin
val PersistenceTest by testSuite {
  database("a raise rolls the transaction back") { persistence ->
    val ada = registration(unique("ada"))
    val result = raised<UserConflict> {
      persistence.transact {
        val _ = register(ada, password)   // val password = hasher.hash(...) before the block
        register(ada, password)
      }
    }
    assertEquals(UserConflict.UsernameTaken(ada.username), result)
    assertNull(persistence.transact { UserTable.findWithPassword(ada.email) })
  }
}
```

- `database("...") { persistence -> }` for use cases and table operations; `conduit("...") { }` for
  endpoints (`ktor-endpoint-tests`). Both hand out the shared database as the other tests left it
  and are leaving it right now: rows of other tests are there, ids start anywhere.
- The test's own data is new: `unique("ada")` for a name that is the subject, and the helpers
  the application's harness builds on it (a new signed-in user). Compare with what came back,
  never with a literal.
- "Nothing was written" is asserted on the test's own key (no user of this name, no bids of this
  listing), never as a table's total. A missing row is one the test removed, or an id past any
  sequence value.
- Never call `TestEnvironment.dependencies()` from a test body; `persistence` comes from the two
  functions. `TestEnvironment.dataSource` is for a test that needs JDBC itself, and
  `TestEnvironment.ownDatabase.bind()` in a `resourceScope { }` for one that needs a whole graph
  of its own.
- Time is the test's: `clock.advance(…)` in `conduit`, or `now` passed to the use case in
  `database`. No test waits for real time to pass an expiry.
- The schema comes from the migrations. Do not call `SchemaUtils.create` or run DDL in a test; a
  test that needs a table needs a migration.
- Set state up inside the test, through use cases or the API.

## A database of its own

```kotlin
database("a sign-in whose token expired is deleted with all its rows", ownDatabase = true) { persistence ->
  …
  assertEquals(2, persistence.transact { deleteEndedSessions(now + 31.days) })
}
```

For a test whose subject is an operation over a whole table: a job that deletes or settles
everything due, a feed whose exact content and end are asserted. Unique data does not separate
such a test, and on the shared database it would change the other tests' rows. It still runs
concurrently with every other test. Use it for nothing else: a list of one seller, one user's
rows or one listing are not whole-table and stay on the shared database. In Gavel 29 of 215
tests have one.

## What belongs to the process

A system property or the JVM's default time zone is shared by every concurrent test, whatever the
database. A helper that sets one takes a lock for its block (`ConfigurationTest.withProperties`);
a test that needs the whole JVM to itself goes in a suite of TestBalloon's sequential compartment,
`testSuite(compartment = { TestCompartment.Sequential })`, which runs apart from the concurrent
ones.
