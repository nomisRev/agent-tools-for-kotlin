---
name: ktor-endpoint-tests
description: Test typed Ktor endpoints, authentication and declared failures against PostgreSQL using the project test DSL.
---

# Endpoint tests

Verification scope: [evidence matrix](../../verification/EVIDENCE.md).

Written against: toolchain 0.14.0, spine 0.12.2, testballoon 1.2.0.

Tests are TestBalloon suites in `server/test/` (`testballoon-tests`), run with
`tack test server` (Docker must be running). One suite per feature: `UsersTest`,
`ArticlesTest`. The DSL is in `server/test/Harness.kt` (`postgres-testcontainers`).

## Rules

- The endpoint test `conduit("...") { }` is the default; it never builds the application itself.
- Requests go through the Spine client; assertions compare typed values, not status codes and body strings.
- One client per actor; set state up through the API, not by inserting rows.
- Tests run concurrently on one shared database: each actor is a new user (`signedIn()`), nothing
  is asserted about rows the test did not make (`postgres-testcontainers`).
- Every endpoint gets the success, each declared failure and, if protected, the call without a token.
- No mocks of the database, no H2, no `SchemaUtils.create`, no `@Test` classes, no tests that depend on another's data or on its absence.

## Read when

| When you are … | Read |
|---|---|
| writing an endpoint test or choosing the kind of test | [writing-tests](references/writing-tests.md) |
| adding a helper, pinning the time, counting statements or testing streaming | [growing-the-dsl](references/growing-the-dsl.md) |
| sending a raw request, testing a use case or table operation, or checking the not-used list | [raw-and-database-tests](references/raw-and-database-tests.md) |
