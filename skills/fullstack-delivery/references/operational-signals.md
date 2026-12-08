# Operational signals

Applies when adding health checks, logging, metrics, alerts, or shutdown and failure tests.

## Operational signals

- Separate process liveness from readiness. Liveness must not fail just because PostgreSQL is
  unavailable; readiness checks required dependencies with bounded timeouts.
- Give requests correlation IDs and structured logs. Redact authorization headers, passwords,
  tokens and sensitive payloads. Classify expected failures separately from unexpected exceptions.
- Measure request rate/latency/errors and connection-pool saturation; add traces at external
  boundaries where they help diagnose latency. Define who receives an actionable alert.
- Test unavailable database, failed migration and graceful shutdown with an in-flight request.
  Confirm server drain and background-job shutdown happen before pools close.
