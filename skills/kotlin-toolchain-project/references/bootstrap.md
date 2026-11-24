# Bootstrap an application

Applies when creating a new application with this harness, in a new or empty directory. Kotlin
Toolchain 0.14.0 (defaults Ktor 3.6.0, JDK 25; Kotlin 2.5.0-RC from
`kotlin-2.5.module-template.yaml`); a module is addressed on the command line by its directory name.

Done twice: Gavel (the Compose app, in the harness) and Tally (the web frontend,
`~/Developer/tally`, 2026-11-19, from an empty directory with the steps below).

## 1. Install

`tack init <directory> <name> [--web] [--link]`. `<name>` is the root package and the database
name. It lays down the Kotlin wrapper (`kotlin`), the Kotlin template, the agent roles, the
skills, an `AGENTS.md` for the application, `DECISIONS.md`, `compose.yaml`, an empty catalog, an empty
`project.yaml`, and a git repository when there is none (`tack fmt` lists files with git). `--web`
installs the web frontend's scripts and template instead of the desktop and Android ones
(`compose-html-ssr`). `--link` links skills and roles to the harness, so a correction lands there.
Run it again after the harness changed: tools are replaced, the application's own files are kept.

## 2. Modules and catalog

- `project.yaml`: every module, sorted; a listed directory without a `module.yaml` fails every
  build, so create the module files before the first `tack build`.
- `libs.versions.toml`: copy the entries the modules name from the harness's catalog; no version
  in a `module.yaml`.
- `api` and `server`: `modules.md`. The Compose app: `compose-app-modules`. The web frontend:
  `compose-html-ssr` (references/modules.md). Choose only the targets the product needs; `api`
  has the platforms of everything that depends on it.

## 3. The server's frame

Copy the assets, replacing `conduit` by the name in packages and imports:

| Asset | To |
|---|---|
| `validated-values/assets/Validation.kt` | `api/src/<name>/api/` (it needs `arrow-core`) |
| `exposed-tables/assets/Database.kt`, `Persistence.kt` | `server/src/<name>/persistence/` |
| `testballoon-tests/assets/TestReport.kt` | `<module>/test/` of every module with tests; set its `module` and `ownPackage` |
| `ktor-service-lifecycle/assets/Dependencies.kt` | `server/src/<name>/env/` |
| `postgres-testcontainers/assets/Harness.kt` | `server/test/` |

`Dependencies.kt` is what a new application has: `Dependencies(persistence, clock)`,
`dependencies(env)` and `dependencies(env, dataSource)`. A slice adds the collaborator it needs
(`hasher`, `tokens`, a session storage) as a property built there from its settings.
`Harness.kt` is written for an application with users and tokens: one without sign-in yet deletes
those lines (the `auth` and `passwords` settings of the test `Env`, `Tokens` and `hasher` in the
per-test `Dependencies(...)`, the `Conduit` members beyond the anonymous client) and adds them
back with its sign-in slice. Write `Env`, `env(environment)` and the three `application*.yaml`
from `ktor-service-lifecycle/references/configuration.md` (typed fields, no validation pass), and
`Main.kt` with `/health` and `/ready` from `references/app-shape.md`; the environment variable is
`<NAME>_ENV`, as `scripts/project.env` says.

The frame holds only what the application uses on its first day. A helper, a retry schedule or a
dependency for a later feature is written by the slice that needs it.

A module with a `test/` directory and no test fails `tack test` ("none ran"): give `api` its first
test with the values' rules.

## 4. Prove the frame before the product

`tack build all`, `tack test all` (a health test and a configuration test are the first two suites),
`tack fmt check`, then `tack stack up` and one observed request. For the web frontend also one
page with one island and `scripts/browser`. Commit that as the first commit; features come as
slices (`slice-delegation`).

`verification/` stays with the harness and checks its assets and tools; it is not an application
starter. Do not label an unrun snippet as verified.
