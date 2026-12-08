# Requirements and failures

Applies when a database test fails to start or connect, or when asking what is not verified.

## Requirements and failures

Known causes, from how the libraries behave; none was reproduced here.

| Symptom | Cause |
|---|---|
| "Could not find a valid Docker environment" | the Docker daemon is not running; check `docker info` |
| Client version too old / API errors on Docker 29 | a Testcontainers older than 2.0.2 or 1.21.4; use the version above |
| `org.testcontainers.containers.PostgreSQLContainer` does not resolve | that is the 1.x package; 2.x is `org.testcontainers.postgresql.PostgreSQLContainer` |
| "too many clients already" | something opens its own pool or `Database.connect` per test (use `TestEnvironment`) |
| A test passes alone and fails in the full run, or the other way round | it reads rows it did not make: a literal name or id, a count over a table, a whole-table operation on the shared database ([using](using.md)) |
| "source database "template1" is being accessed by other users" on `CREATE DATABASE` | something holds a connection to `template1`; connect to the test database instead |
| Flyway: "No database found to handle jdbc:postgresql" | `flyway-database-postgresql` is missing next to `flyway-core` |

The image is pulled on the first run. Pin its major version to production's.

Streaming endpoints cannot be tested through `runTestApplication`: Gavel's `served()` helper in
`server/test/Harness.kt` starts a Netty server on port 0 instead (`ktor-endpoint-tests`).

## Not verified

Running these tests in CI, and reusing a container between runs.
