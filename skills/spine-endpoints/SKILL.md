---
name: spine-endpoints
description: Declare the shared Spine endpoint tree, request/response types, parameters and typed HTTP failures.
---

# Spine endpoints

Verification scope: [evidence matrix](../../verification/EVIDENCE.md).

Written against: spine 0.12.2.

Spine's `api` is published for JVM, JS, Wasm, iOS, macOS, Linux and Windows. The `api` module
depends on `dev.opensavvy.spine:api`, exported. The server adds
`dev.opensavvy.spine:server-arrow` for `routeWithRaise` (`spine-routes`).

## Rules

- `StaticResource` is a fixed path segment, `DynamicResource` a path parameter; the parent is
  given as type argument and as constructor argument.
- Declare `InvalidRequest` (422) on every endpoint with a body or query parameters, and
  `Unauthenticated` (401) on every endpoint behind authentication. Order: `InvalidRequest` first,
  `Unauthenticated` last. `InvalidRequest` in `Validation.kt` gets `@Serializable` when the first
  endpoint declares it.
- A declared failure is the type the server's use case raises; it lives in `api`.
- Each status code is declared once per endpoint; two outcomes with one status are one sealed type.
- At most six failures per endpoint (limit of `routeWithRaise` and the client's `handle`).
- Build paths only with a typed helper per dynamic resource; a path parameter is a `String`.
- Never read a typed query parameter on the server: it throws (500, not 422). Declare it nullable
  and let the filter's companion `invoke` (`ArticleFilter(parameters)`) read the raw strings.
  Always bound `limit`.
- Query parameters are `String`, `Boolean`, integer and floating-point types or `Uuid`, never a
  value class.

## Read when

| When you are … | Read |
|---|---|
| declaring a resource, endpoint, request or response in the tree | [tree](references/tree.md) |
| choosing which failures an endpoint declares, their status or order; using headers, `Location`, a stream or a 201 | [failures](references/failures.md) |
| adding a dynamic resource, a path helper or nested resources | [path parameters](references/path-parameters.md) |
| adding a query parameter, a filter, paging or `limit` | [query parameters](references/query-parameters.md) |

## After changing the tree

`tack build server shared`. A changed request, response or failure
list breaks the route and every caller at compile time; that is the point.
