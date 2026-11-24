---
name: api-requests-responses
description: Define raw requests, accumulated validation, typed responses and failures in api; includes nullable partial updates and their JSON contract.
---

# Requests, responses, failures

Verification scope: [evidence matrix](../../verification/EVIDENCE.md).

Written against: arrow 2.3.0.

## Rules

- Three shapes per request: raw `@Serializable` request, validated output (a `value class` with a
  private constructor, not serializable, what use cases take; several fields: no `@JvmInline`),
  typed `@Serializable` response and failures. Responses and models that need `copy` stay `data class`.
- A feature's wire types live in `api/src/<root>/api/<feature>/<Feature>s.kt`, common code only
  (no `java.*`; timestamps are `kotlin.time.Instant`).
- Request fields are `String`, `Int`, `Boolean` or lists of them, never a validated value class:
  decoding does not run its rule.
- The validated type's companion `invoke` takes the raw request and is the only way in:
  `Registration(request)`. It depends on the request alone (the one exception is time:
  `NewListing(request, now)`).
- Read `by accumulating` values only in the final constructor call.
- A response is not the server's entity; a list endpoint returns an object with the list and the
  total, never a bare array.
- A failure is its own type, carries values and no message; give every subtype of a sealed wire
  type a `@SerialName`.

## Read when

| When you are … | Read |
|---|---|
| starting a feature's wire types or deciding where they live | [shapes](references/shapes.md) |
| writing a request and its validated type, or validating an optional, list, free-text or ranged field | [requests](references/requests.md) |
| writing a partial update with keep/set/clear (`T?` or `Update<T>?`) and its JSON contract | [partial updates](references/partial-updates.md) |
| writing a response or a list/page response | [responses](references/responses.md) |
| writing a failure, a sealed failure, `@SerialName`, or touching `InvalidRequest` | [failures](references/failures.md) |
| testing validation or pinning a sealed failure's JSON | [tests](references/tests.md) |

Asset: [assets/Update.kt](assets/Update.kt) is the `Update.Value`/`Update.Clear` type and its
property serializer, copied into `api` for clearable fields.
