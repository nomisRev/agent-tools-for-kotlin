# Production policy

Applies when preparing authentication for production or deciding what is out of scope.

## Production policy

Keep signing keys outside committed configuration (`application-prod.yaml` reads `$AUTH_SECRET`,
no default). The development secret is public: `env` refuses it in production with one `check`;
there is no validation pass over the settings. The hash cost is configuration (`passwords.iterations`); persist
algorithm/cost metadata so successful login can upgrade an old hash. Rate-limit authentication
attempts and test expiry, bad signatures and wrong issuer, not only missing/garbage tokens. Redact
raw request passwords, tokens and configuration secrets from logs and generated `toString()`
output.

A valid JWT alone cannot establish that the account or sign-in is still active: an access token
of a signed-out or revoked sign-in works until it expires, so keep its lifetime short. A password
change must revoke every sign-in of the user. Delete expired `refresh_tokens` rows with a
background job when their number matters. See `fullstack-delivery`.

## Not covered

Revoking an access token before it expires. An identity provider (OIDC discovery, JWK sets, OAuth
flows): tokens here are signed and verified by the application itself. Roles are sketched in
[protecting-routes](protecting-routes.md), not run.
