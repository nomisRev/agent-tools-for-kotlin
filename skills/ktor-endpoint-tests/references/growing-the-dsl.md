# Growing the DSL

Applies when a test helper repeats, time must be pinned, statements are counted or streaming is tested.

## Growing the DSL

- A call the tests of one feature repeat is a private extension on `HttpClient` in that suite's
  file (`publish`, `edit`).
- A helper every feature needs (`signedIn`) is a member of `Conduit` in `Harness.kt`.
- Something to pin, such as the time, is a collaborator in `Dependencies`: the route functions
  take `Clock` as a context parameter, and `Application.app(dependencies)` passes
  `dependencies.clock` by name at the edge. The DSL builds each test's `Dependencies(...)` with a
  `TestClock` the test moves (`clock.advance(1.hours)`) and with whatever is built from the clock
  (`Tokens`, a session storage); production gets no parameter for it (`postgres-testcontainers`).
- A DSL helper that most callers ignore the result of is marked `@IgnorableReturnValue`
  (`sell` in Gavel's `server/test/BrowseTest.kt`); otherwise the caller writes `val _ =`.
- To prove "no N+1", count statements: `persistence.transact { registerInterceptor(counter) }` with an Exposed
  `StatementInterceptor` that increments in `beforeExecution` (`StatementCounter` in Gavel's
  `server/test/BrowseTest.kt`), then assert the same count for pages of 1, 10 and 50.
- `runTestApplication`'s client receives a response only after the handler returns, so it cannot test
  streaming. Use `embeddedServer(Netty, port = 0)` with a CIO client (`served()` in Gavel's
  `server/test/Harness.kt`).
- Ktor 3.6.0's SSE client gives a comment event the id of the last event before it. A helper that
  reads "the next event" tells a comment by `data == null && comments != null`, never by a missing
  id: a heartbeat that falls between two events is otherwise read as an event, which shows only
  when tests run concurrently and requests slow down.
- A helper that waits for "the next event" has one deadline over the whole wait, not one per line
  read: heartbeats arrive inside any per-line timeout, and the test then never ends.
- A stream tells its client it is open before it has read where the listing stands, so a test
  that acts right after "connected" on a stream without `Last-Event-ID` can lose that event. The
  helper waits for the first heartbeat, which the server sends only after that read
  (`Listener.live()` in Gavel's `server/test/Harness.kt`); no signal is added to production for it.
