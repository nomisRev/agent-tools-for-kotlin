# Failures and status codes

Read when choosing which `.failure` calls an endpoint declares, their status and order, or how headers and streams fit.

| Declare | Status | On |
|---|---|---|
| `InvalidRequest` | 422 | every endpoint with a body or query parameters |
| the feature's "missing" failure | 404 | every endpoint under a dynamic resource |
| the feature's "not allowed" failure | 403 | every endpoint only some users may call |
| a conflict type | 409 | writes that can collide with stored data |
| `Unauthenticated` | 401 | every endpoint behind authentication |

- Each status code is declared once per endpoint. Two outcomes with one status are one sealed
  type (`UserConflict`).
- The order of `.failure` calls is the order of the handlers in the client's `handle` and of the
  `Raise` contexts in the server's route. Keep the order of the table above: `InvalidRequest`
  first, `Unauthenticated` last.
- A failure type is reused across features where it means the same (`Unauthenticated`,
  `NotTheAuthor`); import it from the feature that declared it.
- The declared type is the one the server's use case raises (`context(_: Raise<UserConflict>)`):
  the route adds no mapping (`spine-routes`, `domain-use-cases`).
- `InvalidRequest` crosses the wire here: add `@Serializable` to it in `Validation.kt` with the
  first endpoint that declares it.
- The success status is not declared. The route answers 200 with `respond(value)`, 201 for a
  `post()` that creates with `respond(value, HttpStatusCode.Created)`, and 204 with
  `respond(Unit)` on an endpoint without a response type.
- Declare expected outcomes with their HTTP semantics, even if the current UI only displays them.
  Unexpected server faults are 500; rate limits and temporary unavailability are not automatically
  500. Infrastructure responses outside the typed contract go through the client fallback.
- Spine has no header support, and cannot declare a stream. Headers go through the Ktor call on the
  server (`call.request.headers`, `call.response.header`) and `request(..., configure = { header(...) })`
  / `SpineResponse.httpResponse.headers` on the client; Gavel keeps one helper file per side
  (`server/src/gavel/http/Headers.kt`, `app/shared/src/gavel/app/ApiHeaders.kt`). A `Location` value
  is `(Api / Api.Listings / listing(id)).path.toString()`. For a stream (SSE) a `StaticResource` with no
  endpoints is the shared path; see `api/src/gavel/api/live/Live.kt`.
- A path helper such as `listing(id)` and a use case with the same name and parameter cannot coexist
  (`domain-use-cases`).
- The server answers a missing or bad token with the `Unauthenticated` body (`ktor-jwt-auth`), so
  the client receives it like any other declared failure.
