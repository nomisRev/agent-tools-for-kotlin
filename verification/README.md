# Harness verification

This isolated JVM project checks copyable assets and the presenter example apart from the
reference application. It uses the root Kotlin wrapper and test runner. Docker is
required for `DatabaseTest`; the PostgreSQL image may be pulled on its first run.

[EVIDENCE.md](EVIDENCE.md) maps each claim to its test and records remaining device gaps.
`verification/record-evidence` prepares and runs the checks, then records source hashes
and results in `evidence.json`; `--check` only detects stale recorded inputs.

From the repository root:

```sh
verification/check-skills
verification/test-runner
verification/test-tools
verification/test-ide
verification/test-gradle
verification/test-gradle-inspection  # GRADLE=/path/to/gradle when absent from PATH
verification/test-gradle-plugin      # the same GRADLE; offline it must be the version of gradle-plugin's wrapper
verification/test-workflow
verification/test-workflow-metrics
verification/test-install
verification/prepare
(cd verification && tack test probe)
# Focused runs:
verification/test-klib  # macOS, KLIB=/path/to/bin/klib and GRADLE=/path/to/gradle
(cd verification && tack test probe UpdateTest)
(cd verification && tack test probe PresenterTest)
(cd verification && tack test probe DatabaseTest)
```

`prepare` extracts the sign-up presenter from its skill into `probe/src/SignUpExample.kt` so
the tested state machine does not drift into a second maintained implementation. Run it after
editing that example. Source symlinks compile the actual Update serializer, dependency factory,
validation helpers, presenter host and call-error classifier assets.

Coverage:

- Unchanged/clear/value JSON round trips, including callers that enable default encoding and
  rejection of the wrong JSON shape. The wire format is omission / null / plain value.
- One Molecule presenter collection under Turbine: conflict, edit, retry, duplicate submit while
  a response is held, and a submit snapshot overriding an earlier field event.
- Known call-error classification, cancellation propagation and programming-error propagation.
- Real PostgreSQL/Flyway/Exposed using an injected `PGSimpleDataSource`, source precedence over
  configuration, borrowed-source usability after scope release, and the Hikari production path.
- Wrapper exit codes and diagnostics, discovery metadata, and local Markdown links.
- `scripts/install` for both frontends into temporary directories: the tools each gets, an
  `AGENTS.md` without template markers, a second run that keeps the application's files, linked
  skills, refusals; and `tack stack` running an application's `scripts/stack.d/<command>`.

Limits: this is not the earlier Conduit application or an end-to-end product. The dependency
fixture has minimal settings and wiring-only token/hasher collaborators; it does not verify JWTs
or hashing. The presenter uses a small HTTP fixture adapter, not the full Spine endpoint tree.
The presenter host compiles here; Android rotation, UI buffer restoration, device networking,
iOS, deployment and release packaging still require the consuming application's checks.
Historical "tested" notes in skills refer to earlier experiments unless covered here.

Full run output is `verification/build/tb/probe.log`. Build/generated output is excluded locally
by `verification/.gitignore`; refresh the extracted source before committing harness changes.
