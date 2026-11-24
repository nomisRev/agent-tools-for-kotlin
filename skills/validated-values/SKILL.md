---
name: validated-values
description: Define shared typed values and accumulated validation rules, including normalization and secret handling.
---

# Validated values

Verification scope: [evidence matrix](../../verification/EVIDENCE.md).

Written against: arrow 2.3.0.

A value with a rule can only be built through its rule. The rule is written once, in the `api`
module, and runs in the app's form and in the server's route.

Setup: copy [assets/Validation.kt](assets/Validation.kt) into the `api` module's root package and
change the package. The module needs `-opt-in=arrow.core.raise.ExperimentalRaiseAccumulateApi`
(see `kotlin-toolchain-project`). Import `arrow.core.raise.context.Raise`.

## Rules

- Ids, server-generated values and tokens keep a public constructor; a value with a rule has a private constructor and is built only through `invoke` inside `validate("name") { }` with `context(_: Raise<InvalidField>)`.
- No `fromString`, no `Result`-returning factory, no `init { require(...) }`.
- Normalise (trim, lower-case) before the rules; do not normalise a password or free-form body.
- A secret is not `@Serializable`, has a private property and a `toString` that hides it.
- Serialization does not validate: a typed value is trustworthy in a response, never in a request.

## Read when

| When you are … | Read |
|---|---|
| defining an id, a server-generated value, or a value with a rule such as a username or email | [values](references/values.md) |
| adding or changing a rule such as `notBlank` or `maxSize` | [validation-rules](references/validation-rules.md) |
| defining a password or other secret, deciding what a request may carry, or using a value in `recover` or `stored` | [secrets-and-serialization](references/secrets-and-serialization.md) |
| testing a value's rules | [tests](references/tests.md) |

Asset: [assets/Validation.kt](assets/Validation.kt) is `validate`, `validateRequest`,
`InvalidField`, `InvalidRequest` and the rules `notBlank`, `minSize`, `maxSize`, to copy into `api`.
