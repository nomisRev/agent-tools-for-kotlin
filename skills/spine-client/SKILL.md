---
name: spine-client
description: Configure and call the typed Spine API from app presenters, including authentication, query parameters and network failure handling.
---

# Spine client

Verification scope: [evidence matrix](../../verification/EVIDENCE.md).

Written against: spine 0.12.2, toolchain 0.14.0.

## Rules

- The endpoint tree in `api` plus the Spine client is the typed client; nothing to generate.
- Calls are made from presenters, wrapped in `attempt` (`attempt({ call }) { problem: CallProblem -> … }`); `handle` takes one lambda per declared failure, then the success.
- No hand-written URLs, no `client.get("/api/...")`, no JSON strings, no status-code checks, no DTOs of the app's own.
- One client for the app's lifetime; the access token is read from the `Session` on every request.
- A 401 is mended in the client: one refresh, then the request once more. Presenters only ever see
  `Unauthenticated`; they never refresh, and never retry a 401 themselves.
- A `handle` lambda for a failure never returns `null`: Spine reads that as "not this failure". Raise in the lambda (`raise(SessionEnded)`) or return a value.

## Read when

| When you are … | Read |
|---|---|
| creating the `HttpClient`, its dependencies or lifetime, or changing what a 401, a refresh or signing out does (copy [ApiClient.kt](assets/ApiClient.kt)) | [configuration](references/configuration.md) |
| calling an endpoint: paths, `handle`, query parameters, `bodyOrThrow`, errors | [calling](references/calling.md) |
| validating before sending, or deciding timeouts, retries and closing the client | [validation-and-retries](references/validation-and-retries.md) |
