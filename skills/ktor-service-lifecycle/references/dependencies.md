# Dependencies, shutdown order and background work

Applies when building `Dependencies`, deciding what owns a resource, or launching background work.

## Dependencies are built inside the scope

Copy [assets/Dependencies.kt](../assets/Dependencies.kt), adjusting the package and imports. It is
Tally's `server/src/tally/env/Dependencies.kt` without what a new application does not have yet
(`hasher`, `sessions`, `site`). `Dependencies` holds what start-up builds: `persistence`
(`Persistence`, from `exposed-tables`) and the `clock`. A slice adds the collaborator it needs as
a constructor property, built in `dependencies` from its settings
(`PasswordHasher(env.passwords.iterations)`).

```kotlin
class Dependencies(val persistence: Persistence, val clock: Clock)

suspend fun ResourceScope.dependencies(env: Env): Dependencies
suspend fun ResourceScope.dependencies(env: Env, dataSource: javax.sql.DataSource): Dependencies
```

The first overload acquires Hikari and delegates to the second. The second borrows its
`DataSource`: it runs Flyway, connects Exposed (with Exposed's own transaction retry off; released
with `TransactionManager.closeAndUnregister`), wraps the database in `Persistence` and sets the
clock to `Clock.System`. The supplied source takes precedence over `env.datasource`; no second
pool is created.

Both overloads are `ResourceScope` functions and stay so: what a graph acquires is released by the
scope that built it. Neither has a parameter or default that only a test would pass. Tests build
what they need in their harness (`postgres-testcontainers`): the shared fixture calls
`resource { dependencies(env, dataSource) }.allocate()` with a test `Env` and a
`PGSimpleDataSource`, so migrations and wiring are the production ones; a test that needs its own
clock or another collaborator calls the `Dependencies(...)` constructor with the shared
`persistence` and its own values (Tally `server/test/Harness.kt`).

Hikari's defaults do not fit a readiness probe: a 30 s wait for a connection (so `/ready` blocks
instead of answering 503), a 5 s validation and no socket timeout. `hikari` sets
`connectionTimeout` from `datasource.connectionTimeout`, `validationTimeout` to the same bound,
and the driver's `connectTimeout` and `socketTimeout`.

Ownership is explicit: the production overload closes Hikari through `ResourceScope`; the caller
owns an injected source. A `DataSource` is not necessarily closeable. `Dependencies` is a plain
value; scope discipline is a convention, not a compiler lifetime guarantee.

Use `autoCloseable` for JVM pools/clients and `install(acquire) { value, exit -> release }` for
other resources. Acquire before use, release in reverse order.

## Order is the shutdown plan

Release runs in reverse order of acquisition. Acquire: pools and clients (inside `dependencies`),
then the background scope, then the server. Shutdown is then: the server stops and drains, the
background scope cancels its coroutines and waits for them, the pool closes. Nothing is closed
under a running request or job.

## Background work

The slice with the first background job adds a scope in `main`, acquired after `dependencies` and
before the server: `structured-concurrency`, `references/background-and-schedules.md`.
