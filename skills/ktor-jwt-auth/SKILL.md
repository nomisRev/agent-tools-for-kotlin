---
name: ktor-jwt-auth
description: Issue and verify JWTs, protect typed routes with required, optional or role-checked principals, answer authentication failures and configure password hashing.
---

# JWT authentication

Verification scope: [evidence matrix](../../verification/EVIDENCE.md).

Written against: toolchain 0.14.0, spine 0.12.2.

Ktor 3.6 typed authentication schemes, behind `-opt-in=io.ktor.utils.io.ExperimentalKtorApi`
(set in `module.yaml`). A scheme is a value; there is no `install(Authentication)`. Dependency:
`$ktor.server.auth.jwt`, which brings `com.auth0.jwt`; the slice that adds sign-in adds it.
Cookie sessions for server-rendered pages are in `compose-html-ssr`.

## Rules

- A scheme is a value; the principal is the `Caller` (user id and sign-in id); put only ids in the token.
- An access token is short-lived and expires by the application's `Clock`. A sign-in is kept alive by
  a refresh token that is stored as its hash, replaced on every use and revoked as a family.
- `onUnauthorized` answers with `Unauthenticated`, which every protected endpoint declares last.
- The principal is passed to the use case as a parameter; use cases never read the call.
- Never hash or compare passwords inside `transact`; never serialize or print a `Password`.
- A use case raises the failure the endpoint declares (`WrongCredentials`, `WrongPassword`,
  `UserConflict`); no server-side twin of it.
- `Tokens(env.auth, clock)` and `PasswordHasher(env.passwords.iterations)` are built in
  `dependencies`; neither has a default or a method for tests.

## Read when

| When you are … | Read |
|---|---|
| defining `Tokens`, the scheme, issuing or verifying a token | [tokens](references/tokens.md) |
| protecting routes, a principal that may be anonymous, roles, or answering "not found" and "not allowed" | [protecting-routes](references/protecting-routes.md) |
| adding refresh, sign-out, a password change, or anything that reads or writes `refresh_tokens` | [refresh-tokens](references/refresh-tokens.md) |
| writing registration, login or the password hasher | [login-and-passwords](references/login-and-passwords.md) |
| preparing for production or asking what is not covered | [production-policy](references/production-policy.md) |
