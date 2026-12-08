---
name: spine-routes
description: Implement Spine endpoints with typed Raise contexts, validation at the boundary, transaction boundaries and use cases that raise the declared failures.
---

# Spine routes

Verification scope: [evidence matrix](../../verification/EVIDENCE.md).

Written against: spine 0.12.2, arrow 2.3.0.

The endpoint is declared in the `api` module (`spine-endpoints`). A route implements it.

Setup: the server depends on `dev.opensavvy.spine:server` and `dev.opensavvy.spine:server-arrow`.
`routeWithRaise` is `opensavvy.spine.server.arrow.routeWithRaise`; there is nothing to copy. It
needs Spine 0.12.2 or later, never 0.12.1, and an endpoint with one to six declared failures
([troubleshooting](references/troubleshooting.md)).

## Rules

- A route validates the input (`Registration(body)`, `ArticleFilter(parameters)`,
  `Slug(idOf(...))`), calls use cases inside `persistence.transact { }`, and converts the result:
  `respond(result.toResponse())`. Rules about stored data belong to the use case.
- Work that must not hold a connection (hashing a password, a remote call) and work that must
  follow the commit (publishing an event, a callback) happen in the route, outside `transact`.
- A use case raises the failure the endpoint declares, so the route maps nothing: the block's
  `Raise<F>` contexts satisfy the use case's. A raise leaves `transact` and rolls it back.
- Only a server error that really differs from the declared failure is converted, inline in the
  route; no named `mapX` function.
- A route function takes its collaborators (`Persistence`, `Tokens`, `Clock`) as named context
  parameters, not `Dependencies`; `Application.app` passes them by name. A value or configuration
  stays a plain parameter (`fullstack-kotlin-architecture` lists the four forms).

## Read when

| When you are … | Read |
|---|---|
| writing a route: what it does, what the block provides, path parameters | [route-shape](references/route-shape.md) |
| wondering where a failure comes from, or converting a server-only error | [error-mapping](references/error-mapping.md) |
| facing a wrong failure status, a seventh failure or a route that no longer compiles | [troubleshooting](references/troubleshooting.md) |
