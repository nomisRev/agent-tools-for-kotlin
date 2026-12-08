# RealWorld ("Conduit") as a benchmark task for a Kotlin coding-agent harness (state: 1 December 2026)

Method note: the spec numbers below were counted from a shallow clone of `realworld-apps/realworld` at commit `4248dbe` (20 Nov 2026), not taken from prose. `gothinkster/realworld` now redirects to `realworld-apps/realworld` (GitHub API returns the same repo for both names). Repo metadata (stars, push dates, language bytes) comes from the GitHub API on 1 Dec 2026. LOC figures derived from language bytes are estimates and are marked as such.

## 1. Exact current spec and what changed in 2024–2026

### Takeaway
The functional scope is unchanged since 2016: 19 API operations on 11 paths, 4 entities plus 2 relations, 7 page types. What changed, almost entirely between January and November 2026 under a new maintainer (c4ffein), is that the spec became a tested contract: OpenAPI v2.0.0 with strict status codes and error messages, a Hurl suite replacing Postman, a generated Bruno mirror, and a shared Playwright e2e suite with a selector contract and three modes (spa / ssr / fullstack).

### Cited Findings

Scope and endpoints
- The OpenAPI file is `openapi: 3.1.0`, `info.version: 2.0.0`, server `https://api.realworld.show/api`. It defines 19 operations on 11 paths (counted): `POST /users/login`, `POST /users`, `GET /user`, `PUT /user`, `GET /profiles/{username}`, `POST|DELETE /profiles/{username}/follow`, `GET /articles/feed`, `GET|POST /articles`, `GET|PUT|DELETE /articles/{slug}`, `GET|POST /articles/{slug}/comments`, `DELETE /articles/{slug}/comments/{id}`, `POST|DELETE /articles/{slug}/favorite`, `GET /tags`. — [openapi.yml](https://github.com/realworld-apps/realworld/blob/main/specs/api/openapi.yml)
- Entities: User (email, username, password, bio, image), Profile (view of a user plus `following`), Article (slug, title, description, body, tagList, createdAt, updatedAt, favorited, favoritesCount, author), Comment (id, body, timestamps, author), Tag (string). Relations: follow (user–user), favourite (user–article). — [API response format](https://docs.realworld.show/specifications/backend/api-response-format/)
- Feature list as the project states it: JWT auth (login/signup, logout on the settings page), "CRU-" users (no delete), CRUD articles, "CR-D" comments (no update), paginated article lists, favourite articles, follow users. — [Features](https://docs.realworld.show/implementation-creation/features/)
- Auth: header `Authorization: Token jwt.token.here` (scheme word is `Token`, not `Bearer`); the OpenAPI security scheme is an `apiKey`. — [Endpoints](https://docs.realworld.show/specifications/backend/endpoints/)
- Listing behaviour: `GET /articles` filters by `tag`, `author`, `favorited`; `limit` (default 20) and `offset` (default 0); most recent first; response carries `articlesCount`. `GET /articles/feed` returns articles by followed users with the same paging. — [Endpoints](https://docs.realworld.show/specifications/backend/endpoints/)
- Since 16 Aug 2024 the list endpoints no longer return the article `body`. — [API response format](https://docs.realworld.show/specifications/backend/api-response-format/)
- Slug: only required to be a unique string; duplicate titles must produce distinct slugs; the slug changes when the title changes; no format is enforced by the tests. — [Endpoints](https://docs.realworld.show/specifications/backend/endpoints/)
- Error format: 422 with `{"errors": {"<field>": ["<message>"]}}`. The test suite asserts three messages: `can't be blank`, `is invalid`, `has already been taken`. Other codes: 401 (no auth), 403 (not the owner), 404 (not found). — [Error handling](https://docs.realworld.show/specifications/backend/error-handling/)
- Status codes that the Hurl suite actually expects (counted over 157 responses): 200 ×59, 201 ×32, 204 ×14, 401 ×13, 403 ×3, 404 ×14, 409 ×2, 422 ×20. So v2 requires 201 on creation, 204 on delete and 409 on conflict, which older implementations do not return. — [specs/api/hurl](https://github.com/realworld-apps/realworld/tree/main/specs/api/hurl)
- "The tests are the source of truth": where prose and tests disagree, the tests win. — [Backend introduction](https://docs.realworld.show/specifications/backend/introduction/)

Front-end routes and pages
- Prose spec: Home `/` (tag list, Global / Your Feed / tag tabs, pagination), `/login`, `/register`, `/settings`, `/editor` and `/editor/:slug`, `/article/:slug` (markdown rendered client-side, comments, delete buttons only for the owner), `/profile/:username` and `/profile/:username/favorites`. JWT is stored in localStorage; "Authentication can be easily switched to session/cookie based". — [Routing](https://docs.realworld.show/specifications/frontend/routing/)
- The selector contract lists 13 routes, adding `/?feed=following`, `/?page=N`, `/tag/:tag` and `/tag/:tag?page=N`. — [SELECTORS.md](https://github.com/realworld-apps/realworld/blob/main/specs/e2e/SELECTORS.md)
- HTML templates are provided for header, footer, home, login, register, profile, settings, editor and article (the templates page has those headings), with a shared CSS theme of 1,526 lines. — [Templates](https://docs.realworld.show/specifications/frontend/templates/), [styles.css](https://github.com/realworld-apps/realworld/blob/main/assets/theme/styles.css)
- Mobile: there is no mobile spec beyond app icons. "there isn't a common way for us to reuse & share styles/templates for cross-platform mobile apps"; use the Medium apps as a "north star" and keep it simple. — [Mobile specs](https://docs.realworld.show/specifications/mobile-specs/introduction/)

Changes 2024–2026 (from the commit log of `specs/` and the repo root)
- 2024-08-16: list endpoints drop `body`. — [API response format](https://docs.realworld.show/specifications/backend/api-response-format/)
- July 2025: c4ffein starts committing; a commit message reads "rm CODE_OF_CONDUCT.md, would reimplement another one if this project becomes active again", i.e. the project had been dormant. 2025-08-10: domain switched `.build` → `.show`. — [commit history](https://github.com/realworld-apps/realworld/commits/main)
- 2026-01-29: URLs moved from `gothinkster` to `realworld-apps`; new logo and licence file on 2026-01-26. — [commit history](https://github.com/realworld-apps/realworld/commits/main)
- 2026-02-05 to 02-10: OpenAPI 1.1.0 (OpenAPI 3.1, 204 for DELETE), then "api: updated to v2 with clear constraints for error management" (409 on conflict, 201 on creation). — [commit history](https://github.com/realworld-apps/realworld/commits/main/specs)
- 2026-02-11 to 02-13: "testing: switch from postman to hurl", Bruno collection generated from Hurl with a CI check. 2026-03-04: "removed legacy Postman collection, all tests have been checked". The docs page for Postman still links a `legacy_Conduit.postman_collection.json` that is no longer in the repo. — [commit history](https://github.com/realworld-apps/realworld/commits/main/specs), [Postman page](https://docs.realworld.show/specifications/backend/postman/)
- 2026-02-21: `specs/e2e` (Playwright) added. 2026-03-17 to 03-20: `API_MODE` toggle so full-stack implementations can run it. 2026-08-12: "e2e tests: spa vs ssr vs fullstack". — [commit history](https://github.com/realworld-apps/realworld/commits/main/specs)
- 2026-03-04/05: duplicate titles allowed. 2026-05-05: password policy tests for `PUT /user` (NIST 800-63B). 2026-10-31: email format validation. 2026-11-20: "now checking no additional keys are passed by the backend". — [commit history](https://github.com/realworld-apps/realworld/commits/main/specs)
- Maintainers listed today: c4ffein (spec, test suites, demo site) and Manuel Vila (CodebaseShow). Only two back ends are listed as passing the full suite: Nitro + Prisma + Zod (the reference) and Django Ninja. — [README](https://github.com/realworld-apps/realworld/blob/main/README.md)
- Demo back end policy: `https://api.realworld.show/api` is public; since 2021 logged-out users see only demo-account content and logged-in users see only their own plus demo content. The reference back end can be run locally. — [Frontend API page](https://docs.realworld.show/specifications/frontend/api/)
- The repo ships a `CLAUDE.md` telling agents that vendor it as a submodule: "Fix the implementation, never edit the spec or tests to make them pass." — [CLAUDE.md](https://github.com/realworld-apps/realworld/blob/main/CLAUDE.md)

### Inferences
- The spec is a moving target in 2026 (seven behaviour-changing commits between March and November). A benchmark must pin a commit; `4248dbe` is the state described here.
- Because v2 changed status codes and added strict response-shape checks, almost every pre-2026 public implementation fails the current suite. That matters for contamination (section 4).
- No releases or tags exist on the repo (the releases API returned nothing), so "spec version" means the `info.version` in the OpenAPI file plus a commit hash.

### Gaps
- I did not read the 2024–mid-2025 history in detail; before July 2025 the visible commits are sparse and I cannot say who maintained the project then.
- The hand-over from the original Thinkster maintainers to the `realworld-apps` organisation is visible only as URL changes; I found no announcement text.

## 2. Official conformance assets

### Takeaway
There are two assets, both runnable against a local implementation with one command: a Hurl API suite (13 files, 157 requests, about 576 assertions) and a Playwright suite (12 spec files, 133 tests) bound to a published CSS-selector contract. An SSR HTML front end can pass the Playwright suite in `ssr` or `fullstack` mode if it reproduces the class names, `name` attributes and button texts; a Compose app cannot be tested by it at all.

### Cited Findings

API suite
- 13 Hurl files; requests per file (counted): articles 17, auth 20, comments 13, errors_articles 20, errors_auth 23, errors_authorization 9, errors_comments 10, errors_profiles 6, favorites 9, feed 12, pagination 7, profiles 7, tags 4. Total 157 requests, each with an `HTTP <status>` check; 576 assertion lines beginning with `jsonpath`/`header`/`status`/`body`. — [specs/api/hurl](https://github.com/realworld-apps/realworld/tree/main/specs/api/hurl)
- Run: `HOST=http://localhost:3000/api ./run-api-tests-hurl.sh`. The script runs `hurl --test --jobs 1` with a `uid` variable (timestamp + pid), so users are unique per run and no database reset is needed. — [run-api-tests-hurl.sh](https://github.com/realworld-apps/realworld/blob/main/specs/api/run-api-tests-hurl.sh)
- Bruno: generated from Hurl by `hurl-to-bruno.js`; "The Hurl files are the source of truth"; CI fails if the two drift. The Bruno folders hold the same 157 requests. — [specs/api/README.md](https://github.com/realworld-apps/realworld/blob/main/specs/api/README.md)
- Coverage beyond the happy path: owner checks (user B gets 403 on A's article and comment, and the comment must survive), null versus empty-string normalisation for bio and image, tag list preserved when omitted and rejected when `null`, paging order with `limit`/`offset`, feed after follow. — [errors_authorization.hurl](https://github.com/realworld-apps/realworld/blob/main/specs/api/hurl/errors_authorization.hurl), [auth.hurl](https://github.com/realworld-apps/realworld/blob/main/specs/api/hurl/auth.hurl)
- Postman/Newman: removed in March 2026 (see section 1).

Front-end e2e suite
- 12 Playwright spec files, 133 `test(...)` declarations (counted): error-handling 31, url-navigation 14, user-fetch-errors 14, articles 11, null-fields 11, auth 10, comments 10, navigation 9, settings 7, social 6, health 5, xss-security 5. — [specs/e2e](https://github.com/realworld-apps/realworld/tree/main/specs/e2e)
- Base config: Chromium only, 1 worker, not parallel, 15 s test timeout; an implementation extends it and sets `baseURL` and `webServer`. — [playwright.base.ts](https://github.com/realworld-apps/realworld/blob/main/specs/e2e/playwright.base.ts)
- Selector contract: form inputs by `name` (`input[name="email"]` etc.), about 35 CSS classes (`.navbar`, `.article-preview`, `.feed-toggle`, `.tag-pill`, `.error-messages`, `.pagination .page-item.active`, ...), exact visible texts (`Publish Article`, `Post Comment`, `Or click here to logout`, `Follow {username}`), 13 routes, a `window.__conduit_debug__` object, localStorage key `jwtToken`, and `default-avatar.svg` for null images. — [SELECTORS.md](https://github.com/realworld-apps/realworld/blob/main/specs/e2e/SELECTORS.md)
- Three modes via `TEST_MODE`: `spa` (browser calls the API and holds the JWT; tests intercept with `page.route()` and inject tokens), `ssr` ("the implementation renders on a server that talks to an external REST API on the browser's behalf (e.g. SvelteKit/Next.js server-rendered apps with httpOnly-cookie auth)"; browser-API tests skip, the runner still calls the API for setup), `fullstack` (implementation owns its stack; "everything is driven through the UI, and cross-user scenarios create their own users"). — [helpers/config.ts](https://github.com/realworld-apps/realworld/blob/main/specs/e2e/helpers/config.ts)
- Two whole files are SPA-only and skip otherwise: `error-handling.spec.ts` ("SPA-only: all tests use page.route() API mocking", 31 tests) and `user-fetch-errors.spec.ts` ("SPA-only: all tests use page.route() + localStorage", 14 tests). Further individual tests are gated on `BROWSER_API` or `EXTERNAL_API`. — [error-handling.spec.ts](https://github.com/realworld-apps/realworld/blob/main/specs/e2e/error-handling.spec.ts), [user-fetch-errors.spec.ts](https://github.com/realworld-apps/realworld/blob/main/specs/e2e/user-fetch-errors.spec.ts)
- The docs describe coverage as "authentication, articles, comments, navigation, settings, social features, error handling, and even basic XSS security". — [Frontend tests](https://docs.realworld.show/specifications/frontend/tests/)

### Inferences
- For a Ktor SSR back-end-for-front-end, at most 133 − 45 = 88 tests can run; a few more skip individually, so the realistic ceiling is roughly 80–88. I did not execute the suite, so the exact number in `ssr` and `fullstack` mode is an estimate.
- The suite is strongly selector-dependent, but the selectors are plain HTML attributes and Bootstrap-style classes from the shared theme. kotlinx.html output can satisfy them if the agent follows the templates. `window.__conduit_debug__` and `jwtToken` are only needed by SPA-mode tests.
- `ssr` mode assumes the SSR app talks to an external REST API reachable by the test runner at `API_BASE`; a Ktor server that exposes both `/api` and HTML fits that, since the runner can register users through `/api`.
- Nothing official verifies a mobile or desktop app. Verification of Compose targets would be the harness's own (UI tests, device driving), with the Hurl suite covering the API the apps call.
- The Hurl suite is sequential and single-client: it contains no concurrent requests, so it cannot detect race conditions (for example a double favourite).

### Gaps
- Actual pass counts per mode were not measured; I did not run either suite.
- I did not verify how many of the 133 tests the Angular reference implementation passes in CI.

## 3. Existing Kotlin implementations

### Takeaway
There are many Kotlin back ends (Ktor, Spring, http4k, Javalin, Quarkus), a few Kotlin/JS front ends, and two small Compose Multiplatform clients, but I found no public Kotlin implementation that combines Ktor + PostgreSQL + SSR + Compose for Android, iOS and desktop, and none that claims to pass the 2026 v2 suites. The one attempt at a full-stack KMP RealWorld was scaled down to a front end.

### Cited Findings

Back ends (stars, last push, Kotlin bytes from the GitHub API, 1 Dec 2026)
- `nomisRev/ktor-arrow-example` — Ktor, Arrow, SQLDelight, PostgreSQL; 307 stars; pushed 2026-11-30; 141,809 bytes of Kotlin. — [repo](https://github.com/nomisRev/ktor-arrow-example)
- `gothinkster/kotlin-spring-realworld-example-app` — Spring; 475 stars; last push 2023-05-09 (stale). — [repo](https://github.com/gothinkster/kotlin-spring-realworld-example-app)
- `dragneelfps/realworld-kotlin-ktor` — Ktor; 199 stars; pushed 2025-04-19; 41,979 bytes. — [repo](https://github.com/dragneelfps/realworld-kotlin-ktor)
- `Rudge/kotlin-ktor-realworld-example-app` — Ktor + Kodein + Exposed; 180 stars; pushed 2024-08-19; 49,931 bytes. — [repo](https://github.com/Rudge/kotlin-ktor-realworld-example-app)
- `Rudge/kotlin-javalin-realworld-example-app` — Javalin + Koin + Exposed; 134 stars; pushed 2024-08-26. — [repo](https://github.com/Rudge/kotlin-javalin-realworld-example-app)
- `istonikula/realworld-api` — Spring Boot + Arrow; 113 stars; pushed 2026-02-26; 164,096 bytes. — [repo](https://github.com/istonikula/realworld-api)
- `alisabzevari/kotlin-http4k-realworld-example-app` — http4k + Exposed; 93 stars; pushed 2023-06-05; 136,520 bytes. — [repo](https://github.com/alisabzevari/kotlin-http4k-realworld-example-app)
- `TouK/kotlin-exposed-realworld` — Spring + Krush + Exposed; 45 stars; pushed 2026-05-06; 124,284 bytes. — [repo](https://github.com/TouK/kotlin-exposed-realworld)
- `u-ways/kotlin-quarkus-realworld-example-app` — Quarkus; 37 stars; pushed 2022-10-03. — [repo](https://github.com/u-ways/kotlin-quarkus-realworld-example-app)
- `bossm0n5t3r/realworld-kotlin-ktor-exposed` — Ktor + Koin + Exposed; 2 stars; pushed 2026-09-21; 264,614 bytes. — [repo](https://github.com/bossm0n5t3r/realworld-kotlin-ktor-exposed)
- `skinnydoo/ktor-realworld-sample` — Ktor, functional style; 10 stars; pushed 2022-01-20. — [repo](https://github.com/skinnydoo/ktor-realworld-sample)

Front ends and multiplatform
- `CXwudi/realworld-cmp-nav3-mvikotlin-app` — Compose Multiplatform (phone, desktop, web screenshots), Navigation 3, MVIKotlin; 6 stars; pushed 2026-10-07; 452,384 bytes of Kotlin. README: "This project was initially a fullstack project, but ... it was decided to scale down to a minimal frontend application." Its docs folder "is served as both a guide for human contributors, and a prompt for LLMs." — [repo](https://github.com/CXwudi/realworld-cmp-nav3-mvikotlin-app)
- The same project's discussion: planned in May 2024 as CMP + http4k full stack; scaled down in Oct 2024; declared complete Oct 2025; its CodebaseShow submission was rejected because "we can't approve an implementation that doesn't include the required features" (mvila). — [Discussion #1545](https://github.com/realworld-apps/realworld/discussions/1545)
- `EarlOfEgo/RealWorld-Kotlin-Multiplatform` — KMP targeting Android and iOS with shared Compose UI, Ktor client, Koin, Voyager; 8 stars; pushed 2024-12-20; 92,240 bytes of Kotlin, 690 of Swift. — [repo](https://github.com/EarlOfEgo/RealWorld-Kotlin-Multiplatform)
- `rjaros/kvision-realworld-example-app` — KVision (Kotlin/JS) front end; 17 stars; pushed 2021-11-09; 75,317 bytes. `rjaros/kvision-realworld-example-app-fullstack` — Kotlin/JS + Spring WebFlux; 24 stars; pushed 2022-07-19; 109,121 bytes. — [front end](https://github.com/rjaros/kvision-realworld-example-app), [fullstack](https://github.com/rjaros/kvision-realworld-example-app-fullstack)
- Android-only clients exist but are old and small, e.g. `DrewCarlson/realworld-android-kotlin` (25 stars, 2019, "WIP"), `Marvel999/Conduit-Android-kotlin` (15 stars, 2021). — [DrewCarlson](https://github.com/DrewCarlson/realworld-android-kotlin), [Marvel999](https://github.com/Marvel999/Conduit-Android-kotlin)

### Inferences
- LOC estimate (at roughly 35–40 bytes per Kotlin line, an assumption): Ktor back ends range from about 1,100–1,400 lines (dragneelfps, Rudge) to about 3,500–4,000 (ktor-arrow-example, including tests) and about 7,000 (bossm0n5t3r); the CMP front end is about 11,000–13,000 lines; the Android+iOS KMP client about 2,300–2,600.
- The target stack (Ktor + PostgreSQL + kotlinx.html SSR + Compose on three platforms) has no public reference to copy as a whole. The pieces exist separately, so contamination is per layer, not for the composition.

### Gaps
- GitHub repository search returned nothing for "realworld kobweb", "realworld htmx kotlin", "realworld http4k" (by that phrasing), "realworld compose multiplatform" or "realworld kotlin js". That is a ranking result, not proof of absence; a Kobweb, Compose HTML or kotlinx.html + HTMX implementation may exist under another name. HTMX implementations I found are TypeScript and C# only.
- I could not read codebase.show's listing (not fetched), so the number of Kotlin entries it lists is unknown.
- No repo states its LOC; all line counts above are estimates from byte counts.

## 4. Prior use to evaluate AI coding agents; contamination

### Takeaway
I found no paper, leaderboard or well-documented write-up that uses RealWorld as a benchmark for coding agents. The spec is heavily represented in public code, so the API design and the classic implementations are certainly in training data; the 2026 v2 test suites are the only part new enough to be discriminating, and they are public too.

### Cited Findings
- Scale of public exposure: the README says "Over 100 implementations have been created"; the main repo has 84,421 stars. GitHub search on 1 Dec 2026 counts 316 repos with topic `realworld`, 832 with "realworld example app" in the name, and 380 matching "realworld conduit". — [README](https://github.com/realworld-apps/realworld/blob/main/README.md), [topic search](https://github.com/search?q=topic%3Arealworld&type=repositories)
- The project now anticipates agents: its `CLAUDE.md` addresses agents working in an implementation that vendors the spec ("Fix the implementation, never edit the spec or tests to make them pass"). — [CLAUDE.md](https://github.com/realworld-apps/realworld/blob/main/CLAUDE.md)
- One implementer documents using an LLM on a RealWorld app (docs written "as ... a prompt for LLMs"; AI used for a navigation migration in Sept 2026); no maintainer comment on AI-generated implementations appears there. — [CXwudi repo](https://github.com/CXwudi/realworld-cmp-nav3-mvikotlin-app), [Discussion #1545](https://github.com/realworld-apps/realworld/discussions/1545)
- General evidence on contamination: a Feb 2026 paper argues that semantic duplicates of benchmark items in training corpora inflate scores, so gains partly reflect exposure and not generalisation. — [Soft Contamination Means Benchmarks Test Shallow Generalization](https://arxiv.org/html/2602.12413v1)
- Benchmark builders treat public app code as contaminated by default: Android Bench 2.0 builds its greenfield tasks on "Food Vibes, an internal app with no public presence" and keeps the dataset private "so models can't retrieve a memorized solution". — [Android Bench 2.0 methodology](https://developer.android.com/bench/methodology/2)

### Inferences
- Contamination is high for the back end and SPA front end: endpoint names, JSON shapes, the `Token` header, and the Bootstrap templates have been public since 2016 in hundreds of repos. An agent will likely write the routes and DTOs from memory, so "did it produce a Conduit API" measures little.
- Contamination is lower where the harness's value lies: (a) v2 behaviours introduced in 2026 (201/204/409, null normalisation, tag-list semantics, no extra keys, password policy) that old code gets wrong; (b) the Kotlin-specific composition (Ktor + Exposed/SQL + kotlinx.html + Compose on three platforms with shared code), which has no public whole; (c) the process: build, test, device verification, slice discipline. A harness benchmark measures (c) mostly, and (c) does not depend on the app being novel.
- The risk is the reverse of the usual one: memorised v1 behaviour makes agents confidently wrong against v2 tests. That is a useful signal (does the agent run the suite and correct itself, or assert from memory?).
- RealWorld is better seen as a calibration task (known answer, external oracle, comparable across runs and harness versions) than as a discriminating capability benchmark.

### Gaps
- A web search surfaced snippets describing pull requests in `storytree-ai/storytree` titled "Conduit N on the reset laptop ... in Claude Code and Codex (evidence)" with pass counts against "the official RealWorld suite" (14/14 home, 87/87 through articles, 101/101 through comments). I could not verify this: the PR numbers given (#481, #488) resolve to unrelated PRs, and a GitHub PR search for "Conduit" in that repo returned nothing. Treat as unconfirmed. — [storytree repo](https://github.com/storytree-ai/storytree)
- I found no published criticism of RealWorld specifically as an AI benchmark ("in the training data", "CRUD-only"); those criticisms are my inference from the scope and exposure figures, not quoted opinions.
- I found no measurement of how well any model reproduces RealWorld from memory.

## 5. What RealWorld lacks as a harness stress test

### Takeaway
RealWorld is request/response CRUD with ownership checks. It has none of the features that made the later Gavel slices expensive (concurrent writes, server push, background loops), and nothing that exercises mobile-specific behaviour.

### Cited Findings
- The complete feature list is auth, user update, article CRUD, comment create/read/delete, paginated lists, favourites, follows. — [Features](https://docs.realworld.show/implementation-creation/features/)
- The project's own stated ambition is modest: implementations "should reflect something similar to an early-stage startup's MVP: functionally complete & stable, but not unnecessarily over-engineered", and a newcomer should grasp the architecture in 10 minutes; only one unit test is required. — [Expectations](https://docs.realworld.show/implementation-creation/expectations/)
- The only permission model is ownership (403 for another user's article or comment); there are 3 such assertions in the API suite. — [errors_authorization.hurl](https://github.com/realworld-apps/realworld/blob/main/specs/api/hurl/errors_authorization.hurl)
- `image` is a URL string; there is no upload endpoint in the OpenAPI file. There is no search endpoint (only `tag`, `author`, `favorited` filters), no WebSocket/SSE path, no admin or role field, no notification, no draft/publish state. — [openapi.yml](https://github.com/realworld-apps/realworld/blob/main/specs/api/openapi.yml)
- The API suite runs with `--jobs 1`, one client, sequentially. — [run-api-tests-hurl.sh](https://github.com/realworld-apps/realworld/blob/main/specs/api/run-api-tests-hurl.sh)
- What independent benchmarks find hard, for comparison: in Vibe Code Bench, adding integrations drops the best model from 71.25% (no integrations) to 29.58% (email and Stripe both). — [Vibe Code Bench](https://arxiv.org/html/2603.04601v1)
- Android Bench 2.0 reports that agents reach about 80% of a task and stall; what is missing is "dark theme, a missing secondary screen, or state that doesn't survive rotation", a player not released off screen, a widget that never updates. — [Android Bench 2.0 methodology](https://developer.android.com/bench/methodology/2)
- AppForge: "Over 50% of functionally correct apps still crash at runtime" under fuzzing. — [AppForge](https://arxiv.org/html/2510.07740v1)

### Inferences
Absent from RealWorld, ranked by relevance to a mobile + SSR + API stack:
- High relevance: (1) concurrency and consistency (favourite counters, unique slugs and usernames under parallel requests); (2) real-time updates (new comments or favourite counts pushed to open clients over SSE, as Gavel had); (3) offline cache and sync on mobile (read articles offline, queued comments or favourites, conflict handling), which is where shared KMP code is hardest; (4) image upload (avatar and article images: multipart, storage, platform file pickers on three targets); (5) token lifecycle (refresh, expiry, logout everywhere; cookie session for SSR versus bearer token for apps on the same back end); (6) schema migrations between slices (the spec never changes a table once built); (7) state restoration on device (rotation, process death, deep links to `/article/:slug`).
- Medium relevance: full-text search; roles (moderator deleting any comment, admin); background jobs (scheduled publishing, digest e-mail, cleanup); drafts; notifications (push on mobile); accessibility checks on HTML and Compose; i18n; dark theme; rate limiting.
- Lower relevance for this stack: payments, observability.
- Most of the candidates above graft naturally onto Conduit as extra slices (scheduled publishing = background loop; live comments = SSE; favourites under load = concurrency), which would bring it level with Gavel's hard parts while keeping the official suites as an oracle for the base.

### Gaps
- No source ranks these omissions; the ranking is my judgement from the benchmark findings cited.

## 6. Alternatives and supplements

### Takeaway
No public benchmark covers API + SSR + three Compose targets. The nearest reference points are Vibe Code Bench (whole web apps, browser-agent scoring), Android Bench 2.0 (long-horizon Android work on emulators, private app) and AppForge (Android apps from scratch); they supply scoring ideas more than a reusable task.

### Cited Findings
- Vibe Code Bench (arXiv 2603.04601, Mar 2026): 100 web-app specs (50 public, 50 held out), 964 browser workflows with 10,131 substeps; a browser agent runs each workflow and a workflow passes at ≥90% of substeps; best model GPT-5.3-Codex at 61.77% on the test split; fixed stack React/Vite + Supabase; Stripe and e-mail in 28 apps; 5-hour cap per app; browser-tool use during the build correlates with accuracy (r = 0.72); 46.7% of behavioural failures are missing features; evaluator agreement ranges 31.8%–93.6%; web only, code quality and security not measured. — [Vibe Code Bench](https://arxiv.org/html/2603.04601v1)
- Android Bench 2.0 (Google): 30 long-horizon tasks in four streams: app creation 9 (a private multi-screen food-delivery app from design mocks, 1,200–5,500 lines across 20–70 files), migrations 13, new features 6, app conversions 2. Scoring on emulators in containers: instrumentation tests, database inspection, scripted UI walkthrough judged by a vision model plus accessibility-tree checks; pass rate plus a 0–1 completion rate; 5 runs per task; evaluated across Claude Code, Codex and other harnesses; anti-cheating measures (tests withheld or restored, randomised data). Dataset is private. — [Android Bench 2.0 methodology](https://developer.android.com/bench/methodology/2)
- AppForge (arXiv 2510.07740, ICLR 2026): 101 Android apps from scratch from natural-language specs derived from F-Droid apps (seed apps average 6,367 LOC); compiled, installed on an emulator, UIAutomator tests plus a fuzzer; best functional success 18.81% (GPT-5 high with compile feedback); coding agents gave marginal gains (best 11.88%). — [AppForge](https://arxiv.org/html/2510.07740v1)
- SWE-Bench Mobile (arXiv 2602.09540, Feb 2026): tasks on a production iOS codebase; 22 agent–model configurations; best about 12% task success; up to 6× gap for the same model across agents. (From the search summary; paper not read in full.) — [SWE-Bench Mobile](https://arxiv.org/abs/2602.09540v1)
- Web-Bench: 50 projects × 20 sequentially dependent tasks; Claude 3.7 Sonnet 25.1% Pass@1 (2025 figure). — [Web-Bench](https://arxiv.org/html/2505.07473v1)
- WebApp1K: 1,000 React problems, each a user journey, scored by tests given as the prompt (2024). — [WebApp1K](https://arxiv.org/html/2408.00019)
- WebGen-Bench: 101 website-generation tasks with human-validated functional requirements; generated sites average 8.1 files and 315 lines (2025). — [WebGen-Bench](https://arxiv.org/html/2505.03733v1)
- FullStack-Bench (with FullStack-Agent, arXiv 2602.03798, Feb 2026): evaluates front end, back end and database functions of generated full-stack websites. (Search summary only.) — [FullStack-Agent](https://arxiv.org/html/2602.03798)
- VISTA (arXiv 2605.26144, May 2026): end-to-end web-app generation with the stack as a separate axis (three specified stacks, one, or agent's choice). (Search summary only.) — [VISTA](https://arxiv.org/html/2605.26144v1)
- WebCoderBench (arXiv 2601.02430): 1,572 real user requirements for web-app generation. (Search summary only.) — [WebCoderBench](https://arxiv.org/html/2601.02430v2)
- ProjDevBench (arXiv 2602.01655): end-to-end repository construction from project-level requirements. (Search summary only.) — [ProjDevBench](https://arxiv.org/html/2602.01655)

### Inferences
- Relevance to the reader: Android Bench 2.0 is closest in method (emulator, UI walkthrough, accessibility tree, continuous completion score, multiple harnesses, 5 runs) but private and Android-only. Its scoring design can be copied: a deterministic layer (Hurl + Playwright for RealWorld) plus a scripted device walkthrough with screenshots and accessibility-tree checks for Compose targets, repeated runs, and a completion fraction instead of pass/fail.
- Vibe Code Bench's finding that verification activity during the build predicts the score supports the reader's "verify every step on devices" approach as the thing a harness benchmark should measure.
- Web-Bench's structure (20 dependent tasks per project) matches a slice-by-slice build; RealWorld splits naturally into about 6–8 dependent slices (auth, profile/settings, articles, tags/lists/pagination, comments, favourites, follows/feed).
- TodoMVC, Hacker News clones, Spring PetClinic and Next.js Commerce: all are reference apps with fixed scope and no cross-implementation conformance suite comparable to RealWorld's Hurl + Playwright pair; all are at least as present in training data. TodoMVC is smaller than RealWorld (no auth, no server); PetClinic is comparable CRUD without auth; a commerce spec would add cart/checkout/payment state but has no neutral test suite.

### Gaps
- "AppBench", "UI-bench" and "App.build evals" did not surface in searches; I cannot confirm their existence or scope. SWE-Lancer was only seen as a row in another paper's comparison table (2 files, 55 lines per task on average) and was not researched.
- TodoMVC, PetClinic, Hacker News clones and Next.js Commerce were not researched in this pass; the statements about them in Inferences are from general knowledge and are unsourced.
- For the items marked "search summary only", numbers were not verified against the papers.
- I found no benchmark for Kotlin Multiplatform, Compose Multiplatform, or iOS app generation from scratch.

## 7. Size of a complete implementation, compared with Gavel

### Takeaway
A spec-complete RealWorld is small: 19 endpoints, 6 tables, 7 page types (13 routes). Reference back ends are roughly 1–4k lines and a web front end a few thousand. Gavel as built is 27,750 lines of Kotlin, so base RealWorld on the same stack would be about the size of Gavel's first three or four slices and easier than its last three.

### Cited Findings
- RealWorld: 19 operations / 11 paths; 13 routes covering 7 page types (home, login, register, settings, editor, article, profile). — [openapi.yml](https://github.com/realworld-apps/realworld/blob/main/specs/api/openapi.yml), [SELECTORS.md](https://github.com/realworld-apps/realworld/blob/main/specs/e2e/SELECTORS.md)
- Official reference back end (Nitro + Prisma + Zod): 46,530 bytes of TypeScript, 63 files in the repo. — [repo](https://github.com/realworld-apps/nitro-prisma-zod-realworld-example-app)
- Django Ninja back end (the other suite-passing one): 104,278 bytes of Python. — [repo](https://github.com/c4ffein/realworld-django-ninja)
- Official Angular front end: 139,957 bytes of TypeScript and 19,314 of HTML, 88 files in the repo. — [repo](https://github.com/realworld-apps/angular-realworld-example-app)
- Kotlin: Ktor back ends 42–142 KB; CMP front end (phone, desktop, web) 452 KB; KMP Android+iOS client 92 KB (see section 3). — [dragneelfps](https://github.com/dragneelfps/realworld-kotlin-ktor), [ktor-arrow-example](https://github.com/nomisRev/ktor-arrow-example), [CXwudi](https://github.com/CXwudi/realworld-cmp-nav3-mvikotlin-app), [EarlOfEgo](https://github.com/EarlOfEgo/RealWorld-Kotlin-Multiplatform)
- Gavel (local measurement of `examples/gavel` in the tack repo, tracked `.kt` files, tests included): `api` 2,945 lines / 15 files, `server` 11,384 / 52, `app` 13,421 / 64; total 27,750 lines. Its retrospective records six slices at 21, 24, 24, 32, 44 and 87 minutes, with tool calls rising from 76 to 146 and peak context from 211k to 430k; the two longest were SSE and closing/cancellation. — local files `examples/gavel/RETROSPECTIVE.md` and `git ls-files '*.kt'` (no public URL)

### Inferences
- Estimated size of the proposed build (estimate, by analogy with Gavel's code density and the Kotlin repos above): back end 2–4k lines with tests, SSR front end 1.5–3k, shared client + Compose UI for three targets 6–12k; total roughly 10–20k lines, i.e. 35–70% of Gavel.
- Slice count is similar (6–8), but every RealWorld slice is of the "users / listing / feed" kind (Gavel S1–S3, 21–24 minutes each). None corresponds to S4 bidding, S5 SSE or S6 background loops, which took 32–87 minutes and produced most of the failing runs.
- Verdict on the question: as specified, RealWorld is extensive enough to be a regression and calibration task (stable scope, external oracle of 157 API requests and up to about 88 browser tests, repeatable across harness versions and models), but not complex enough to be a stress benchmark; it would likely show a ceiling effect with a harness that already completed Gavel. Its distinctive value over Gavel is the independent, hidden-from-the-brief-if-desired oracle, which Gavel lacked ("Nobody reviewed the code"; results "taken from agent reports").
- To make it a benchmark with headroom, keep the official suites as the fixed base score and add scored extension slices that have no public solution: live comments/favourite counts over SSE; scheduled publishing and draft state (background loop + migration); offline reading and queued writes on mobile; avatar upload; concurrent-favourite and duplicate-slug load test; moderator role; search. Score those with harness-owned tests and device walkthroughs, and report base and extension scores separately.

### Gaps
- No implementation publishes an authoritative LOC count; all RealWorld sizes are byte counts or estimates.
- The size estimate for the proposed Kotlin build is a projection, not a measurement.
- Gavel's endpoint and screen counts were not extracted, so the comparison is by lines and slice timings only.
