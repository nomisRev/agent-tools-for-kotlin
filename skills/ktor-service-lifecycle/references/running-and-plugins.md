# Running locally and plugins

Applies when running the server locally with Docker Compose or installing a Ktor plugin.

## Running locally

Copy [assets/compose.yaml](../assets/compose.yaml) to the project root (PostgreSQL 17 with the
database, user and password of `application-dev.yaml`). `<NAME>_ENV=dev` selects that
configuration; without it the server starts as production and needs its variables
([configuration](configuration.md)).

```
docker compose up -d --wait
CONDUIT_ENV=dev ./kotlin run -m server
curl localhost:8080/ready
```

Stop the server with Ctrl-C or SIGTERM; it shuts down in the order above. At start-up Ktor warns
"ShutdownHook is enabled, preWait delay may be ignored". It is harmless locally; a deployment that
relies on a pre-stop delay disables Ktor's own hook as described at
https://arrow-kt.io/learn/coroutines/suspendapp/ktor (not verified here).

## Plugins

Install plugins in `Application.app`, before `routing`. Verified: `ContentNegotiation` with
`json()` and `CallLogging` (`$ktor.server.callLogging`). Authentication needs no `install`
(`ktor-jwt-auth`). CORS, compression and metrics are not verified here; check the Ktor 3.6
documentation.
