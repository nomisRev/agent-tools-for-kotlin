# Verification evidence

This file scopes the claims in the skills. A skill link does not mean the whole skill was tested.
Historical "tested", "verified" and "measured" statements describe earlier experiments whose
application and recorded logs are not included here; treat them as historical until a row below
supplies evidence.
Do not turn a compile-only result into a runtime or cross-platform claim.

The latest executable run, host, commands and source fingerprints are in
[evidence.json](evidence.json). Run `verification/record-evidence` to refresh it, or
`verification/record-evidence --check` to compare inputs without running tests.
The fingerprint check detects changed recorded inputs, not every possible change to the environment.

| Claim | Executable evidence | Boundary |
|---|---|---|
| Dependency inspection distinguishes the iOS device and simulator artifacts and reads actual ABI overloads | [Native binary and resolution fixture](test-klib); [Gradle JAR provenance checks](test-gradle-inspection). A separate macOS run used Kotlin/Native 2.4.21 with Gradle 9.9.1/KGP 2.4.20 and Kotlin Toolchain 0.14. Both resolved the coroutines 1.11.0 simulator publication and printed the `Duration` and `Long` overloads of `delay`. | Artifact inspection only. The Gradle run had an unrelated transitive dependency missing from the offline cache. |
| Update omission/null/value preserves the existing JSON | [UpdateTest](probe/test/UpdateTest.kt) | JVM serialization only; actual client/server/persistence path belongs in the reference app |
| Duplicate submit is guarded; conflict/edit/retry uses one presenter | [PresenterTest](probe/test/PresenterTest.kt), extracted by [prepare](prepare) | Molecule + Turbine + minimal HTTP fixture; no screen, IME, rotation or Spine route |
| Cancellation and programming errors propagate; offline and malformed responses are classified | [CallsTest](probe/test/CallsTest.kt) | Named exception probes; no real platform-engine timeout/offline test |
| Injected PGSimpleDataSource shares Flyway/Exposed wiring; production Hikari path starts/releases | [DatabaseTest](probe/test/DatabaseTest.kt) | Real PostgreSQL; token/hasher collaborators are wiring-only; no production server drain |
| PresenterHost, Validation helpers and dependency assets compile | [probe module](probe/module.yaml) and its source symlinks | JVM only; host recreation/callback behavior is not runtime-tested |
| Explicit targets do not silently fall back in the tested layouts | [Toolchain fixtures](test-runner), [Gradle fixtures](test-gradle). Gavel `tack build api server -p iosSimulatorArm64` rejected the server (exit 2); `tack test api -p iosSimulatorArm64` passed 63. In an offline archive of `ktor-typed-http-experiment` at `3a1cb50` with Gradle 9.8.2, `tack build datetime -p jvm` passed, `tack test datetime -p jvm` reported 4 passed, and `-p iosSimulatorArm64` failed: no such task. | No iOS host UI or physical device. Gradle project and source-layout discovery is still conventional, not a resolved project model. |
| Test wrapper failure handling and exit codes | [test-runner](test-runner) | Deterministic CLI stand-in plus actual Kotlin fixture runs |
| Five-session cadence, same-session deduplication and checkpoint safety | [test-workflow](test-workflow) | Local counter/locking; following AGENTS.md still depends on the active agent |
| Skill discovery metadata and local links | [check-skills](check-skills) | Structure, not technical correctness |

## Coverage by skill

The rows above are deliberately narrow. For each skill, the remainder of its examples and claims
are historical or guidance unless a consuming application's evidence is linked here.

| Skill | Current scope |
|---|---|
| [android-cli](../skills/android-cli/SKILL.md) | Gavel lifecycle gate run on `amper-37` (API 37) on 2026-11-14, below: build, install, permission grant, launch, layout tree, screenshots, rotation, background, `am kill`, adb input. "Don't keep activities" through `settings put` had no effect on this image. |
| [api-requests-responses](../skills/api-requests-responses/SKILL.md) | UpdateTest: unchanged/clear/value serialization; other requests and validation are not covered. |
| [arrow-typed-errors](../skills/arrow-typed-errors/SKILL.md) | CallsTest: cancellation propagation; Validation helper compiles. No full Raise/SQL rollback regression yet. |
| [compose-app-modules](../skills/compose-app-modules/SKILL.md) | No dedicated executable evidence in this checkout; historical observations/guidance only. |
| [compose-html-ssr](../skills/compose-html-ssr/SKILL.md) | Written from Tally's working code; 2026-11-19 web bootstrap. Its assets are the files Tally runs (`bundle`, `browser`, `browser.mjs`, the template, the copied library file; `Page.kt` with the names changed). Forms, sessions and the cross-site check ([forms-and-sessions](../skills/compose-html-ssr/references/forms-and-sessions.md)) are written from Tally's slice 1 (2026-11-19 Tally accounts). A multi-field state and island-to-server calls are described from the library's examples, not built. |
| [compose-hot-reload-mcp](../skills/compose-hot-reload-mcp/SKILL.md) | No dedicated executable evidence in this checkout; historical observations/guidance only. |
| [compose-mvi-presenters](../skills/compose-mvi-presenters/SKILL.md) | PresenterTest: submit snapshot, duplicate guard and retry sequence. PresenterHost compiles only. |
| [compose-navigation](../skills/compose-navigation/SKILL.md) | No dedicated executable evidence in this checkout; historical observations/guidance only. |
| [compose-resources-layout](../skills/compose-resources-layout/SKILL.md) | No dedicated executable evidence in this checkout; historical observations/guidance only. |
| [compose-state-and-recomposition](../skills/compose-state-and-recomposition/SKILL.md) | No dedicated executable evidence in this checkout; historical observations/guidance only. |
| [compose-testing](../skills/compose-testing/SKILL.md) | PresenterTest: single Turbine collection and deferred responses. No Compose UI fixture. |
| [compose-ui-pitfalls](../skills/compose-ui-pitfalls/SKILL.md) | No dedicated executable evidence in this checkout; historical observations/guidance only. |
| [domain-use-cases](../skills/domain-use-cases/SKILL.md) | No dedicated executable evidence in this checkout; historical observations/guidance only. |
| [exposed-queries](../skills/exposed-queries/SKILL.md) | No dedicated executable evidence in this checkout; historical observations/guidance only. |
| [exposed-tables](../skills/exposed-tables/SKILL.md) | No dedicated executable evidence in this checkout; historical observations/guidance only. |
| [fullstack-delivery](../skills/fullstack-delivery/SKILL.md) | No dedicated executable evidence in this checkout; historical observations/guidance only. |
| [fullstack-kotlin-architecture](../skills/fullstack-kotlin-architecture/SKILL.md) | No dedicated executable evidence in this checkout; historical observations/guidance only. |
| [intellij-mcp](../skills/intellij-mcp/SKILL.md) | No dedicated executable evidence in this checkout; historical observations/guidance only. |
| [kotlin-toolchain-project](../skills/kotlin-toolchain-project/SKILL.md) | probe builds/runs on JVM with the pinned wrapper/catalog, on Kotlin 2.5.0-RC through the shared template. Other targets remain unverified. |
| [ktor-endpoint-tests](../skills/ktor-endpoint-tests/SKILL.md) | No dedicated executable evidence in this checkout; historical observations/guidance only. |
| [ktor-jwt-auth](../skills/ktor-jwt-auth/SKILL.md) | No dedicated executable evidence in this checkout; historical observations/guidance only. |
| [ktor-service-lifecycle](../skills/ktor-service-lifecycle/SKILL.md) | DatabaseTest: injected source and Hikari startup paths. No Ktor shutdown/drain test. |
| [postgres-migrations](../skills/postgres-migrations/SKILL.md) | DatabaseTest: V1 migration executes. No Exposed schema-drift or upgrade-from-previous-version test. |
| [postgres-testcontainers](../skills/postgres-testcontainers/SKILL.md) | DatabaseTest: real PostgreSQL with shared dependency factory. The asset Harness is not compiled here; Gavel's `server/test/Harness.kt` is the same code with Gavel's additions, run concurrently in 2026-11-20-concurrent-tests. |
| [spine-client](../skills/spine-client/SKILL.md) | No dedicated executable evidence in this checkout; historical observations/guidance only. |
| [spine-endpoints](../skills/spine-endpoints/SKILL.md) | Gavel's endpoint tree (`api/src/gavel/api/Api.kt`) with up to six failures, exercised by the server suites. The skill's query-parameter and paging text is still uncorrected; see FINDINGS.md. |
| [spine-routes](../skills/spine-routes/SKILL.md) | Gavel's endpoint suites exercise `routeWithRaise`, validation, transactions and error mapping. Header handling is Gavel's own helper, not Spine. |
| [structured-concurrency](../skills/structured-concurrency/SKILL.md) | No dedicated executable evidence in this checkout; historical observations/guidance only. |
| [testballoon-tests](../skills/testballoon-tests/SKILL.md) | probe suites and test-runner. Native/Android test execution remains historical. |
| [validated-values](../skills/validated-values/SKILL.md) | Validation helper compiles; no value-boundary/normalization tests in this fixture. |
| [workflow-review](../skills/workflow-review/SKILL.md) | test-workflow: threshold, deduplication, concurrent records, stale acknowledgements and invalid input. |
