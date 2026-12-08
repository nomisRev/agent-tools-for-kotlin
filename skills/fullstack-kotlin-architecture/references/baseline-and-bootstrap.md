# Compatibility baseline and bootstrap

Applies when checking versions or choosing iOS, browser or store targets.

## Compatibility baseline

Kotlin Toolchain 0.14.0 (Ktor 3.6.0, kotlinx.serialization 1.11.0, JDK 25) with Kotlin 2.5.0-RC
and its compiler flags from `kotlin-2.5.module-template.yaml`, Arrow 2.3.0, Spine 0.12.2, Exposed 1.6.0, Flyway 13.12.2, PostgreSQL 17 with driver 42.7.14,
Testcontainers 2.0.5, TestBalloon 1.2.0, Compose Multiplatform 1.12.1, Molecule 2.2.0, Navigation 3
1.2.0. These versions describe the earlier verification application. Current checks live in
`verification/`; its README lists their scope. Do not infer current cross-platform coverage from
historical "tested" notes. Re-run affected checks when versions or assets change.

## Bootstrap and shipping

A new application starts with `tack init` and the bootstrap sequence in
`kotlin-toolchain-project`. The assets name their example application `conduit`; the working code
the skills point at is Gavel's, in the harness. Delivery and operations are in
`fullstack-delivery`; resources and adaptive layouts are in `compose-resources-layout`.

The browser is a frontend of its own, not a target of the Compose app: `compose-html-ssr`.
An iOS entry project, device signing and store distribution depend on the product.
Choose the targets explicitly; compiling shared iOS code does not produce an installable iOS app.
Platform setup must be checked against the toolchain's current documentation and verified on the
chosen device. Android runtime checks remain distinct from desktop UI tests.
