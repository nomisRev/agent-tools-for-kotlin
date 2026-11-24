# Setup

Applies when adding the test harness, or understanding how the shared container and dependencies are built.

Testcontainers 2.0.5 (`org.testcontainers:testcontainers-postgresql`, package
`org.testcontainers.postgresql`), image `postgres:17-alpine`, Docker 29. Every test that touches
the database runs against PostgreSQL. There is no H2 and no in-memory substitute.

## Setup

Copy [assets/Harness.kt](../assets/Harness.kt) into `server/test/`, change the package and imports.
Test dependencies: `$libs.testcontainers.postgresql`, `$libs.testballoon.framework.core`
(`testballoon-tests`).

```kotlin
object TestEnvironment {
  suspend fun dependencies(): Dependencies   // started on first use, shared by every test of the run
  val ownDatabase: Resource<Dependencies>     // CREATE DATABASE, migrated, DROP on release
}

fun unique(label: String = "user"): String    // "ada-1f9k3x7q": a name no other test has
class TestClock : Clock                       // starts now, to the second; advance(by)

@TestRegistering fun TestSuite.database(name: String, ownDatabase: Boolean = false, block: suspend (Persistence) -> Unit)
@TestRegistering fun TestSuite.conduit(name: String, ownDatabase: Boolean = false, block: suspend Conduit.() -> Unit)
```

The module's `TestSession` (`TestReport.kt`, `testballoon-tests`) runs the suites and their tests
concurrently:

```kotlin
TestConfig.invocation(TestConfig.Invocation.Concurrent)
  .coroutineContext(Dispatchers.IO.limitedParallelism(64))
  .aroundEachTest { test -> running.withPermit { test() } }   // Semaphore(availableProcessors())
  .executionReport(FailureSummary(module = "server", ownPackage = "conduit"))
```

TestBalloon 1.2.0: a session given its own `testConfig` has none of the default one, so the
dispatcher is named here; concurrent invocation switches `TestScope` off, and a database test
wants real time anyway. The dispatcher is not `Dispatchers.Default`: a test that blocks its thread
(a `CountDownLatch`, JDBC itself) would, with as many such tests as cores, leave no thread for the
coroutine it waits for. The semaphore bounds how many tests run at once: with all of them
started together, on a small or busy machine a test that waits 5 s for an event or measures an
answer fails for no reason of its own.

How it works:

- The container starts the first time a test asks for the dependencies. Testcontainers removes
  it when the JVM exits.
- Testcontainers 2.0.5 exposes `jdbcUrl`, credentials and `createConnection`, not a `DataSource`.
  Use the PostgreSQL driver's `PGSimpleDataSource` with the container URL and credentials.
- `TestEnvironment` builds a test `Env` (the container's URL and credentials, and what a test
  wants configured differently, such as one hash iteration so no test waits for a hash) and
  calls `resource { dependencies(env, dataSource) }.allocate()` once. Migrations and wiring are
  the production ones; only connection acquisition differs. This does not test Hikari
  configuration or shutdown. The graph is never released.
- Production wiring has no overload, default or parameter for a test. What a test needs
  different is a setting in the test `Env`, or its own value in the `Dependencies(...)`
  constructor: `conduit(...)` builds one per test from the shared `persistence` and a `TestClock`,
  so a test moves time (`clock.advance(1.hours)`) without moving another test's. A collaborator
  built from the clock (a token verifier, a session storage) is built there too, per test.
- The fixture lives until JVM exit; Testcontainers handles container cleanup. The unpooled source
  has no pool lifecycle. Leave background jobs unstarted on the shared graph: a job over a whole
  table would change other tests' rows. A test of such a job runs it on `ownDatabase`.
- `ownDatabase` creates `own_<n>` beside the shared database and builds a whole graph on it with
  the same `dependencies`, so it is migrated by Flyway like the shared one; releasing the scope
  drops it. Transactions run on `Dispatchers.IO`, 64 threads, so the run stays below PostgreSQL's
  100 connections without a setting.
- Keep a separate production-startup smoke check for Hikari acquisition, configuration and release.
  See [pgJDBC data sources](https://jdbc.postgresql.org/documentation/datasource/) and
  [Testcontainers JDBC](https://java.testcontainers.org/modules/databases/jdbc/).
- `TestEnvironment.dataSource` is the unpooled source, for a test that needs JDBC itself (another
  connection, a scratch schema).
- A test that calls a function with a `context(persistence: Persistence)` passes it by name
  (`persistence = persistence`). Tally's `server/test/Harness.kt` is this harness for pages and
  forms (browsers with cookies, a per-test session storage); Gavel's adds `served()` for streams.

The shared fixture avoids container start-up per test. Gavel, 215 server tests on one machine:
52 s one after another with a `TRUNCATE` before each, about 10 s concurrently.
