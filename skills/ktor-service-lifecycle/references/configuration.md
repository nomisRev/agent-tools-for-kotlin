# Configuration

Applies when reading or adding settings in `application*.yaml` and `Env`, or deploying the server.
The code is Tally's (`server/src/tally/env/Env.kt`, `server/resources/`, `server/test/ConfigurationTest.kt`).

```kotlin
// env/Env.kt
@Serializable
data class Env(val server: Server, val datasource: DataSource) {
  @Serializable data class Server(val host: String, val port: Int)

  @Serializable
  data class DataSource(
    val url: String,
    val username: String,
    val password: String,
    val connectionTimeout: Duration,
    val socketTimeout: Duration,
  ) {
    override fun toString(): String =
      "DataSource($url, $username, *****, $connectionTimeout, $socketTimeout)"
  }
}

const val ENVIRONMENT_VARIABLE: String = "TALLY_ENV"

/**
 * Loads the production file only in production: Ktor resolves its `$VARIABLE`s when a file is
 * loaded. Throws [IllegalStateException].
 */
fun env(environment: String?): Env {
  val file =
    when (val env = environment?.lowercase() ?: "prod") {
      "dev",
      "prod" -> "application-$env.yaml"
      else -> error("$ENVIRONMENT_VARIABLE must be dev or prod (unset is prod), not \"$env\".")
    }
  return ApplicationConfig("application.yaml").mergeWith(ApplicationConfig(file)).getAs<Env>()
}
```

Three files in `server/resources/`; no deployment can run with a committed secret.

```yaml
# application.yaml: what is the same in every environment
server:
  host: 0.0.0.0
  port: "$PORT:8080"
datasource:
  connectionTimeout: "$DB_CONNECTION_TIMEOUT:PT1S" # how long a request waits for a connection; /ready answers 503 within about this
  socketTimeout: PT30S                             # how long a statement waits for a silent database before its connection fails
```

```yaml
# application-dev.yaml: TALLY_ENV=dev, public values for the local run (matches compose.yaml)
datasource:
  url: "jdbc:postgresql://localhost:5432/tally"
  username: tally
  password: tally
```

```yaml
# application-prod.yaml: TALLY_ENV unset or prod; no defaults, so a missing variable stops the start
datasource:
  url: "$DATABASE_URL"
  username: "$DATABASE_USERNAME"
  password: "$DATABASE_PASSWORD"
```

- `main` calls `env(getProperty(ENVIRONMENT_VARIABLE) ?: getenv(ENVIRONMENT_VARIABLE))` before
  `resourceScope`. The environment name is a parameter, so a test calls `env("dev")`.
- The fields are typed (`Int`, `kotlin.time.Duration`, `Boolean`, Ktor's `Url`): `getAs<Env>()` decodes
  them and a value of the wrong type stops the start. There is no validation pass after it.
- `mergeWith`: the environment's file wins over `application.yaml`.
- Ktor's YAML loader resolves `$VAR` when a file is loaded (system property first, then the
  environment), so the production file is loaded only in production; `dev` never reads it.
  `"$VAR:default"` gives a default; `"$VAR"` without one throws `ApplicationConfigurationException`
  naming the variable.
- A unit test sets the production variables as system properties and clears them in `finally`,
  one block at a time (`synchronized`): the properties are the process's and tests run concurrently.
- A `kotlin.time.Duration` is written in ISO-8601 (`P30D`, `PT15M`). `30d` fails at start-up with
  "Invalid ISO duration string format".
- A value with a secret gets a `toString` without it, as `DataSource` has.
- A new group of settings is a nested `@Serializable data class`, a property on `Env` and a
  section in `application.yaml` (or in the dev and prod files when it differs); Tally's
  `server.origin` (a `Url`, `$TALLY_ORIGIN` in production), `session.secureCookie` and
  `passwords.iterations` came that way. A value production configures
  is a setting; it is not a default parameter a test overrides. Pass a function the group or value
  it needs (`hikari(env.datasource)`, `PasswordHasher(env.passwords.iterations)`), not `Env`.
- Running by hand: `TALLY_ENV=dev ./kotlin run -m server`. A deployment sets `DATABASE_URL`,
  `DATABASE_USERNAME`, `DATABASE_PASSWORD` (and whatever its other groups read) and not
  `TALLY_ENV`. The variable is named after the application: `<NAME>_ENV`.
