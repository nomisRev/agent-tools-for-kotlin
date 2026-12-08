# Concurrent changes

Applies when a write can conflict with another writer, or a use case takes a row lock or needs an
isolation level or a retry.

A read followed by a write is not a lock. Use atomic SQL for counters, a version predicate for
optimistic updates, or a row lock when the invariant spans statements. A zero-row versioned
update is an expected conflict. Keep uniqueness constraints even if a preliminary check gives a
friendlier error.

Every use case that takes several row locks takes them in one order; two orders deadlock. In
Gavel the user's row comes before a listing's (`placeBid`, account deletion), and several
listings are locked soonest-closing first, then by id (`ListingTable.lockOf`).

A count and a page read under READ COMMITTED can observe different snapshots; choose a stronger
isolation level only when the contract requires a consistent snapshot.

## Retrying a transaction

A retry is not part of `Persistence`. It is an Arrow `Schedule` composed around the call, where
the use case is called (a route, a job):

```kotlin
val bid = contention.retry(SQLException::class) {
  persistence.transact { placeBid(listing, amount, now) }
}
```

`contention` is [Contention.kt](../assets/Contention.kt): copy it into `persistence/` with the
first use case that takes a lock or runs above READ COMMITTED, and add the dependency
`arrow-resilience`. `retry` is `arrow.resilience.retry`. `verification/probe`'s `ContentionTest`
runs it: a serialization failure runs the block again, a deadlock at most three more times, a
unique violation and a raise not at all.

A schedule is built from parts, so another policy is another composition, not another parameter:
`Schedule.recurs(n)` bounds the attempts, `Schedule.exponential(base)` or `spaced(wait)` sets the
waits, `zipLeft` runs two together, `doWhile { failure, _ -> … }` decides which failures count.
`retry(SQLException::class)` hands the schedule only that exception; a raise is a
`CancellationException` and leaves at once.

What is specific to PostgreSQL:

- It recommends retrying a serialization failure (SQLSTATE 40001), and a retry is appropriate
  after a deadlock (40P01), provided the whole transaction is run again, including its reads and
  the decisions made on them. So the retry goes around `transact`, never inside the block: each
  attempt is a new transaction.
- The block must be safe to repeat: no email, no remote call, no mutable state carried from one
  attempt to the next.
- Every other failure (a unique violation, a lost connection) is not retried.
- `Schedule.recurs(3)` is four attempts in total. The exponential waits are ceilings of 10, 20
  and 40 ms; every wait is drawn at random below its ceiling (full jitter). Arrow 2.3.0's own
  `jittered` changes only the first wait, hence the helper in the asset.
- Three retries and 10 ms are tuning, not a guarantee. Jitter lowers the chance of a second
  collision and cannot exclude it. Frequent deadlocks mean the lock order is wrong.
- Exposed's own retry stays off (`defaultMaxAttempts = 1` where the database is connected). With
  its default of three attempts a race test that checks only the outcome passes without the lock,
  because the losers hit the unique constraint and are silently run again.

## An isolation level

A level is an argument of Exposed's `transaction`, so the use case that needs one adds a parameter
to `Persistence.transact`:

```kotlin
suspend fun <A> transact(isolation: Int? = null, block: Transaction.() -> A): A =
  withContext(Dispatchers.IO) {
    // Naming a level costs a statement per transaction.
    if (isolation == null) transaction(database) { block() }
    else transaction(database, transactionIsolation = isolation) { block() }
  }
```

`persistence.transact(Connection.TRANSACTION_REPEATABLE_READ) { }`. It cannot be a statement in
the block: PostgreSQL refuses `SET TRANSACTION ISOLATION LEVEL` there ("must be called before any
query"; Exposed 1.6.0 has already run one). PostgreSQL runs READ UNCOMMITTED as READ COMMITTED.
Gavel's `Persistence` passes the level the same way (`server/test/PersistenceTest.kt`).

## Testing a lock

Prove a lock with two transactions and a latch inside one database test, on rows that test made,
and see the test fail once with the lock removed: delete the lock, run the test, restore it, and
say so in the evidence. A race test never seen failing proves nothing. Verify no lost updates,
duplicate records or partial commits.
