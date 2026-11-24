---
name: ktor-service-lifecycle
description: Wire Ktor startup, configuration and scoped dependencies, including an injected DataSource and graceful shutdown.
---

# Ktor service lifecycle

Verification scope: [evidence matrix](../../verification/EVIDENCE.md).

Written against: toolchain 0.14.0, arrow 2.3.0, exposed 1.6.0, flyway 13.12.2, hikari 7.1.0.

Verified by running the server against PostgreSQL 17 and stopping it with SIGTERM.

## Rules

- Everything is acquired in one `resourceScope` inside `SuspendApp`; release runs in reverse order: server, background scope, pool.
- `Application.app(dependencies)` takes the finished `Dependencies` and builds nothing; tests call
  the same function. The clock is `dependencies.clock`.
- Configuration is `env(environment)`: typed fields decoded by `getAs<Env>()`, no validation pass.
- No parameter, default or overload exists for a test; tests build what they need in their harness.
- Route functions declare the collaborators they need as context parameters, passed by name in
  `Application.app`; not the complete graph.
- Do not catch an exception that escapes a route; Ktor answers 500.

## Read when

| When you are … | Read |
|---|---|
| writing `Main.kt`, `Application.app`, `/health`, `/ready` or SSE shutdown | [app-shape](references/app-shape.md) |
| adding a setting to `Env` or `application.yaml` | [configuration](references/configuration.md) |
| building `Dependencies`, injecting a `DataSource`, ordering shutdown or launching background jobs (copy [Dependencies.kt](assets/Dependencies.kt)) | [dependencies](references/dependencies.md) |
| running locally (copy [compose.yaml](assets/compose.yaml)) or installing a plugin | [running-and-plugins](references/running-and-plugins.md) |
