---
name: compose-navigation
description: Wire Navigation 3 routes, entry-scoped presenters, the app graph and session lifetime in Compose Multiplatform.
---

# Navigation and the app graph

Verification scope: [evidence matrix](../../verification/EVIDENCE.md).

Written against: navigation3 1.2.0, lifecycle 2.11.0.

Navigation 3 (`org.jetbrains.androidx.navigation3:navigation3-ui` 1.2.0) with
`lifecycle-viewmodel-navigation3` 2.11.0. Compiled for JVM, Android and iOS; run on desktop and
on an Android emulator ([session](references/session.md) lists what was seen).

## Rules

- `Graph` is a plain class holding what lives as long as the app; no DI framework, no service
  locator, no `CompositionLocal` for dependencies.
- A route is a `@Serializable` value of a sealed interface that extends `NavKey`; register every
  route in the `SavedStateConfiguration`.
- The back stack is a list you own; navigating is editing it. Presenters and screens never see it.
- Never edit the back stack during composition; do it in a callback or a `LaunchedEffect`.
- An entry does three things: `present(...)`, the screen call, and navigation callbacks.
- The session is restoring, signed out (by the user or by the server) or signed in. `App` composes
  no screen while it is restoring; the navigation is one composable called for both other states.
- What outlives the process is in a `SessionStore`, a collaborator each entry point builds. It is
  read once and written in one place (`Session.save`); it never holds the access token.
- A signed-in session never sends a request without its access token.

## Read when

| When you are … | Read |
|---|---|
| adding a dependency, or building or closing the `Graph` and `Session` | [app-graph](references/app-graph.md) |
| adding a route or entry, navigating, or wiring `NavDisplay` | [routes-and-back-stack](references/routes-and-back-stack.md) |
| reacting to sign-in, sign-out or a session the server ended, or keeping a session across recreation, process death and restarts | [session](references/session.md) |
