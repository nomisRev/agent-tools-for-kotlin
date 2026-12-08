# @NAME@

<!--compose-->
Ktor, PostgreSQL, a typed shared API and Compose Multiplatform, built with `./kotlin`.
<!--/compose-->
<!--web-->
Ktor, PostgreSQL, Compose HTML pages rendered by the server with islands hydrated in the browser
(Kotlin/Wasm), built with `./kotlin`.
<!--/web-->
Skills, tools and roles come from tack at `@HARNESS@`; the `tack` command is on the PATH.

## Style

- Answers short and technical. Answer a question before editing.
- On review feedback, say whether you agree before changing anything.
- Product and architecture choices go to the user; decided ones are in `DECISIONS.md`.

## Code

- Read `fullstack-kotlin-architecture` before writing code; it maps each step to a skill.
<!--web-->
  Pages and islands: `compose-html-ssr`. The `compose-*` app skills do not apply.
<!--/web-->
- Follow the code that already does the same thing. A skill is for the first of a kind and for
  the rules; when one covers the task, follow it over common practice.
- Prefer the library's feature over our own (Ktor plugins, Arrow, Exposed). Check with `tack dep`
  before writing infrastructure.
- Domain types where a meaning or rule warrants one; raw input is validated at the boundary. One
  field: `@JvmInline value class`; several: `value class`; validated: private constructor and a
  companion `invoke`. Never `Pair`/`Triple`; destructure by name.
- `T?` over wrappers; `Update<T>?` only when absent and null differ.
- `when` over a sealed type or enum lists its cases; no `else`.
- Expected failures are typed (`Raise`); never exceptions or messages. No `runCatching` or
  `catch (e: Exception)` around suspending code; use Arrow's `catch`.
- Top-level functions. A collaborator (`Persistence`, `Clock`, `Tokens`, the HTTP client) is a
  context parameter, passed by name at the edge (`Application.app`, `App.kt`) and in tests. No
  service, repository or API classes, no DI framework, no `context(deps) { }` wrappers.
<!--compose-->
- The app is MVI: sealed events, one immutable model, a presenter function, a stateless screen.
<!--/compose-->
<!--web-->
- A page is a document the server renders from data loaded before rendering; a composable never
  loads. Only an island runs in the browser; its state is one serialised value and it renders the
  same markup on both sides.
<!--/web-->
- PostgreSQL only, also in tests. No H2, no database mocks.
- Tests are flat TestBalloon suites with the project's DSLs.
- A test passes alone, in any order and beside every other: data unique to the test
  (`signedIn()`, `unique("ada")`), no literal names or ids, no statement over a whole table, no
  `TRUNCATE`. Server tests run concurrently on one shared database (`postgres-testcontainers`).
- A file holds one role. Past ~300 lines, check whether it holds two.

## Comments

- Comment only what the code cannot say: a non-obvious reason, an outside constraint (a library's
  behaviour, with its version), a trap.
- Never restate a name, a signature or the next line. No step narration, no banners, no copies of
  `DECISIONS.md`.
- KDoc only where the contract is not clear from the name and types; one or two lines. None on
  private helpers, tests or obvious values.

## Commands

```
<!--compose-->
tack build server | tack build api server shared  build (api, server, shared, desktop, android); -p jvm; -w warnings
tack test server [Suite [name]]            tests; needs Docker; tack test api,server,shared or all; -n 10; -g <regex>
tack test shared -p iosSimulatorArm64      multiplatform tests on iOS (default: JVM)
<!--/compose-->
<!--web-->
tack build server | tack build all                build (api, web, browser, server); -p jvm|wasmJs; -w warnings
tack test server [Suite [name]]            tests; needs Docker; tack test api,server or all; -n 10; -g <regex>
<!--/web-->
tack fmt format <paths>                  ktfmt what you touched; tack fmt check before a commit
tack dep find|grep|src|list|javap        library declarations and sources without the IDE
tack ij info <file>:<line>:<name>        resolve a name; tack ij callers|symbol|problems (needs IntelliJ)
<!--compose-->
tack stack up desktop | down       PostgreSQL, server, desktop app
tack stack log server -g <regex>   log lines (server, desktop, ui)
tack ui click <id> | wait <text>   drive the desktop app
tack device up | tap <id> | down   the Android app on the emulator
<!--/compose-->
<!--web-->
tack stack up|down|restart server  PostgreSQL, bundle, server; restart after a page or island change
tack stack log server -g <regex>   server log lines
scripts/browser [check]               browser-checks/<check>.mjs in headless Chrome
<!--/web-->
```

- Build only with `tack build`, test only with `tack test`; never `./kotlin build` or `./kotlin test`.
- The tools print the outcome, the failures and what to run next. Exit status is the outcome.
- After editing, `tack ij problems <files>` when `tack ij status` is ok, then `tack build`.

## Reading

- Outline with `ide file-symbols --file <path>`, then read a range with `sed -n a,bp`. Whole files
  only under ~150 lines.
- Names: `tack ij info`, `tack ij symbol`, `tack ij callers`. Text: `tack ide search --query <text> --path <dir>`.
  Libraries: `tack dep`, never the caches or unzipped jars.
- Use `tack ide` for IDE CLI lookups. A failed launch prints its attempt ID. On a retry pass
  `tack ide --retry-of <id> <command> ...`. Return the exit code with each command's output,
  including each result of a batched shell call.
- A skill's `SKILL.md` is read whole; its `references/` one at a time, as its table says.
- A skill names the versions it was written against. Past them, check with `tack dep` and correct
  the skill in the harness.

## Done

<!--compose-->
1. Compiles for each affected target; after an API change both `server` and `shared`. Targets the
   host cannot build are reported. Touched files formatted; `tack fmt check` clean.
2. Tests: every endpoint its success and each declared failure; every presenter its success, each
   failure and no connection.
3. A user-visible change seen in the running desktop app (`compose-hot-reload-mcp`, else
   `tack ui`): drive the screen, read the semantic tree.
4. What only a device shows (rotation, keyboard, the emulator reaching the server):
   `tack device` (`android-cli`).
5. The report says what ran and what did not. No "should work".
<!--/compose-->
<!--web-->
1. `tack build all` after a change to `api` or `web`; otherwise the affected module. Touched files
   formatted; `tack fmt check` clean.
2. Tests: every page and form its success and each failure (status and document); every endpoint
   an island calls its success and each declared failure.
3. A user-visible change seen in a browser: `tack stack up`, a check in `browser-checks/`
   (`compose-html-ssr`). An island is checked hydrated: server markup first, then live in the
   same nodes.
4. The report says what ran and what did not. No "should work".
<!--/web-->

## Tools

<!--compose-->
- Preflight before depending on a tool: the connected MCP tools, `./kotlin --version`,
  `docker info`, `android info`, `tack ij status`. Without a UI tool the observation is reported as
  not performed; compilation is not visual evidence.
<!--/compose-->
<!--web-->
- Preflight before depending on a tool: `./kotlin --version`, `docker info`, `node --version`,
  Chrome installed, `tack ij status`. Without a browser check the observation is reported as not
  performed; a server test shows markup, not hydration.
<!--/web-->
- Ask before large downloads or persistent machine changes.

## Harness

- A wrong or missing skill is corrected in the slice that found it, in tack
  (`@HARNESS@/skills`), then `verification/record-evidence` there. Tools are fixed in tack; nothing
  is reinstalled here.
- Skills point at working code in `@HARNESS@/examples/gavel` and `@HARNESS@/examples/tally`.
- Evidence of this application's checks: `verification/evidence/<date>-<what>/`.

## Slices

- One slice per conversation, started in this directory. Read `slice-delegation` first. Open
  product questions go to the user before code.
- Sequential `implementer` agents per layer, a fresh `reviewer`, then your own checks on the final
  tree. One commit.
- `tack workflow status` at the start; at the end record the note (`workflow-review`).

## Git

- Commit only when asked.
