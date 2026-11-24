---
name: fullstack-delivery
description: Prepare a Kotlin full-stack application for CI, release and operation, including configuration, the container image, migrations, health and observability.
---

# Delivery and operation

Verification scope: [evidence matrix](../../verification/EVIDENCE.md).

Use after the first vertical slice works. Deployment provider, app targets and distribution are
product choices; select them before writing provider-specific configuration. This is a delivery
workflow, not a pre-verified hosting template.

## Rules

- Never print `Env` or raw credential-bearing requests; keep committed credentials development-only.
- Preserve the existing wire format; deployed clients must keep working.
- A debug APK or desktop hot-reload run is not a release check; do not claim iOS or web from a desktop test.
- Apply additive schema changes first; application rollback does not reverse a migration.
- Liveness must not fail just because PostgreSQL is unavailable; readiness checks required dependencies.

## Read when

| When you are … | Read |
|---|---|
| loading configuration, handling secrets, limits, CORS or wire compatibility | [configuration-and-security](references/configuration-and-security.md) |
| setting up CI, release artifacts or smoke tests, or shipping iOS or web | [ci-and-release](references/ci-and-release.md) |
| building or publishing the server's container image | [container-image](references/container-image.md) |
| changing the schema for a deployed system, or adding an outbox or background worker | [migrations-and-background](references/migrations-and-background.md) |
| adding health checks, logging, metrics, alerts or shutdown tests | [operational-signals](references/operational-signals.md) |
