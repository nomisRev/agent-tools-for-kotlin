# CI and release

Applies when setting up CI, building release artifacts, smoke-testing the packaged server, or shipping iOS or web.

## CI and release

1. Pin the toolchain wrapper and dependency catalog. Restore caches as an optimization, not as a
   substitute for a clean build. Check the affected modules and all targets the runner supports.
2. Run `tack test api` and `tack test server` with Docker; `tack test shared` only in an application with the
   Compose app. Use macOS runners for selected Apple targets. Keep full `build/tb` logs on failure; the wrapper's exit status gates the build.
3. Build release artifacts using the pinned toolchain's documented packaging tasks. Run the CLI
   help rather than guessing a task. The server's container image:
   [container-image](container-image.md). A debug APK or desktop hot-reload run is not a release check.
4. Smoke-test the packaged server against PostgreSQL, including configuration, migrations,
   readiness and SIGTERM. Run the packaged app against it on each shipped platform.
5. Document the artifact, deployment command, required secrets and rollback procedure. Keep
   provider setup, signing and store submission instructions with that application's release code.

For iOS, shared framework compilation still needs a host project, signing and device/simulator
launch. For web, verify library target support, engine behavior, CORS and browser navigation.
Do not claim either target works from a desktop test.

Consult the pinned [Kotlin Toolchain documentation](https://kotlin-toolchain.org/0.14/),
[Ktor deployment documentation](https://ktor.io/docs/server-deployment.html), and
[Flyway documentation](https://documentation.red-gate.com/fd) for the selected environment.
