---
name: fullstack-kotlin-architecture
description: Map a full-stack feature to modules, packages and skills; read first when scaffolding or changing architecture.
---

# Full-stack Kotlin architecture

Verification scope: [evidence matrix](../../verification/EVIDENCE.md).

```
api/      kmp/lib   what client and server agree on: values, requests, responses, failures, endpoints
server/       jvm/app      Ktor, the domain, PostgreSQL
app/shared/   kmp/lib      the app: Compose UI, presenters, navigation, client configuration
app/desktop/  jvm/app      desktop entry point
app/android/  android/app  Android entry point
```

`server` and `app/shared` depend on `api`. Nothing depends on `server`. There is no separate client
module: the endpoint tree in `api` plus the Spine client is the typed client.

An application has one frontend. Instead of the Compose app it can be the web: `web/` (islands)
and `browser/` (the Wasm bundle) in place of `app/`, with pages rendered by `server`. Then steps 9 to 11 below are a
page, an island and their checks from `compose-html-ssr`, and the `compose-*` skills do not apply.

## Rules

- Work from the contract inwards; each step compiles before the next.
- Packages are features in every module; domain values are shared through `api`.
- Keep server entities separate from wire responses. A failure the client is told is one type, in
  `api`, raised by the use case; no second server-side error type, no `mapX` function.
- A raw request, form or parameters object becomes its validated type by that type's companion
  `invoke`: `Registration(request)`, `ArticleFilter(parameters)`.
- Top-level functions. What a function needs reaches it in one of four forms:
  - `Dependencies`: what start-up builds, passed once from `main` to `Application.app`.
  - a named context parameter: a collaborator used down the call chain (`persistence`, `hasher`,
    `clock`, the session `storage`, the HTTP client), passed by name in `Application.app` and in tests.
  - `context(_: …)`: a capability of the call site (`Raise<E>`, `Transaction`, a principal
    context), or a limit on where a function may be called (`stored` is `context(_: Table)`).
  - a plain parameter: a value or configuration used at that level (`now`, a policy, a callback).
- Nothing in production exists only for a test: no parameter, default, overload, `open` or hook.
  A test builds what it needs in the test harness.
- `AGENTS.md` owns the cross-cutting rules; code conventions are in `references/one-request.md`.
- Two results are a small `value class` with named properties (`Presented`, `StoredUser`), never
  a `Pair` or `Triple`. Destructure by name: `val (user, password) = stored`, renamed
  `val (label = title) = entry`, also `for ((key, value) in map)`. Brackets (`val [a, b] = …`)
  only for what has no named properties, such as regex groups. Every form:
  [Destructuring.kt](../../verification/probe/src/gate/Destructuring.kt).

## Adding a feature or an endpoint

Work from the contract inwards. Each step compiles before the next.

| Step | Do | Skill |
|---|---|---|
| 1 | Values the feature introduces, with their rules | `validated-values` |
| 2 | Request, validated request, response, the failures the server raises | `api-requests-responses` |
| 3 | The endpoint in the tree, with every failure and status | `spine-endpoints` |
| 4 | Migration, table object, row mapping | `postgres-migrations`, `exposed-tables` |
| 5 | Queries and writes the feature needs | `exposed-tables`, `exposed-queries` |
| 6 | Entity, use case that raises the declared failures | `domain-use-cases`, `arrow-typed-errors` |
| 7 | Route, protection | `spine-routes`, `ktor-jwt-auth` |
| 8 | Endpoint test: the success and every declared failure | `ktor-endpoint-tests`, `testballoon-tests` |
| 9 | The screen: events, model, presenter that calls the endpoint | `compose-mvi-presenters`, `spine-client` |
| 10 | The stateless composable, and the route to it | `compose-state-and-recomposition`, `compose-navigation` |
| 11 | Presenter test: the success, each failure, no connection | `compose-testing` |

Also: `kotlin-toolchain-project` and `compose-app-modules` for modules, dependencies and commands;
`ktor-service-lifecycle` for `main`, configuration, resources and background work;
`structured-concurrency` for parallel work inside a request; `postgres-testcontainers` for the
test database; `compose-ui-pitfalls` for effects, lists, modifiers and accessibility; `compose-hot-reload-mcp` to
run and drive the desktop app; `android-cli` for the Android app.

## Read when

| When you are … | Read |
|---|---|
| tracing a call from screen to table, or checking the cross-module conventions | [one-request](references/one-request.md) |
| deciding which file or package a piece of code belongs in | [where-things-go](references/where-things-go.md) |
| checking versions or choosing iOS, web or store targets | [baseline-and-bootstrap](references/baseline-and-bootstrap.md) |
