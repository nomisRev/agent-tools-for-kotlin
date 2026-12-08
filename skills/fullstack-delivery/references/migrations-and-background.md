# Migrations and background delivery

Applies when changing the schema of a deployed system, or adding work that must survive process failure.

## Migrations and background delivery

Apply additive schema changes before code requires them. For removals/renames, expand, backfill,
switch readers/writers, then contract after old deployments no longer depend on the old shape.
Test upgrades from the previous schema with representative data, not only an empty database.
Assess locks and backfill duration before production. Application rollback does not reverse a
migration; preserve compatibility or provide a reviewed recovery procedure and tested backup restore.

Use transactional outbox records for work that must survive process failure after commit.
Workers need idempotency, bounded retries (an Arrow `Schedule`) and observable failures; a
background coroutine alone
provides none of those durability guarantees (`structured-concurrency`).
