# Transaction boundaries

Applies when deciding what runs inside `transact`, or handling a failed statement.

```kotlin
val password = hasher.hash(registration.password)   // slow work first, outside the transaction
val now = clock.now()
val user =
  recover({ persistence.transact { register(registration, password, now) } }) {
    conflict: RegistrationConflict -> …
  }
```

`persistence` is the context parameter of the route function (`context(persistence: Persistence)`).

- Everything in one `transact` block commits or rolls back together.
- **A raise rolls back.** A block that changes a row and then raises leaves that row as it was,
  and the error arrives at the caller's `Raise` (Gavel's `PersistenceTest`, "a raise inside the
  block rolls it back …").
- The caller's `Raise` is available inside the block; nothing is needed to cross it. Where the
  error is handled decides: `recover({ persistence.transact { … raise(e) } }) { … }` (or `raised`
  in a test) rolls back; `persistence.transact { recover({ … raise(e) }) { … } }` makes the error
  a value inside the block and the transaction commits.
- **After a failed statement the transaction is unusable**: recovering from a unique violation
  inside the block and running another statement fails with SQL state `25P02`, "current
  transaction is aborted" (PostgreSQL's behaviour; no test in this harness). Let the error leave
  the block.
- A preliminary `find` is advisory: concurrent writers can still collide. Keep the constraint and
  translate its violation (`violatesUnique`), or use conflict-safe SQL (`exposed-queries`).
- A block runs once: Exposed's own retry is off where the database is connected
  ([setup](setup.md)). Retrying after a serialization failure or a deadlock, and choosing an
  isolation level, are in `exposed-queries`,
  [concurrent-changes](../../exposed-queries/references/concurrent-changes.md).
- Keep the block short and free of remote calls. Fetch before it, publish after it.
- Do not nest `transact` calls; pass the transaction on through the context.
