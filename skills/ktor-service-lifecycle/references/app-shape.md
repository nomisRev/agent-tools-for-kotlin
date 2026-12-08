# The shape

Applies when writing or changing `Main.kt`, `Application.app`, `/health`, `/ready` or shutdown behaviour.

```kotlin
// Main.kt
fun main() = SuspendApp {
  val env = env(getProperty(ENVIRONMENT_VARIABLE) ?: getenv(ENVIRONMENT_VARIABLE))
  resourceScope {
    val dependencies = dependencies(env)
    val _ = server(Netty, host = env.server.host, port = env.server.port) { app(dependencies) }
    awaitCancellation()
  }
}

fun Application.app(dependencies: Dependencies) {
  install(ContentNegotiation) { json(Json {
    explicitNulls = true
    encodeDefaults = false
  }) }
  install(CallLogging)   // omits the query string; add format { call -> "... ${call.request.uri}" } to see it
  routing {
    get("/health") { call.respond(HttpStatusCode.OK) }   // liveness: asks nothing of PostgreSQL
    get("/ready") {                                        // readiness: can serve a request now
      val ready = catch({
        val _ = dependencies.persistence.transact { queryTimeout = 1; exec("SELECT 1") }
        true
      }) { _: SQLException -> false }
      call.respond(if (ready) HttpStatusCode.OK else HttpStatusCode.ServiceUnavailable)
    }
    // The edge: every collaborator is handed over by name, here and nowhere else.
    val persistence = dependencies.persistence
    val clock = dependencies.clock
    userRoutes(persistence = persistence, hasher = dependencies.hasher)
    articleRoutes(persistence = persistence, clock = clock)
  }
}
```

Tally's is `server/src/tally/Main.kt`, with the two probes in `monitor.kt`; Gavel's
(`server/src/gavel/Main.kt`) adds JSON, SSE and background jobs.

- A configuration that cannot be read throws out of `main` before anything is acquired
  ([configuration](configuration.md)).
- The clock is `dependencies.clock`: `Clock.System` is written once, in `dependencies`.
- `SuspendApp` (`io.arrow-kt:suspendapp`) turns SIGTERM and SIGINT into cancellation of the block.
- `resourceScope` (`arrow-fx-coroutines`) runs every registered release when the block ends,
  whether it completes, fails or is cancelled.
- `server(...)` (`arrow.continuations.ktor.server`, `io.arrow-kt:suspendapp-ktor`) installs the
  engine as a resource: its release stops accepting requests and drains the ones in flight.
- Endless requests (SSE) must be ended before the engine stops, or the drain waits for them: register
  `onRelease { live.close() }` after `server(...)` so it runs first (measured: stream ended 44 ms after
  SIGTERM, JVM exited after 1.27 s; `server/src/gavel/Main.kt`). suspendapp-ktor's `server()` defaults
  to `preWait = 30.seconds` outside development mode; this was not observed because Ktor's shutdown
  hook was enabled.
- `awaitCancellation()` keeps the scope open until the process is told to stop.
- `Application.app` takes the finished `Dependencies` and builds nothing. Tests call the same
  function (`ktor-endpoint-tests`).
- A feature adds one line: its `xRoutes(...)` call. Its collaborators are context parameters
  (`context(persistence: Persistence, clock: Clock)`), passed by name
  (`-Xexplicit-context-arguments`); data such as a callback or a policy is an ordinary argument.
  There is no `with(...)` or `context(...) { }` wrapper. `Dependencies` is read here and nowhere
  else.
- The result of `exec` is discarded with `val _ =`: an unused result is a compile error.
- `/health` and `/ready` are plain Ktor routes outside the API tree: they are for the platform, not
  for clients. `/health` is liveness and never touches the database: a check that does fails on
  every instance at once when PostgreSQL is slow, and the restarts that follow add load to it.
  `/ready` is readiness: one query with a timeout, 503 when PostgreSQL does not answer (within `datasource.connectionTimeout`, not Hikari's 30 s
  default; see `dependencies`), which takes
  the instance out of rotation without restarting it. Start-up scripts wait for `/ready`.
- An exception that escapes a route is answered with 500 by Ktor and logged. Do not catch it in
  the route.
