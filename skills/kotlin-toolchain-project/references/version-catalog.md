# Version catalog

Applies when adding or changing a dependency version in libs.versions.toml. Kotlin Toolchain 0.14.0 (defaults Ktor 3.6.0, JDK 25; the project sets Kotlin 2.5.0-RC in `kotlin-2.5.module-template.yaml`); a module is addressed on the command line by its directory name.

```toml
# libs.versions.toml
[versions]
arrow = "2.3.0"
exposed = "1.6.0"
hikari = "7.1.0"
postgresql = "42.7.14"
flyway = "13.12.2"
testcontainers = "2.0.5"
testballoon = "1.2.0"
logback = "1.5.38"

[libraries]
arrow-core = { module = "io.arrow-kt:arrow-core", version.ref = "arrow" }
arrow-fx-coroutines = { module = "io.arrow-kt:arrow-fx-coroutines", version.ref = "arrow" }
suspendapp = { module = "io.arrow-kt:suspendapp", version.ref = "arrow" }
suspendapp-ktor = { module = "io.arrow-kt:suspendapp-ktor", version.ref = "arrow" }
exposed-jdbc = { module = "org.jetbrains.exposed:exposed-jdbc", version.ref = "exposed" }
exposed-kotlin-datetime = { module = "org.jetbrains.exposed:exposed-kotlin-datetime", version.ref = "exposed" }
exposed-migration-jdbc = { module = "org.jetbrains.exposed:exposed-migration-jdbc", version.ref = "exposed" }
hikari = { module = "com.zaxxer:HikariCP", version.ref = "hikari" }
postgresql = { module = "org.postgresql:postgresql", version.ref = "postgresql" }
flyway-core = { module = "org.flywaydb:flyway-core", version.ref = "flyway" }
flyway-postgresql = { module = "org.flywaydb:flyway-database-postgresql", version.ref = "flyway" }
testcontainers-postgresql = { module = "org.testcontainers:testcontainers-postgresql", version.ref = "testcontainers" }
logback-classic = { module = "ch.qos.logback:logback-classic", version.ref = "logback" }
testballoon-framework-core = { module = "de.infix.testBalloon:testBalloon-framework-core", version.ref = "testballoon" }
testballoon-compiler-plugin = { module = "de.infix.testBalloon:testBalloon-compiler-plugin", version.ref = "testballoon" }
```

These are the entries of Tally's catalog (`~/Developer/tally/libs.versions.toml`) that every
application has. Optional, added with what needs them:

```toml
# a typed API (spine-endpoints, spine-routes, spine-client)
spine = "0.12.2"
spine-api = { module = "dev.opensavvy.spine:api", version.ref = "spine" }
spine-server = { module = "dev.opensavvy.spine:server", version.ref = "spine" }
spine-server-arrow = { module = "dev.opensavvy.spine:server-arrow", version.ref = "spine" }
spine-client = { module = "dev.opensavvy.spine:client", version.ref = "spine" }
# a retry or a repeating job's Schedule
arrow-resilience = { module = "io.arrow-kt:arrow-resilience", version.ref = "arrow" }
```

The Compose app's libraries are in `compose-app-modules`; the web frontend's (`kotlin`,
`compose-runtime`, `compose-html-core`, …) in `compose-html-ssr`. Ktor and
kotlinx.serialization are not here: they come from the toolchain's `$ktor.*` and `$kotlin.*`
catalogs.

Never write a version in `module.yaml`. Testcontainers 2.x renamed its artifacts
(`testcontainers-postgresql`, not `postgresql`) and packages
(`org.testcontainers.postgresql.PostgreSQLContainer`).
