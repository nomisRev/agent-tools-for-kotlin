# Configuration and security

Applies when loading deployment configuration, handling secrets, setting request limits or CORS, or evolving the wire format.

## Configuration and security

- Configuration is `application.yaml` (the same everywhere) merged with `application-dev.yaml` or
  `application-prod.yaml`, chosen by the application's `<NAME>_ENV` (Tally: `TALLY_ENV`; unset
  means prod; any other value fails the start). The production file names its variables without
  defaults (origin, database URL/user/password), so a missing one stops the start. Values are
  read as typed fields (`Url`, `Duration`, `Int`), so a malformed one fails the read; there is no
  validation pass. Never print `Env` or raw credential-bearing requests; a data class generates a
  revealing `toString()`, so classes with secrets override it. See `ktor-service-lifecycle`
  (configuration).
- Committed credentials are development-only and only in the dev file; production takes secrets
  from its environment/secret store, and an application with a signing key refuses the
  development one there with a single check. Use TLS at the deployment
  boundary; Android cleartext exceptions belong only to development configuration.
- Define request/body limits and authentication rate limits. Configure CORS only for an intended
  browser client; list allowed origins explicitly. Verify unauthorized/forbidden responses through
  the typed contract. Password/session policy belongs in `ktor-jwt-auth` and `compose-navigation`.
- Preserve the existing wire format. Contract evolution must work with already deployed clients;
  add compatibility tests when adding required fields, changing serialization or removing endpoints.
