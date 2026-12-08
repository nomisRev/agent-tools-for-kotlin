---
name: compose-html-ssr
description: Render pages on the server with Compose HTML and hydrate islands in the browser (Kotlin/Wasm); modules, documents, island state, the browser bundle and browser checks.
---

# Compose HTML: server-rendered pages with hydrated islands

Verification scope: [evidence matrix](../../verification/EVIDENCE.md).

Written against: toolchain 0.14.0.

Also written against Kotlin 2.5.0-RC, `androidx.compose.runtime:runtime` 1.12.0,
`org.jetbrains.compose.html.eap:html-core-eap` 0.0.2+dev8 and `ktor-server-compose-html`
0.1.0-SNAPSHOT (`assets/ComposeDocumentContent.kt`, copied as a source file because it is not
published). Built, tested and observed in headless Chrome in the application Tally
(`examples/tally`), the first of its kind; the EAP's API may move.

This is the web frontend. It replaces `app/` and the `compose-*` skills of the Compose
Multiplatform app; the server side (`api`, the domain, PostgreSQL, tests) is unchanged.

```
api/      kmp/lib [jvm, wasmJs]   values and their rules, shared by the server and the islands
web/      kmp/lib [jvm, wasmJs]   the islands, their state and the one stylesheet
browser/  wasm-js/app             main(): one hydrateRoot per island
server/   jvm/app                 Ktor, the domain, PostgreSQL, the pages
```

## Rules

- A page is a document the server renders. Load its data before `respondComposeDocument`: a
  composable cannot suspend, and nothing is sent until the whole document is rendered, so a failure
  is still a status code.
- Only an island runs in the browser. It lives in `web`, takes its state as one parameter, and is
  called twice with the same markup: by the server inside `HydrationRoot`, by `browser`'s `main`
  inside `hydrateRoot`. Both name the same hydration id, a constant beside the island.
- The state crosses as text: the server gives `HydrationRoot` an encoder, the browser gives
  `hydrateRoot` the decoder. It is what the user's browser receives: never a secret, never more
  than the island shows.
- One stylesheet object in `web`, `StyleSheet(usePrefix = false)`, written into the head by the
  page and named by the islands; prefixed class names differ between server and browser.
- A page works without the bundle: links and forms are real. An island adds behaviour; it is not
  the only way to reach a function.
- The bundle is built by `scripts/bundle` into `server/resources/static/`, which is not committed.
  A running server keeps the bundle it started with.
- A server test asserts the markup and the serialised state. That an island hydrates is shown only
  by a browser check (`scripts/browser`).

## Read when

| When you are … | Read |
|---|---|
| creating `web`, `browser` or the server's Compose settings, or adding the libraries (copy [compose-html.module-template.yaml](assets/compose-html.module-template.yaml), [ComposeDocumentContent.kt](assets/ComposeDocumentContent.kt)) | [modules](references/modules.md) |
| writing a page, its route, an island, its state or styles (copy [Page.kt](assets/Page.kt)) | [pages-and-islands](references/pages-and-islands.md) |
| writing a form, a page that needs a sign-in, the session cookie or the cross-site check | [forms-and-sessions](references/forms-and-sessions.md) |
| building the bundle, running the application, testing a page or checking an island in a browser (copy [bundle](assets/bundle), [browser](assets/browser), [browser.mjs](assets/browser.mjs), [package.json](assets/package.json)) | [running-and-checking](references/running-and-checking.md) |
