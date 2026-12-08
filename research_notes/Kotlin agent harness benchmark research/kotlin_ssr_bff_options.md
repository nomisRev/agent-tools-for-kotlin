# Kotlin SSR / BFF options with Ktor, with attention to Compose-based HTML rendering (as of 2026-12-01)

Reading note: "Confirmed" = stated by a primary source I fetched. "Local" = read from the reader's own
repository (`/Users/simonvergauwen/Developer/tack`), which is first-hand evidence but not public.
Search-result summaries that I could not open in full are marked "(snippet)". The JetBrains blog returns
HTTP 403 to direct fetches; the August 2026 post was read through a text proxy and a third-party summary.
GitHub API access to the JetBrains org was blocked (SAML), so PRs were read as web pages, one by one.

## 1. What "HTML Compose EAP" is, and what JetBrains announced or released in 2026

### Takeaway
"HTML Compose EAP" is a real thing: the **Compose HTML EAP**, a new `html-core-eap` module in
JetBrains/compose-multiplatform (artifact `org.jetbrains.compose.html.eap:html-core-eap`, dev builds such
as `0.0.2+dev8`) that renders Compose HTML to a string or stream on JVM/JS/Wasm and hydrates islands in the
browser. It was preceded by an explicitly non-committal blog post (14 Aug 2026) and landed as merged PRs in
Sep-Oct 2026; it has no release notes, no announced stable date, and its Ktor integration
(`ktor-server-compose-html`) is unpublished.

### Cited Findings
- 14 Aug 2026, Kotlin blog, "Exploring Compose HTML for Server Side Rendering" (author listed: Frederik Pietzko). Proposes a JVM target for Compose HTML with `renderToString` / `renderToBytes` that run one composition and serialise the tree, without browser or DOM. Expected limits: single render pass, no recomposition or effects, event listeners accepted but inert. — [JetBrains blog](https://blog.jetbrains.com/kotlin/2026/08/exploring-compose-html-for-server-side-rendering/) (read via proxy; corroborated by [Plushcap summary](https://www.plushcap.com/content/jetbrains/blog/jetbrains-exploring-compose-html-for-server-side-rendering-the-jetbrains-blog))
- The same post disclaims commitment: it "represents an exploration instead of an official commitment"; the API sketches are "illustrative sketches, not planned APIs, not a roadmap". No EAP, artifact or date is announced in it. — [JetBrains blog](https://blog.jetbrains.com/kotlin/2026/08/exploring-compose-html-for-server-side-rendering/)
- The post states the goal is not a batteries-included framework: Compose HTML should "stay small and let frameworks build the integration points on top". Ktor (`composable(path) { }`) and Spring (`@ComposePage`, `@ComposeAction`) integrations are shown only as hypothetical sketches; the Spring team is said to be interested once a JVM target exists. Hydration and client/server state sync are listed as open questions. Feedback channel: `#compose-ssr` on the Kotlinlang Slack. — [JetBrains blog](https://blog.jetbrains.com/kotlin/2026/08/exploring-compose-html-for-server-side-rendering/)
- Sep 2026: PR #5705 added HTML string rendering to "the shared Compose HTML EAP core" so content renders on JVM without a DOM, with an example page (snippet; PR not opened). — [search result for compose-multiplatform PRs](https://github.com/JetBrains/compose-multiplatform/pull/5731)
- Sep 2026: PR #5731 made fast validation the default for string rendering and hydration; strict validation is opt-in with `COMPOSE_HTML_VALIDATE_STRICTLY=true` (snippet). — [PR #5731](https://github.com/JetBrains/compose-multiplatform/pull/5731)
- 30 Sep 2026 (merged to `master`): PR #5737 "Compose HTML EAP: Support multiple hydration roots for island hydration" (fixes CMP-10871). `HydrationRoot` takes an optional `hydrationId`; `hydrateRoot` uses it to find the matching root and state element; duplicate IDs are rejected; "Hydration fails before deserializing state or changing the DOM when a named pair is missing or duplicated." Tested on JVM, JS and Wasm; adds `:html-eap-hydration-islands-example`. — [PR #5737](https://github.com/JetBrains/compose-multiplatform/pull/5737)
- 5 Oct 2026 (merged): PR #5739 "Add streaming SSR to Compose HTML EAP" (CMP-10877) adds `composeHtmlToStream` and `renderHydratedDocumentToStream`, "emitted incrementally while composables execute, producing the same output as the existing string renderers"; JVM overloads take a `Writer` (not flushed or closed by the library); elements needing content validation are buffered. Module `html-core-eap` in the `html` directory, built only with `-Pcompose.html.eap.enabled=true`. Release notes: "N/A". — [PR #5739](https://github.com/JetBrains/compose-multiplatform/pull/5739)
- 8 Oct 2026 (merged): PR #5747 makes a single-pass composer the default for string, streaming and hydrated-document rendering on JVM, JS and Wasm ("It avoids creating a slot table and recomposer for content rendered only once"). Stated limits: "Custom Compose nodes, composition-context capture and recomposition are unsupported"; movable content only in a limited form. Release notes: "N/A". — [PR #5747](https://github.com/JetBrains/compose-multiplatform/pull/5747)
- 22 Oct 2026: PR #5756 "Optimize Compose HTML EAP SSR rendering" (caching static composition locals, faster escaping) (snippet). — [PR #5756](https://github.com/JetBrains/compose-multiplatform/pull/5756)
- The repository's `html/` directory on `master` contains an `eap` directory next to `core`, `svg`, `kotlinx-browser-common-subset` and `internal-html-core-runtime`; its README covers only Selenium test prerequisites and says nothing about the EAP. — [compose-multiplatform/html](https://github.com/JetBrains/compose-multiplatform/tree/master/html)
- Local: the reader's `compose-html-ssr` skill is written against exactly this EAP: `org.jetbrains.compose.html.eap:html-core-eap` `0.0.2+dev8`, `org.jetbrains.compose.html:kotlinx-browser-common-subset` `0.0.1+dev2`, `androidx.compose.runtime:runtime` 1.12.0, Kotlin 2.5.0-RC, resolved from JetBrains' dev repository `https://packages.jetbrains.team/maven/p/cmp/dev`. — [skills/compose-html-ssr/references/modules.md](/Users/simonvergauwen/Developer/tack/skills/compose-html-ssr/references/modules.md)
- Local: the Ktor side is `ktor-server-compose-html` 0.1.0-SNAPSHOT (`respondComposeDocument`, `composeDocument`, built on `renderHydratedDocumentToStream`), which "is not published"; the harness copies one source file from a local checkout `~/Developer/ktor-compose-html` dated 2026-11-17. — [skills/compose-html-ssr/assets/ComposeDocumentContent.kt](/Users/simonvergauwen/Developer/tack/skills/compose-html-ssr/assets/ComposeDocumentContent.kt), [examples/tally/DECISIONS.md](/Users/simonvergauwen/Developer/tack/examples/tally/DECISIONS.md)
- No public trace of `ktor-server-compose-html` or `respondComposeDocument` was found by web search; Ktor's documented HTML path remains kotlinx.html (`respondHtml`). — [Ktor HTML DSL docs](https://ktor.io/docs/server-html-dsl.html)
- Ktor releases in 2026: 3.4.0 on 23 Jan 2026 (`ktor-server-routing-openapi`, `respondHtmlFragment()` for partial HTML such as HTMX, SSE cleanup); 3.5.0 (OpenAPI work; date not retrieved); 3.6.0 on 18 Sep 2026 ("a release full of new experimental features": typed authentication incl. OpenID Connect, HTTP/3 on Netty, `ktor-client-engine-defaults`). None announces a Compose HTML integration. — [Ktor 3.4.0 what's new](https://ktor.io/docs/whats-new-340.html), [Ktor 3.6.0 post](https://blog.jetbrains.com/ktor/2026/09/18/ktor-3-6-0-is-now-available/) (snippet; page returned 403), [alternativeto summary of 3.6.0](https://alternativeto.net/news/2026/9/ktor-3-6-0-adds-typed-auth-and-experimental-http-3-support/)
- Compose Multiplatform "what's new" for 1.13 (page shows 1.13.0-rc01 / beta01, dated 27 Nov 2026) has web items (WebGL interop, browser window insets, font fallback, stabilised `ComposeViewport` configuration) and no mention of Compose HTML or SSR. — [What's new in CMP 1.13](https://kotlinlang.org/docs/multiplatform/whats-new-compose-113.html)

### Inferences
- The reader's phrase "SSR BFF with HTML Compose EAP" almost certainly means: Ktor (JVM) renders pages with the Compose HTML EAP (`html-core-eap`) through the unpublished `ktor-server-compose-html`, plus Kotlin/Wasm islands hydrated in the browser. Their own skill and the Tally example already do exactly this; it is not a guess about an unknown product.
- Status is best described as "pre-alpha EAP on a dev repository": version `0.0.x+devN`, PR release notes "N/A", behind a Gradle flag in the source repo, not in any Compose Multiplatform release notes, and the only public narrative is a post that disclaims commitment. The API moved in every one of five PRs within six weeks (validation default, hydration IDs, streaming, composer), so breaking changes are likely.
- The PR author (Clemens Koprolin) merges to `master` with review by a JetBrains Compose web engineer (Oleksandr Karpovich); his employer was not stated on the pages read. The work looks staffed, but small.
- The existence of a `ktor-compose-html` project that the reader can check out but that web search cannot find suggests it is private or very new; public availability is unknown.

### Gaps
- KotlinConf 2026 (keynote recap of May 2026 and talk list) was found but not opened; whether Compose HTML SSR was mentioned on stage is unverified. The timing (blog in August, PRs from September) suggests it came after the conference.
- PRs after 22 Oct 2026, the EAP's current version, and any README/sample under `html/eap` were not retrieved (GitHub API blocked by SAML for this token).
- No Ktor 2026 roadmap post and no Ktor 4.0 announcement were found.
- Whether and when `html-core-eap` will be published to Maven Central, or merged into `org.jetbrains.compose.html:html-core`, is not stated anywhere I read.

## 2. Status of Compose HTML (`org.jetbrains.compose.html`) itself

### Takeaway
The released Compose HTML library is still JS-only and browser-only, shipped with Compose Multiplatform versions; JVM rendering, streaming and hydration exist only in the separate EAP module described above.

### Cited Findings
- The August 2026 post describes released Compose HTML as JS-only, compiled with Kotlin/JS, building single-page apps on the Compose runtime, and older than Compose for Web; "there's no way of doing SSR yet" (snippet wording). It does not state a maintenance status. — [JetBrains blog](https://blog.jetbrains.com/kotlin/2026/08/exploring-compose-html-for-server-side-rendering/)
- Artifacts continue to be published per Compose Multiplatform release, e.g. `org.jetbrains.compose.html:internal-html-core-runtime` 1.11.0 (snippet). — [klibs.io](https://klibs.io/package/org.jetbrains.compose.html/internal-html-core-runtime/1.11.0)
- The EAP supports: render to string, render to stream (`composeHtmlToStream`), a full hydrated document (`renderHydratedDocumentToStream`), named island roots (`HydrationRoot` / `hydrateRoot`), on JVM, JS and Wasm. — [PR #5739](https://github.com/JetBrains/compose-multiplatform/pull/5739), [PR #5737](https://github.com/JetBrains/compose-multiplatform/pull/5737), [PR #5747](https://github.com/JetBrains/compose-multiplatform/pull/5747)
- Local, observed behaviour of the EAP: the server writes an island as `<div data-compose-hydration-root="<id>">` followed by `<script data-compose-hydration-state="escaped-text-v1" data-compose-hydration-for="<id>" type="text/plain">`; the browser decodes the state and composes onto the existing nodes without replacing them (checked in headless Chrome by marking a node before hydration). State encoding is the application's (an encoder/decoder pair). — [pages-and-islands.md](/Users/simonvergauwen/Developer/tack/skills/compose-html-ssr/references/pages-and-islands.md), [running-and-checking.md](/Users/simonvergauwen/Developer/tack/skills/compose-html-ssr/references/running-and-checking.md)
- Local: the renderer escapes text and attribute values (tested with `"><b>x` echoed into a 422 page). — [forms-and-sessions.md](/Users/simonvergauwen/Developer/tack/skills/compose-html-ssr/references/forms-and-sessions.md)

### Inferences
- Compose HTML is "maintained, low profile": not deprecated, but its only 2026 investment visible to me is the EAP. The EAP gives true node-preserving hydration with islands, which Kilua (content replacement) does not.
- A composable cannot suspend and server rendering is single-pass, so all data must be loaded before rendering; there is no Suspense-like async streaming of late data, only incremental writing of an already-determined tree.

### Gaps
- No official documentation page for the EAP was found; the API surface is known here only from PR descriptions and the reader's own code.

## 3. Compose Multiplatform for web (Wasm, canvas) in 2026

### Takeaway
Compose Multiplatform for web has been Beta since 1.9.0 (Sep 2025) and I found no 2026 source declaring it Stable; it renders to a canvas, has initial accessibility support, and no SSR or SEO story, which is the main reason to choose HTML rendering for a content site like Conduit.

### Cited Findings
- "Compose Multiplatform for web, powered by Wasm, is now in Beta" with 1.9.0; the release added HTML interop (`WebElementView()`), and initial accessibility support enabled by default. — [CMP 1.9.0 post](https://blog.jetbrains.com/kotlin/2025/09/compose-multiplatform-1-9-0-compose-for-web-beta/), [What's new 1.9.0](https://kotlinlang.org/docs/multiplatform/whats-new-compose-190.html)
- 1.11.0 (May 2026) reworked touch processing because "scrolling performance on the web has been lagging behind that of native UIs" (snippet). — [CMP 1.11.0 post](https://blog.jetbrains.com/kotlin/2026/05/compose-multiplatform-1-11-0)
- 1.12: web downloads Noto font subsets on demand for unresolved characters (snippet). — [What's new 1.12](https://kotlinlang.org/docs/multiplatform/whats-new-compose-112.html)
- 1.13 (RC/beta, page dated 27 Nov 2026): stabilises `ComposeViewportConfiguration` and the web resource `preload` API; adds experimental WebGL interop and browser window insets. No statement that the web target is Stable; no accessibility, SEO or SSR items. — [What's new 1.13](https://kotlinlang.org/docs/multiplatform/whats-new-compose-113.html)
- JetBrains on SEO (May 2025): a backing DOM "would allow for some SEO support too. SEO can be further improved by pre-rendering the content as DOM on the server side, but we haven't investigated this yet." (snippet) — [Present and future of Kotlin for web](https://blog.jetbrains.com/kotlin/2025/05/present-and-future-kotlin-for-web/)
- A Kotlin Slack thread titled "SEO with Compose for Web WASM: what are we realistically supposed to do" exists (2026 per search result; content not opened). — [Kotlin Slack archive](https://slack-chats.kotlinlang.org/t/33166610/seo-with-compose-for-web-wasm-what-are-we-realistically-supp)

### Inferences
- For the RealWorld experiment, Compose Multiplatform web is the cheapest fourth target (the Android/iOS/desktop UI is reused) but would not behave like a web page: no real links/forms, no server-rendered content, text not in the DOM. It would also be untestable with DOM-selector e2e suites such as RealWorld's. SSR HTML is the option that makes the web client a distinct, web-native deliverable, at the cost of a second UI codebase.
- Since the mobile/desktop apps already exercise Compose Multiplatform, an SSR web front end adds coverage the benchmark would otherwise not have (HTML, forms, sessions, CSRF, browser checks).

### Gaps
- Whether a later 2026 release (1.12/1.13 final) moved web to Stable was not confirmed; search summaries for conference decks were garbled.
- Current quality of web accessibility (screen readers) in 1.12/1.13 not verified.

## 4. Alternatives for Kotlin SSR

### Takeaway
The only alternative that is both first-party and non-experimental is kotlinx.html with Ktor (`respondHtml`, `respondHtmlFragment`), optionally with HTMX (Ktor's HTMX modules are still `@ExperimentalKtorApi`). Among Compose-style frameworks, Kilua and Summon have SSR; Kobweb has only static export.

### Cited Findings
- kotlinx.html in Ktor: documented HTML DSL (`respondHtml`), and since 3.4.0 `respondHtmlFragment()` "useful when generating markup that does not require a full `<html>` document, such as dynamic UI updates with tools like HTMX". — [Ktor HTML DSL](https://ktor.io/docs/server-html-dsl.html), [Ktor 3.4.0 what's new](https://ktor.io/docs/whats-new-340.html)
- Ktor HTMX: introduced in 3.2.0 (June 2025) as three modules: `ktor-htmx` (constants), `ktor-htmx-html` (`attributes.hx { }` for kotlinx.html), `ktor-server-htmx` (`hx` routing by HTMX headers). All APIs are `@ExperimentalKtorApi`; a 3.4.1 patch fixed KTOR-9329 ("on" attributes extension not working). — [Ktor HTMX integration docs](https://ktor.io/docs/htmx-integration.html), [Ktor 3.2.0 post](https://blog.jetbrains.com/kotlin/2025/06/ktor-3-2-0-is-now-available/)
- Kobweb: "a batteries-included framework built on top of Compose HTML"; "doesn't offer SSR" but supports static site export/prerendering for SEO (as characterised by JetBrains, Aug 2026). A third-party repo `kobweb-ssr-experiment` documents an SSR research log. — [JetBrains blog](https://blog.jetbrains.com/kotlin/2026/08/exploring-compose-html-for-server-side-rendering/), [youndie/kobweb-ssr-experiment](https://github.com/youndie/kobweb-ssr-experiment)
- Kilua: "Composable web framework for Kotlin/Wasm and Kotlin/JS", built on the Compose runtime (not Compose HTML); claims to be the first Kotlin/Wasm and Kotlin/JS framework with true SSR; SSR works by running the same application code in Node.js; "hydration" is done "in a simple way (by replacing the rendered content)"; SSR server integrations exist for Ktor, Spring Boot, Jooby and others. Versions are 0.0.x (0.0.27 seen; date not confirmed). — [rjaros/kilua](https://github.com/rjaros/kilua), [kilua-ssr-server-jooby on mvnrepository](https://mvnrepository.com/artifact/dev.kilua/kilua-ssr-server-jooby)
- Summon: Kotlin Multiplatform frontend library for "standalone websites or frontends with your favorite JVM backend framework"; SSR via HTML generation plus hydration; latest release 0.7.0.4 dated 18 Jul 2026; docs say the previous `HydrationManager` mechanism is deprecated. Single maintainer (codeyousef). — [codeyousef/summon](https://github.com/codeyousef/summon), [Summon SSR guide](https://summon.yousef.codes/docs/ssr-guide)
- JetBrains says it is talking to the maintainers of Kobweb, Kilua and Summon about the Compose HTML SSR work. — [JetBrains blog](https://blog.jetbrains.com/kotlin/2026/08/exploring-compose-html-for-server-side-rendering/)
- Jake Wharton's "Compose & kotlinx.html" shows a related pattern (kotlinx.html on the server via `call.respondHtml`, Compose in the browser) and mentions efforts toward isomorphic rendering (snippet; date not checked). — [jakewharton.com](https://jakewharton.com/compose-and-kotlinx-html/)

### Comparison (synthesis of the findings above; the last two rows are from background knowledge, not checked in 2026 sources)

| Option | Maturity (Dec 2026) | Server render | Client interactivity / hydration | Main risk |
|---|---|---|---|---|
| Compose HTML EAP + `ktor-server-compose-html` | EAP `0.0.x+dev`, dev repo; Ktor glue unpublished | JVM string/stream, single pass | Wasm/JS islands, node-preserving hydration by id | API churn, no docs, 2.5 MB Wasm bundle, not publicly reproducible |
| kotlinx.html + Ktor (+ HTMX) | Stable DSL; HTMX modules experimental | JVM, streaming builder | None (HTMX swaps server fragments; JS only if hand-written) | Less "Kotlin on the client"; HTMX is a JS dependency |
| Kilua | 0.0.x, one maintainer | Node.js process running the same app | Replaces rendered content (not true hydration) | Needs Node sidecar; early stage |
| Summon | 0.7.x, one maintainer | JVM | Hydration (mechanism recently changed) | Small community, churn |
| Kobweb | Established for Compose HTML sites | Static export only | Full client app after load | No per-request SSR; Gradle-plugin centric |
| Templating engines (Thymeleaf, JTE/KTE, Pebble, FreeMarker via Ktor plugins) | Mature | JVM | None | Not type-safe Kotlin components (the motivation given by JetBrains for Compose HTML SSR) |
| kotlin-wrappers React SSR, KVision, Fritz2 | Not researched | — | — | — |

### Inferences
- If the experiment's question is "can agents deliver a correct SSR BFF", kotlinx.html + Ktor is the low-variance baseline: every piece is published, documented and in model training data. Compose HTML EAP measures something different: whether agents can work from a skill against an API that is absent from training data and may change between runs.
- Kilua's Node-based SSR does not fit a "Ktor JVM BFF" architecture cleanly; Kobweb's and Kilua's Gradle-plugin setups are unlikely to work under the Kotlin Toolchain without effort.

### Gaps
- Not researched within the call budget: kotlin-wrappers React SSR, KVision (which had SSR via a Node sidecar in earlier years), Fritz2, and current release dates of JTE/KTE, Thymeleaf, Pebble. Kilua's and Kobweb's latest 2026 release numbers and dates were not confirmed.

## 5. BFF pattern specifics with Ktor

### Takeaway
Ktor 3.6.0 covers the BFF plumbing with first-party plugins (sessions, typed session auth, CSRF, SSE, OpenAPI routing metadata), but the typed auth API and HTMX modules are experimental; the reader's Tally example already settled a concrete, tested design for cookies, CSRF and Post/Redirect/Get.

### Cited Findings
- Ktor 3.6.0 (Sep 2026) adds typed authentication (with OpenID Connect support) as an experimental feature. — [Ktor 3.6.0 summary](https://alternativeto.net/news/2026/9/ktor-3-6-0-adds-typed-auth-and-experimental-http-3-support/)
- Ktor 3.4.0 added `ktor-server-routing-openapi` to attach OpenAPI metadata to routes, usable standalone or with the OpenAPI compiler plugin that generates those calls; OpenAPI generation had been in preview since 3.3.0. 3.6.0 added OpenAPI tag descriptions. — [Ktor 3.4.0 what's new](https://ktor.io/docs/whats-new-340.html), [Ktor roadmap Sep 2025](https://blog.jetbrains.com/kotlin/2025/09/ktor-roadmap-2025/)
- Ktor 3.4.0 fixed SSE cleanup and added HTML fragments for HTMX-style partial updates. — [cekrem.github.io on Ktor 3.4.0](https://cekrem.github.io/posts/ktor-340-html-fragments-htmx-and-finally-proper-sse-cleanup)
- Kotlin Toolchain 0.13.0 defaults include Ktor 3.6.0 and kotlinx.rpc 0.10.4; kotlinx.rpc compiler plugin support arrived in 0.10.0. — [kotlin-toolchain releases](https://github.com/JetBrains/kotlin-toolchain/releases)
- Local (Tally, Nov 2026): session auth uses `ktor-server-auth` + `ktor-server-sessions` typed session auth (`session<UserSession, Visitor>`, `@ExperimentalKtorApi`), cookie holds only Ktor's 256-bit id, `HttpOnly`, `SameSite=Lax`, `Secure` outside development; sign-out deletes the server session. — [examples/tally/DECISIONS.md](/Users/simonvergauwen/Developer/tack/examples/tally/DECISIONS.md)
- Local: CSRF is Ktor's CSRF plugin with an `Origin` check on every non-GET/HEAD/OPTIONS request and no token field; noted pitfall: without `Origin`, Ktor compares `Referer` "with its path cut but its query kept, so a form page with a query is then refused". — [examples/tally/DECISIONS.md](/Users/simonvergauwen/Developer/tack/examples/tally/DECISIONS.md)
- Local: Ktor 3.6.0 session pitfall: a session whose account is gone is still found by storage and Ktor reuses the presented id for the next sign-in; "it has no public way to issue a new one". — [examples/tally/DECISIONS.md](/Users/simonvergauwen/Developer/tack/examples/tally/DECISIONS.md)
- Local: forms follow Post/Redirect/Get (303 on success; the same form re-rendered with 422/409/401 and `aria-invalid` / `aria-describedby` on failure); `next` redirects accepted only as a validated local path; pages work without the Wasm bundle. — [forms-and-sessions.md](/Users/simonvergauwen/Developer/tack/skills/compose-html-ssr/references/forms-and-sessions.md)
- Local: in Tally the pages live in the same Ktor server as the domain (use cases called in-process inside `persistence.transact`); a typed call from a Wasm island to the server ("Spine client on `wasmJs`") is explicitly untried. — [examples/tally/DECISIONS.md](/Users/simonvergauwen/Developer/tack/examples/tally/DECISIONS.md), [modules.md](/Users/simonvergauwen/Developer/tack/skills/compose-html-ssr/references/modules.md)

### Inferences
- Tally is not a BFF in the strict sense: it is one server that renders pages from the domain directly. A RealWorld BFF adds a hop the harness has not built yet: BFF session cookie -> JWT held server-side in the session -> Ktor client call to the Conduit API (or in-process call to the same use cases). Two designs are realistic: (a) pages as a second route tree in the API process calling use cases directly (what Tally proves, simplest, no JWT involved for the web); (b) a separate `web-server` module holding the user's JWT in the server-side session and calling `/api` with the same typed client the mobile apps use (true BFF, exercises the shared contract, costs an HTTP hop and token-expiry handling).
- Design (b) lets one typed contract module (the harness's "Spine" routes/client, or Ktor Resources / kotlinx.rpc) serve API, BFF (JVM client) and mobile apps; this is the stronger test of "shared contracts" and avoids the untried wasmJs client, because islands can stay form-first.
- Live updates are not required by the RealWorld spec; SSE/WebSockets would be scope added by the experimenter.

### Gaps
- Ktor Resources vs kotlinx.rpc vs generated OpenAPI clients for contract sharing was not researched in 2026 sources; the stability level of the OpenAPI compiler plugin at 3.6.0 was not confirmed.
- No public write-up of a Ktor BFF holding JWTs in server sessions was sought or found.

## 6. Testability of an SSR front end by an agent

### Takeaway
SSR HTML is the most agent-testable web option (plain HTTP assertions in `testApplication` plus Playwright against the running server), but the official RealWorld e2e suite is written for SPAs: much of it needs `localStorage.jwtToken`, a `window.__conduit_debug__` object and browser-side API calls it can intercept, so a cookie-session SSR BFF cannot pass it unmodified.

### Cited Findings
- The RealWorld repo (`realworld-apps/realworld`) has `specs/api` and `specs/e2e`; "A shared E2E test suite is available to validate frontend implementations." — [realworld-apps/realworld](https://github.com/realworld-apps/realworld)
- `specs/e2e` contains `playwright.base.ts`, `SELECTORS.md`, `helpers/`, and specs for articles, auth, comments, error handling, health, navigation, null fields, settings, social, URL navigation, user fetch errors and XSS security. — [specs/e2e](https://github.com/realworld-apps/realworld/tree/main/specs/e2e)
- `SELECTORS.md` requires path routes (`/login`, `/editor/:slug`, `/profile/:username/favorites`, `/article/:slug`, `/?feed=following`, `/?page=N`, `/tag/:tag?page=N`), inputs located by `name`/placeholder, the Conduit theme's CSS classes (`.navbar`, `.article-preview`, `.tag-pill`, `.error-messages`, ...), exact button/link texts, the JWT in `localStorage` under `jwtToken`, and: "Implementations **must** expose this on `window.__conduit_debug__`" (`getToken()`, `getAuthState()`, `getCurrentUser()`). — [SELECTORS.md](https://raw.githubusercontent.com/realworld-apps/realworld/main/specs/e2e/SELECTORS.md)
- `user-fetch-errors.spec.ts` intercepts `https://api.realworld.show/api/user` with `page.route`, sets `localStorage.setItem('jwtToken', ...)`, and skips itself unless `BROWSER_API` is set, with the reason 'SPA-only: all tests use page.route() + localStorage'. — [user-fetch-errors.spec.ts](https://raw.githubusercontent.com/realworld-apps/realworld/main/specs/e2e/user-fetch-errors.spec.ts)
- Local: page tests run through Ktor's test host on the HTML string (status, `text/html; charset=UTF-8`, markup, the island's serialised state) and need no Wasm bundle. — [running-and-checking.md](/Users/simonvergauwen/Developer/tack/skills/compose-html-ssr/references/running-and-checking.md)
- Local: browser checks use `playwright-core` from Node against an installed Chrome; there is "no event for 'hydrated'", so the helper repeats an idempotent action until its effect shows; any console error or warning fails the check, which turns hydration mismatches into failures. Whether an island hydrates "is shown only by a browser check". — [running-and-checking.md](/Users/simonvergauwen/Developer/tack/skills/compose-html-ssr/references/running-and-checking.md), [SKILL.md](/Users/simonvergauwen/Developer/tack/skills/compose-html-ssr/SKILL.md)

### Inferences
- The suite itself acknowledges non-SPA implementations through the `BROWSER_API` skip flag ("SPA-only"), so a subset (navigation, articles, comments, XSS, URL navigation via DOM selectors and path routes) is plausibly runnable against an SSR implementation that uses the Conduit theme classes and texts; the auth-state parts would need either a shim (`window.__conduit_debug__` answering from server-rendered state, a non-HttpOnly mirror of the token) or exclusion. A shim that copies the JWT into `localStorage` would defeat the security point of a BFF.
- For benchmark scoring, a fixed, experimenter-owned Playwright suite derived from `SELECTORS.md` (same selectors and texts, cookie auth) is a fairer oracle than the upstream suite; the upstream Hurl/API suite still applies unchanged to the Ktor API.
- Agents can run all of this headlessly: HTTP-level tests need only the JVM; browser checks need Node + Chrome, which the harness already scripts.

### Gaps
- How many of the upstream specs pass without `BROWSER_API` was not counted; `playwright.base.ts` and the helpers were not read.
- Playwright for Java/Kotlin, axe-core accessibility checks and visual snapshot tooling were not researched in 2026 sources; the harness currently uses Node `playwright-core` rather than JVM bindings.

## 7. Kotlin Toolchain (formerly Amper) support for this stack in late 2026

### Takeaway
Kotlin Toolchain 0.14.x (Nov 2026) can build every piece: JVM Ktor apps, `kmp/lib` for `jvm`+`wasmJs`, `wasm-js/app` bundles, Android and iOS apps; the Compose-HTML-on-JVM setup works but only through workarounds the reader has already found (plain compiler plugin, custom repository list, IDE false errors).

### Cited Findings
- Releases: 0.12.0 (25 Aug 2026) added wasm-js build and run tasks, transitive npm dependencies, KMP library publication, standalone Compose Hot Reload with MCP server; 0.13.0 (1 Oct 2026) defaults to Kotlin 2.4.20, Compose 1.12.1, Ktor 3.6.0, kotlinx.rpc 0.10.4, adds Wasm test support, SwiftPM and Xcode provisioning; 0.14.0 (16 Nov 2026) Android desugaring and variant selection, iOS app publishing (preview), Wasm test fixes; 0.14.1 (19 Nov 2026) security update of the bundled JRE. Third-party compiler plugin support since 0.10.0. — [JetBrains/kotlin-toolchain releases](https://github.com/JetBrains/kotlin-toolchain/releases)
- A secondary write-up of 0.12 lists wasm-js/app gaps: direct NPM dependencies not supported, `package` not supported for the product type, Wasm tests not supported (the last was addressed in 0.13.0). — [highcircl.com on Kotlin Toolchain 0.12](https://www.highcircl.com/en/blog/kotlin-toolchain-0-12); [releases](https://github.com/JetBrains/kotlin-toolchain/releases)
- YouTrack has an issue "Support for full stack Kotlin/Wasm web projects" (AMPER-258; state not read). — [AMPER-258](https://youtrack.jetbrains.com/projects/AMPER/issues/AMPER-258/Support-for-full-stack-Kotlin-Wasm-web-projects)
- Local, toolchain 0.14.0: module layout `api` (`kmp/lib` [jvm, wasmJs]), `web` (`kmp/lib` [jvm, wasmJs]), `browser` (`wasm-js/app`), `server` (`jvm/app`) builds and runs. The Compose compiler must be added as a plain compiler plugin (`androidx.compose.compiler.plugins.kotlin` via `kotlin-compose-compiler-plugin-embeddable`), "Not `settings.compose: enabled`: that is Compose Multiplatform, which brings its own runtime and resources". — [modules.md](/Users/simonvergauwen/Developer/tack/skills/compose-html-ssr/references/modules.md), [compose-html.module-template.yaml](/Users/simonvergauwen/Developer/tack/skills/compose-html-ssr/assets/compose-html.module-template.yaml)
- Local pitfalls: IntelliJ does not see the plain plugin and reports "Composable function call without Compose plugin" on every composable; enabling `settings.compose` for the IDE makes the server run under Compose Hot Reload (start with `--no-compose-hot-reload`); naming one repository drops the defaults, and `mavenCentral` as a word is not understood, so Maven Central and Google must be listed as URLs. — [modules.md](/Users/simonvergauwen/Developer/tack/skills/compose-html-ssr/references/modules.md)
- Local: there is no toolchain step that places the Wasm bundle into the server's resources; a script copies `browser.mjs`, helper modules and `browser.wasm` from `build/tasks/_browser_buildWasmJsAppWasmJsRelease/` to `server/resources/static/`. The bundle name is not content-hashed. — [running-and-checking.md](/Users/simonvergauwen/Developer/tack/skills/compose-html-ssr/references/running-and-checking.md)
- Local, not verified: the EAP's optional `org.jetbrains.compose.html.lowering` plugin is a Gradle plugin and is not applied; TestBalloon on `wasmJs` and a typed client call from an island are untried. — [modules.md](/Users/simonvergauwen/Developer/tack/skills/compose-html-ssr/references/modules.md)

### Inferences
- A RealWorld project would combine, in one `project.yaml`, modules that use Compose Multiplatform (`settings.compose: enabled`, Android/iOS/desktop) with modules that use the bare Compose runtime 1.12.0 + Compose HTML EAP on Kotlin 2.5.0-RC. Tally deliberately has no Compose Multiplatform app, so this coexistence (one Kotlin version, one Compose compiler, two runtimes, shared `api` module across jvm/wasmJs/android/ios) is untested and is the most likely place for build-level surprises.
- The EAP being built against Kotlin 2.5.0-RC while Toolchain 0.14 defaults are older means the whole project (including Android/iOS) is pulled onto a release-candidate compiler.
- Gradle remains the fallback where the EAP's own examples and lowering plugin are native.

### Gaps
- Official Kotlin Toolchain docs on wasm-js/app limits at 0.14 (NPM dependencies, packaging) were not opened; the 0.12 limitations come from a secondary source.
- Whether the Toolchain has an official stability label (experimental/alpha) in late 2026 was not stated on the releases page.

## 8. Reported experiences and pitfalls

### Takeaway
There are essentially no public production reports of Compose HTML on the server, because the capability is weeks old and unannounced; the most detailed experience report available is the reader's own Tally example, and community evidence for Kotlin SSR otherwise consists of small single-maintainer frameworks and research logs.

### Cited Findings
- Local, Tally (decided 19 Nov 2026): the application is "the first of its kind; the EAP's API may move". — [SKILL.md](/Users/simonvergauwen/Developer/tack/skills/compose-html-ssr/SKILL.md)
- Local: bundle size "for one small island: release 2.5 MB of Wasm, debug 6 MB", sent whole on every visit until caching (`cachedStaticResources`) and compression (`ByteArrayCompression`), which the library's examples implement as local workarounds, are added. — [running-and-checking.md](/Users/simonvergauwen/Developer/tack/skills/compose-html-ssr/references/running-and-checking.md), [examples/tally/DECISIONS.md](/Users/simonvergauwen/Developer/tack/examples/tally/DECISIONS.md)
- Local hydration pitfalls: `hydrateRoot` for a root not on the page throws `HydrationStateException` ("Expected exactly one Compose hydration root, but found 0"), so each call needs an on-page guard; prefixed stylesheet class names differ between server and browser, so `StyleSheet(usePrefix = false)` is required; first client render must be derived from the transferred state alone (no clock, random, browser-only branch); event handlers are dead until the bundle loads, so anything essential must be a link or form; the island state is visible to the user and must hold no secret. — [pages-and-islands.md](/Users/simonvergauwen/Developer/tack/skills/compose-html-ssr/references/pages-and-islands.md), [SKILL.md](/Users/simonvergauwen/Developer/tack/skills/compose-html-ssr/SKILL.md)
- Local: `respondComposeDocument` renders the whole document in memory before sending (so failures are still status codes and the response has `Content-Length`); data must be loaded first because "composables cannot suspend". — [ComposeDocumentContent.kt](/Users/simonvergauwen/Developer/tack/skills/compose-html-ssr/assets/ComposeDocumentContent.kt)
- Public: Kilua users are warned that Kotlin/Wasm is beta, Wasm-JS interop experimental and "breaking changes are still to be expected" (Kotlin Slack, undated snippet); a March 2026 Slack post calls Kilua "still in early stages" (snippet). — [Kotlin Slack #kilua](https://slack-chats.kotlinlang.org/t/18889596/having-just-discovered-you-wonderful-new-web-framework-kilua)
- Public: an older community prototype rendered Compose on the server and pushed DOM updates over WebSockets as a Ktor feature (prototype only). — [ShikaSD/compose-server-side](https://github.com/ShikaSD/compose-server-side)

### Inferences
- Does the choice make sense? For a benchmark of agents plus this harness: yes, with eyes open. Arguments for: the harness already has a verified skill, a working example on the same build tool, and HTTP + browser checks; it yields a web client that is real HTML (links, forms, accessibility attributes, SEO), which Compose Multiplatform web cannot; and one language end to end. Arguments against: (1) reproducibility: the EAP is on a dev repository at `0.0.x+dev` and the Ktor glue is an unpublished file, so results are tied to a pinned snapshot and are hard for others to rerun; (2) the model has no training data for these APIs, so the result measures the skill's quality as much as the agent; (3) it needs Kotlin 2.5.0-RC across the whole multiplatform project; (4) the upstream RealWorld e2e suite assumes an SPA with `localStorage` JWT.
- Risk reduction that keeps the choice: pin exact versions and vendor the Ktor file (already done); keep the web form-first with at most one or two islands (e.g. favourite/follow buttons) so most of the Conduit surface does not depend on hydration; write the experimenter's own Playwright oracle from `SELECTORS.md`; and consider a kotlinx.html + Ktor control arm, which isolates "SSR BFF difficulty" from "unknown EAP API difficulty".

### Gaps
- No public blog posts, talks or issue threads from third parties using `html-core-eap` were found; the `#compose-ssr` Slack channel was not readable.
- No production reports for Summon or Kilua SSR were retrieved.
