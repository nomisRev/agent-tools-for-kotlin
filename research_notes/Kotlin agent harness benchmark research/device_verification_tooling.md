# Device and browser verification tooling for coding agents (Android, iOS simulator, Compose Desktop, web), as of December 2026

Reading notes for the report writer:

- Research date: 2026-12-01. Pages were read on that date; most vendor pages carry no version or date, which is flagged per item.
- "(fetched)" = I read the primary page. "(search summary)" = the claim comes from a search-result summary of that page and was not opened; treat as lower confidence.
- Vendor claims and independent reports are labelled. I found **no independent, controlled benchmark** comparing the mobile tools, and no measured flake rates for any tool on Compose Multiplatform. Those are listed as gaps, not filled in.

## Android: what the tools expose and how well they see Compose semantics

### Takeaway
Google's Android CLI is the most agent-shaped Android option: `android layout` gives a filtered JSON accessibility tree with ready-made tap centres, screenshots are explicitly the secondary path, and "Journeys" are natural-language XML tests that the agent itself evaluates, so they are not deterministic gates. Maestro and compose ui-test remain the deterministic options; no source gave measured reliability for any of them on Compose.

### Cited Findings

Android CLI (Google)
- The `android` CLI ships as a single binary with installers for macOS arm64 and others; top-level commands include `emulator` (create/list/remove/start/stop), `run`, `install`, `layout`, `screen` (capture/resolve), `input` (key/scroll/swipe/tap/text), `preview` (list/render), `device`, `docs`, `skills`, `studio`, `profiler`, `signals`, `build`, `describe`. (fetched) — [Android CLI skill](https://developer.android.com/agents/skills/devtools/android-cli/skill)
- `android emulator start` "returns when the emulator is fully started and ready to use", which removes the usual boot-polling loop. (fetched) — [Android CLI skill](https://developer.android.com/agents/skills/devtools/android-cli/skill)
- `android layout` returns JSON; each element may carry `text`, `resource-id`, `content-desc`, `interactions` (CLICKABLE, SCROLLABLE, ...), `state` (CHECKED, FOCUSED, SELECTED), `bounds`, `center`, `off-screen`, `hidden`. By default it returns only elements with content or interactivity; `--full` returns everything, `--flat` a flat list, `--no-idle` skips waiting for layout idle, `-o` writes to a file. (fetched) — [Android CLI skill](https://developer.android.com/agents/skills/devtools/android-cli/skill)
- The skill instructs: "Use `layout` as a primary means of examining an Android app" and "Use `screen capture` as a secondary means", for images, WebViews and elements found by appearance. (fetched) — [Android CLI skill](https://developer.android.com/agents/skills/devtools/android-cli/skill)
- `android screen capture --annotate` adds numbered bounding boxes; `android screen resolve --screenshot f.png --string "tap #34"` converts a label to coordinates so it can be piped into `adb shell input`. (fetched) — [Android CLI skill](https://developer.android.com/agents/skills/devtools/android-cli/skill)
- Conflict on `--diff`: the CLI's own help text says `-d, --diff` is "Deprecated; no-op flag. Will be removed in a future release" (fetched) — [Android CLI skill](https://developer.android.com/agents/skills/devtools/android-cli/skill); a search summary of the separate "interact" reference says the docs recommend `--diff` to keep context small (search summary; that page returned 404 when I fetched it) — [interact reference](https://developer.android.com/agents/skills/devtools/android-cli/references/interact). Treat `--diff` as gone.
- Conflict on input: the skill prose says "Use `adb shell input` for interacting with Android devices" with coordinates from `center`, but the same page's help output lists `android input tap` as "Tap on a UI element matching a selector", plus `scroll` "optionally until a target element appears". The selector syntax is not documented on that page. (fetched) — [Android CLI skill](https://developer.android.com/agents/skills/devtools/android-cli/skill)
- `android preview render` "Renders Jetpack Compose @Preview functions to PNG images and optionally exports component tree JSON files. Runs without a device or an IDE." (fetched) — [Android CLI skill](https://developer.android.com/agents/skills/devtools/android-cli/skill)
- The skill's own timing advice is a fixed wait: "if a `layout` is missing information after you take an action, wait a few seconds, then perform `layout` again". (fetched) — [Android CLI skill](https://developer.android.com/agents/skills/devtools/android-cli/skill)

Journeys (Android CLI and Android Studio)
- A journey is XML (`<journey><description/><actions><action>…</action></actions></journey>`) with free-text actions; steps beginning "check" or "verify" are assertions. Files use `.journey.xml` under `src/journeysTest/`. (fetched) — [Android CLI skill](https://developer.android.com/agents/skills/devtools/android-cli/skill), [Journeys for Android Studio](https://developer.android.com/studio/gemini/journeys)
- Evaluation is done by the agent, not a runner: "Journeys leverages the vision and reasoning capabilities of your AI agent"; the agent uses `android layout` and `android screen`, then writes a markdown report listing per-action pass/fail, the adb commands run, comments and screenshot links. (fetched) — [Android CLI Journeys](https://developer.android.com/tools/agents/android-cli/journeys), [Android CLI skill](https://developer.android.com/agents/skills/devtools/android-cli/skill)
- The skill frames a journey as a test, not a debugging session: "The journey XML is the source of truth; if the app disagrees with the journey, the app has failed", "Keep debugging and troubleshooting to a minimum", and if the app "exits, crashes, or freezes, journey evaluation stops and the journey fails". (fetched) — [Android CLI skill](https://developer.android.com/agents/skills/devtools/android-cli/skill)
- Vendor claim (Google): because the agent reasons about actions, journeys are "more resilient to subtle changes ... resulting in fewer flaky tests". No numbers given. (fetched) — [Journeys for Android Studio](https://developer.android.com/studio/gemini/journeys)
- Documented limits: multi-finger gestures unsupported; "Counting" may perform inconsistently; granular steps "may improve the accuracy and reproducibility". (fetched) — [Journeys for Android Studio](https://developer.android.com/studio/gemini/journeys)
- Agent-run journeys start with "Android Studio Rabbit 3"; in Rabbit 2 and earlier Journeys ran as AGP test suites (AGP 9.0.0+). Google says the CLI lets you "deploy Journeys in your CI/CD". (fetched) — [Journeys for Android Studio](https://developer.android.com/studio/gemini/journeys), [Android CLI Journeys](https://developer.android.com/tools/agents/android-cli/journeys)

Maestro on Android
- Maestro reads Android through the accessibility layer and says it "prioritizes text-based matching and semantics over testTag for refactoring resilience"; it can target `contentDescription` via `tapOn: description:` and uses resource IDs "when provided". The page does not mention `testTagsAsResourceId`. (fetched) — [Maestro: Android Jetpack Compose](https://docs.maestro.dev/platform-support/android-jetpack-compose)
- Maestro MCP: started with `maestro mcp` over stdio (`claude mcp add maestro -- maestro mcp`); tools are `list_devices`, `inspect_screen` (view hierarchy "as compact JSON"), `take_screenshot`, `run`, `cheat_sheet`, `open_maestro_viewer`, and three cloud tools. `list_devices` covers "Android emulators, iOS simulators, and Chromium for web". The page says nothing about tokens or Compose. (fetched) — [Maestro MCP docs](https://docs.maestro.dev/get-started/maestro-mcp)

mobile-mcp (mobile-next)
- "Accessibility-first": reads the native accessibility tree and falls back to screenshot + coordinates; the README says the primary path needs no vision model and no image tokens, and calls it "fast and cheap" without figures (vendor claim). 35 tools including list elements, tap, swipe, screen recording start/stop, open URL, clear app data, device logs and crash reports. Supports Android emulator/real device via adb and iOS simulator/real device. Built on `mobilecli`. 11.0k stars. No Compose mention. (fetched) — [mobile-next/mobile-mcp](https://github.com/mobile-next/mobile-mcp)

### Inferences
- For Compose on Android, `testTag` appears in a uiautomator-style dump as `resource-id` only when the app sets `testTagsAsResourceId = true`; since both Android CLI `layout` and Maestro key on `text`, `content-desc` and `resource-id`, a harness convention of "every interactive element has a testTag, root sets testTagsAsResourceId" would make all three tools address the same identifiers. This is from my prior knowledge of Compose, not confirmed by a page read in this session.
- Journeys are an evidence format and an exploration script, not a regression gate: every run spends model tokens and the verdict is the model's. The report layout (per-action status, commands, screenshot links) is worth copying for `tack device` evidence regardless of whether journeys are used.
- The "wait a few seconds and retry" advice in Google's own skill shows the CLI has no built-in wait-for-element at the prose level; `layout` waiting for idle (default, unless `--no-idle`) and `input scroll` "until a target element appears" are the only synchronisation primitives documented.

### Gaps
- Not researched in this session (budget): Appium MCP, Firebase Test Lab, Gradle Managed Devices behaviour, Espresso/compose ui-test on managed devices, Maestro Studio specifics. No sourced claims are made about them here.
- No source states how Android CLI `layout` renders Compose testTags, and no release date or version for the Android CLI was visible on the pages read.
- No measured time per `layout` call, tokens per layout dump, or journey pass-rate variance was found.

## iOS simulator: tools and Compose Multiplatform compatibility

### Takeaway
Officially, Compose Multiplatform maps `testTag` to `accessibilityIdentifier` and exposes semantics to XCTest, but the tree is only synchronised when accessibility services are running, and community reports of missing or collapsed elements persist. XcodeBuildMCP (renamed MobileBuildMCP, now under Sentry) has the richest agent loop on the simulator; none of the iOS tools documents Compose support.

### Cited Findings

Compose Multiplatform iOS accessibility
- "Properties such as `testTag` correctly map to native accessibility properties such as `accessibilityIdentifier`. This makes semantic data from Compose Multiplatform available to Accessibility Services and the XCTest framework." (fetched, JetBrains) — [Compose iOS accessibility](https://kotlinlang.org/docs/multiplatform/compose-ios-accessibility.html)
- Default behaviour: "The iOS accessibility tree is synchronized with the UI only when Accessibility Services are running." The page documents `AccessibilitySyncOptions.Always` for testing, and also says that in 1.8.0 the option "has been removed as the accessibility tree is synchronized lazily and no longer requires additional configuration". The page keeps both statements, so which applies depends on the version. (fetched) — [Compose iOS accessibility](https://kotlinlang.org/docs/multiplatform/compose-ios-accessibility.html)
- Community reports (Kotlin Slack, mostly Compose 1.7.x to 1.8 era, so dated): Maestro worked better than raw XCUITest for Compose on iOS; there is no iOS equivalent of `testTagsAsResourceId`; Appium Inspector showed only nested generic elements on iOS even with `contentDescription`; one developer found the simulator buggy for accessibility and recommended a real device. (search summary) — [integration testing thread](https://slack-chats.kotlinlang.org/t/26981930/are-there-any-recommended-approaches-for-integration-testing), [accessibility ids thread](https://slack-chats.kotlinlang.org/t/18838186/is-there-support-for-accessbility-id-s-on-compose-ios-i-m-im?t=v2), [Appium thread](https://slack-chats.kotlinlang.org/t/27135503/hey-all-wave-we-are-working-on-e2e-tests-using-appium-for-a-), [a11y example thread](https://slack-chats.kotlinlang.org/t/23451964/hello-does-anyone-have-a-working-example-of-app-accessibilit)
- A reported issue (cited as CMP-7024) says a `testTag` on a clickable `Card` stopped its child text being exposed as labels on iOS; a reported workaround is adding `Modifier.semantics { contentDescription = ... }` next to `testTag`. (search summary; issue not opened) — [Appium thread](https://slack-chats.kotlinlang.org/t/27525945/hey-all-wave-we-are-working-on-e2e-tests-using-appium-for-a-)
- Maestro's iOS docs call `accessibilityIdentifier` the most reliable selector, mapped to its `id` selector; they do not cover Compose on iOS. (search summary) — [Maestro iOS UIKit](https://docs.maestro.dev/get-started/supported-platform/ios/uikit)

XcodeBuildMCP / MobileBuildMCP
- Renamed in 2.7.1: "Renamed the project from XcodeBuildMCP to MobileBuildMCP"; it moved to the getsentry GitHub organisation in 2.0.7. Releases 2.5.0 to 2.7.1 are undated in the changelog; the nearest dated entry is 2.0.5 on 2026-02-10. (fetched) — [MobileBuildMCP changelog](https://raw.githubusercontent.com/getsentry/MobileBuildMCP/main/CHANGELOG.md)
- 2.6.0: "UI automation now hands your agent reusable context instead of just confirming an action ran" — after tap/swipe/type/wait/batch the result includes a compact foreground UI snapshot with stable element references and a screen hash; adds `wait_for_ui`, `batch`, `drag`; `snapshot_ui` returns element refs; opt-in `XCODEBUILDMCP_HEADLESS_LAUNCH` avoids stealing macOS focus. (fetched) — [MobileBuildMCP changelog](https://raw.githubusercontent.com/getsentry/MobileBuildMCP/main/CHANGELOG.md)
- 2.7.0: "UI automation tools now work fully with Xcode 27 simulators through Device Hub", with the Simulator.app path kept for earlier Xcode. UI automation uses a bundled AXe binary (1.7.0 as of 2.5.2). 2.0.0 added a first-class CLI and proxying of Xcode 26.3's MCP bridge tools; 2.5.0 added `--output text|json|jsonl|raw`; 1.14.0 added simulator video capture. (fetched) — [MobileBuildMCP changelog](https://raw.githubusercontent.com/getsentry/MobileBuildMCP/main/CHANGELOG.md)
- UI automation is off by default and enabled in `.xcodebuildmcp/config.yaml`; taps take an `elementRef` from the latest `snapshot_ui` or `wait_for_ui`. (search summary) — [tap tool manifest](https://cdn.jsdelivr.net/npm/xcodebuildmcp@2.6.2/manifests/tools/tap.yaml), [tools reference](https://glama.ai/mcp/servers/@cameroncooke/XcodeBuildMCP/blob/db9d7d0b6dfe98f1e508a8fc1bd50840c2920eb7/docs/TOOLS.md)

ios-simulator-mcp (joshuayoes)
- 17 tools on top of Facebook idb (`idb_companion` + `fb-idb`): `ui_describe_all` (accessibility info for the whole screen), `ui_find_element` (by label or unique ID), `ui_describe_point`, coordinate-based `ui_tap`/`ui_swipe`, `ui_view` (compressed screenshot), `screenshot`, `record_video`/`stop_recording` (via simctl, HEVC), `open_url`, app install/launch/terminate. Output goes to `~/Downloads` unless `IOS_SIMULATOR_MCP_DEFAULT_OUTPUT_DIR` is set. Versions before 1.3.3 had command-injection issues. 2.2k stars. (fetched) — [ios-simulator-mcp](https://github.com/joshuayoes/ios-simulator-mcp)

mobile-mcp on iOS
- iOS simulator support needs "Xcode + a booted simulator (`xcrun simctl`)"; simulators use `mobilecli`. (fetched) — [mobile-next/mobile-mcp](https://github.com/mobile-next/mobile-mcp)

Apple's Xcode MCP
- Xcode 26.3 (February 2026) ships an MCP server reached through `xcrun mcpbridge`; Xcode must be running with a project open and "Allow external agents" enabled; Cursor's docs count 20 built-in tools in five categories. (search summary) — [Apple newsroom](https://www.apple.com/gr/newsroom/2026/02/xcode-26-point-3-unlocks-the-power-of-agentic-coding/), [Cursor Xcode integration](https://cursor.com/docs/integrations/xcode), [InfoQ](https://infoq.com/news/2026/02/xcode-26-3-agentic-coding)

### Inferences
- The "tree only syncs when accessibility services are running" rule is the most likely explanation for intermittently empty trees under external drivers: an XCUITest/WebDriverAgent/AXe/idb client is what turns the tree on, and the first query can race the first sync. A harness should treat "empty or generic tree on first read" as a retry condition with a bound, not as evidence the screen is empty.
- All four iOS drivers (AXe in MobileBuildMCP, idb in ios-simulator-mcp, mobilecli in mobile-mcp, XCUITest under Maestro) read the same UIKit accessibility tree, so Compose compatibility is decided by Compose's a11y bridge rather than by the driver. Tool choice on iOS should be made on loop ergonomics (refs, wait-for, batch, headless), where MobileBuildMCP 2.6+ is ahead on paper.
- Tagging convention that follows from the reports: give interactive elements both a `testTag` and a visible text or `contentDescription`, and avoid putting the tag on a clickable container whose children must be read separately.
- Apple's bridge appears aimed at build/test/project operations inside Xcode; I found nothing indicating it drives simulator UI.

### Gaps
- Whether Apple's Xcode MCP exposes simulator UI interaction, and what "Device Hub" in Xcode 27 is, were not confirmed from an Apple source.
- No current (Compose Multiplatform 1.10 to 1.12) report on whether the iOS a11y gaps above are fixed; the community threads are older and undated in the summaries.
- idb maintenance status, `xcrun simctl` capability list, and Maestro-on-iOS behaviour with Compose were not checked against primary sources.
- No boot-time figures for iOS simulators on Apple Silicon were found.

## Desktop Compose: Hot Reload MCP, ui-test, headless screenshots

### Takeaway
The Compose Hot Reload MCP now exposes 16 tools that act on semantic node IDs rather than coordinates, plus `status`, `get_ui_error`, `get_logs`, `restart` and `reset_ui`, which are the watchdog primitives the previous experiment lacked. It is still experimental and JVM-only; deterministic desktop checks belong in `runComposeUiTest` on the JVM target.

### Cited Findings
- Compose Multiplatform 1.12.0 announced the server: "Compose Hot Reload now ships with an experimental Model Context Protocol (MCP) server ... agents can trigger reloads, take screenshots, inspect the semantic tree, simulate clicks and input, and read application logs". Page dated 15 October 2026; the JetBrains blog URL places the release in August 2026. (fetched / search summary) — [What's new in Compose Multiplatform 1.12](https://kotlinlang.org/docs/multiplatform/whats-new-compose-112.html), [JetBrains blog](https://blog.jetbrains.com/kotlin/2026/08/compose-multiplatform-1-12-0/)
- "the MCP server is in experimental status and available since the 1.2.0-alpha01 version of Compose Hot Reload"; CHR 1.2.0-alpha02+ requires Compose Multiplatform 1.10.0+. (fetched) — [compose-hot-reload README](https://github.com/JetBrains/compose-hot-reload)
- Started through Gradle: `./gradlew :app:hotMcpServerJvm` (task name follows the JVM target, e.g. `hotMcpServerDesktop`); the client config example runs `./gradlew --no-daemon --quiet --console=plain hotMcpServer`. "The server does not require a running application" and connects once the app launches. Reload tasks cannot be combined with `--autoReload`/`--auto`. (fetched) — [compose-hot-reload README](https://github.com/JetBrains/compose-hot-reload)
- Tools: `status` (connection, reload state, `lastErrorDetails`, `uiErrorWindows`), `reload`, `await_reload`, `list_windows`, `get_ui_error`, `get_logs` (default 200 lines), `take_screenshot`, `get_semantic_tree` (JSON with "component roles, names, descriptions, states, and bounds"), `click`, `long_click`, `type_text`, `scroll`, `scroll_to_index`, `resize_window`, `restart`, `reset_ui` (drops all `remember`-ed state). `reload`, `await_reload` and `restart` take `timeout_seconds` (default 60). (fetched) — [compose-hot-reload README](https://github.com/JetBrains/compose-hot-reload)
- Interaction is by `nodeId` and gated on semantics: `click` requires the node to expose `onClick`, `type_text` requires `editableText`, `scroll` requires `ScrollBy`. Without `window_id` a tool acts on the first registered window, and closing that window changes which one is "first". Several tools may return "reloading" or `{"reconnected": false}`, in which case the agent should poll `status`. (fetched) — [compose-hot-reload README](https://github.com/JetBrains/compose-hot-reload)
- User reports: the agent connected only when the app was launched with Compose Hot Reload, and `status` showed `"connected": false` during one run. (search summary) — [Kotlin Slack thread](https://slack-chats.kotlinlang.org/t/34251662/does-anyone-use-the-compose-hot-reload-mcp-server-with-claud)
- Previews are not served: a maintainer said the server "can be extended to work with Previews as well". (search summary) — [Kotlin Slack thread](https://slack-chats.kotlinlang.org/t/33342261/who-is-successfully-using-compose-previews-as-feedback-for-a)
- Roborazzi lists Compose Multiplatform iOS and Desktop/JVM as supported and marks both experimental; desktop uses `roborazzi-compose-desktop`, iOS uses `roborazzi-compose-ios` (since v1.13.0) with `onRoot().captureRoboImage(this, filePath = "ios.png")`. (search summary) — [Roborazzi: Compose Multiplatform](https://takahirom.github.io/roborazzi/compose-multiplatform.html)
- Third-party desktop drivers exist but were not verified: `claude-in-mobile` (macOS-only desktop target for Compose Desktop) and `cmp-bridge` (desktop JVM and wasmJs). (search summary) — [claude-in-mobile](https://glama.ai/mcp/servers/@AlexGladkov/claude-in-mobile/blob/af6915dd73e77ef2ea676ce543610aae1121e25e/README.md), [cmp-bridge](https://klibs.io/project/CRamsan/cmp-bridge)

### Inferences
- The 400-click loop maps onto documented behaviour: a click on a node whose window is reloading or disconnected returns a non-failure status rather than an error. A `tack ui` watchdog can be built from primitives that now exist: check `status` before and after each action, compare the semantic tree (or a hash of it) across the action, cap identical consecutive actions, and escalate through `get_ui_error` → `reset_ui` → `restart` instead of clicking again.
- Because `click` needs a `nodeId` from `get_semantic_tree`, every interaction costs at least one tree read; the README gives no tree size or filtering option, so token cost per step is unknown and worth measuring in the experiment.
- Launching the MCP server through `./gradlew` means each agent session pays Gradle start-up, and the hand-written stdio client the reader built is still needed unless the agent harness speaks MCP natively.

### Gaps
- No source for macOS accessibility-based drivers or computer-use style agents against Compose Desktop windows; not researched.
- Paparazzi and Compose Preview Screenshot Testing were not researched in this session.
- The proandroiddev article "I Gave My AI Agent Eyes Inside a Real Compose App" returned 403, so its experience report could not be used — [link](https://proandroiddev.com/i-gave-my-ai-agent-eyes-inside-a-real-compose-app-e7d4546417f8).
- The README links a known-limitations document that I did not read.

## Web: Playwright MCP vs Playwright CLI vs Chrome DevTools MCP vs agent-browser

### Takeaway
All four work from an accessibility snapshot with element refs, and Microsoft itself points coding agents at the CLI. The large token gaps quoted in early-2026 blog posts are contested: a July 2026 same-task test found Playwright MCP and CLI within a few thousand tokens of each other. Playwright's planner/generator/healer agents are the only first-party path from exploration to committed tests.

### Cited Findings
- Playwright MCP defaults to "structured accessibility snapshots, bypassing the need for screenshots or visually-tuned models"; coordinate mouse tools are opt-in via `--caps=vision`. `--snapshot-mode` is `full` or `none`; `browser_snapshot` accepts `filename` (save to file instead of returning it), `depth` and `boxes`. Other opt-in caps: `pdf`, `devtools` (tracing, video), `testing` (verification and locator tools), `network`, `storage`. `browser_start_video` writes `video-{timestamp}.webm`. `--codegen` emits typescript/python/java/csharp. (fetched) — [microsoft/playwright-mcp](https://github.com/microsoft/playwright-mcp)
- Microsoft's own guidance in that README: "If you are using a coding agent, you might benefit from using the CLI+SKILLS instead" and "CLI invocations are more token-efficient". (fetched, vendor) — [microsoft/playwright-mcp](https://github.com/microsoft/playwright-mcp)
- Independent-ish test (Checkly, article dated July 30, 2026; author works for a vendor with its own CLI and MCP): same shop task run three times per setup in fresh Claude Code sessions — MCP 48k to 50k tokens of context, CLI 45k to 48k. Conclusion: "There's no big difference in using CLIs or MCPs these days", attributed to on-demand loading of MCP tool definitions and Playwright MCP writing snapshots to disk. Versions and model not stated. (fetched) — [Checkly](https://www.checklyhq.com/blog/mcp-vs-cli-token-efficiency/)
- Contradicting blog figures: about 114K tokens per task with MCP vs 27K with the CLI (about $0.34 vs $0.08 on Claude Sonnet), and "4-100x" lower usage for the CLI. These posts mostly predate the MCP changes Checkly describes. (search summary) — [morphllm](https://morphllm.com/playwright-mcp), [Better Stack](https://betterstack.com/community/guides/ai/playwright-cli-vs-mcp-browser/); contradicted by [Checkly](https://www.checklyhq.com/blog/mcp-vs-cli-token-efficiency/)
- Tool-definition overhead reported by compiled comparisons: about 13.7k tokens for Playwright MCP, 17k to 19k for Chrome DevTools MCP, 0 for agent-browser (a CLI). (search summary; third-party, methodology unknown) — [browser automation MCP report](https://mintlify.com/shanraisshan/claude-code-best-practice/reports/browser-automation-mcp)
- Chrome DevTools MCP: records performance traces, analyses network requests, reads console messages with source-mapped stack traces; `--slim` "exposes a reduced set of tools"; ships a CLI (`chrome-devtools take_screenshot 1 --filePath screenshot.png`); `--headless` and `--isolated` flags. 60k stars. (fetched) — [chrome-devtools-mcp](https://github.com/ChromeDevTools/chrome-devtools-mcp)
- agent-browser (Vercel Labs): "`snapshot` returns the page as compact text with a ref such as `@e1` for each element"; `snapshot -i` returns interactive elements only; a CLI talks to a per-session background daemon over CDP; has `screenshot`, `diff` and `record` commands; can "drive Mobile Safari in the iOS Simulator". The README gives no token figures. 54.9k stars. (fetched) — [vercel-labs/agent-browser](https://github.com/vercel-labs/agent-browser)
- Playwright test agents: planner "explores your app and produces a test plan" as Markdown in `specs/`; generator turns the plan into Playwright tests under `tests/`; healer replays failing steps, patches, and re-runs "until it passes or guardrails stop the loop", yielding "A passing test, or a skipped test if the healer believes that functionality is broken". Installed with `npx playwright init-agents --loop=<vscode|claude|codex|opencode>`; a `seed.spec.ts` provides the starting `page` context. (fetched) — [Playwright test agents](https://playwright.dev/docs/test-agents)
- Compose-for-web caveat (only relevant if a Compose/Wasm target is added; the planned web target is SSR): Playwright reportedly did not support Compose Wasm content, and a May 2026 draft fix addressed a 0×0 accessibility container on Kotlin/Wasm that hid content from hit-test tools. (search summary) — [Kotlin Slack](https://slack-chats.kotlinlang.org/t/34122294/so-tried-the-new-playwright-testing-doesn-t-seem-to-support-), [compose-multiplatform-core PR 3035](https://git.huazai-net.workers.dev/JetBrains/compose-multiplatform-core/pull/3035)

### Inferences
- For an SSR web target the browser is the cheapest and most reliable surface of the four platforms: real DOM, first-party snapshot refs, built-in video and trace, and a generator that emits ordinary Playwright tests. It is the natural place to prove the record-then-replay pattern before applying it to devices.
- Token cost per task now depends more on whether snapshots are returned inline or written to disk than on MCP vs CLI. A harness verb that always saves snapshots to a file and returns a path plus a short diff would capture most of the saving with any of the four tools.
- The healer's "skip if it believes the functionality is broken" outcome is a gate hazard: in a harness, a skipped test must count as a failure, or the healer can turn a regression into a pass.
- Chrome DevTools MCP is complementary rather than competing: it is the one that adds console, network and performance evidence.

### Gaps
- No single benchmark runs all four tools on one task; no measured time per interaction or flake rate for any of them.
- Playwright CLI's own README was not fetched; its snapshot-to-disk behaviour is known here only from Microsoft's MCP README and blog summaries.
- The Playwright version that introduced test agents is not stated on the docs page.

## Cross-platform flows: one definition for Android + iOS + web? Common-code UI tests

### Takeaway
Maestro YAML is the only single flow format that officially spans Android, iOS and web, but web is Beta and Chromium-only and there is no desktop-app target. Compose Multiplatform's common `runComposeUiTest` covers Android, iOS simulator, JVM desktop and Wasm from one source set; it is still Experimental and I found no flake-rate data for iOS.

### Cited Findings
- Maestro web support is in Beta and Chromium-based; the same commands (`tapOn`, `inputText`, `assertVisible`) and YAML syntax apply on web; `maestro -p web studio` opens Studio for web. (search summary of official docs) — [Maestro web browsers](https://docs.maestro.dev/get-started/supported-platform/web-browser), [Maestro desktop browser](https://docs.maestro.dev/platform-support/web-desktop-browser)
- Maestro MCP device list is "Android emulators, iOS simulators, and Chromium for web"; no desktop application target is mentioned. (fetched) — [Maestro MCP docs](https://docs.maestro.dev/get-started/maestro-mcp)
- Compose common tests: "implemented using the same finders, assertions, actions, and matchers as the Jetpack Compose testing API", called through `runComposeUiTest` rather than a JUnit rule; "The API is Experimental. It may change in the future." Dependency shown is `org.jetbrains.compose.ui:ui-test:1.12.2` in `commonTest`. (fetched) — [Testing Compose Multiplatform UI](https://kotlinlang.org/docs/multiplatform/compose-test.html)
- Run commands: `:shared:iosSimulatorArm64Test`, `:shared:connectedAndroidTest`, `:shared:jvmTest`, `:shared:wasmJsTest`. Android needs `withDeviceTestBuilder { sourceSetTreeName = "test" }`, the AndroidJUnitRunner, `ui-test-junit4-android` and `ui-test-manifest`, and an `androidDeviceTest` directory with a manifest. "Currently, you cannot run common Compose Multiplatform tests using `android (local)` test configurations". (fetched) — [Testing Compose Multiplatform UI](https://kotlinlang.org/docs/multiplatform/compose-test.html)
- A `runComposeUiTest` v2 API for non-Android targets arrived with Compose Multiplatform 1.11; the non-`.v2` package is deprecated from 1.11-beta02. (search summary) — [DEV: UI testing in Compose Multiplatform](https://dev.to/kmpbits/clean-lap-ui-testing-in-compose-multiplatform-1e6g)
- Stability reports: tests "stopped working" for one user after upgrading 1.8.2 → 1.9.0 while another ran 1.9.1 fine; an older desktop report says `waitFor` "would just hang forever" before an update made it fail with a timeout. (search summary; anecdotal) — [1.9.0 thread](https://slack-chats.kotlinlang.org/t/32633688/hi-team-when-i-upgraded-to-compose-multiplatform-1-9-0-from-), [desktop wait thread](https://slack-chats.kotlinlang.org/t/27001531/anyone-else-having-issue-with-wait-on-desktop-tests-https-ko?t=v2)

### Inferences
- The two cross-platform options test different things. `runComposeUiTest` hosts a composable in a test scene: no real app launch, navigation host, permissions, deep links or backend, but it is in-process, needs no accessibility bridge and is the same code on four targets. Maestro drives the installed app through the OS accessibility layer, so it does exercise the real app but inherits the iOS a11y-sync problems.
- A workable split for a KMP + Ktor app: common `runComposeUiTest` for per-screen behaviour on all targets (deterministic gate), one small Maestro suite shared by Android and iOS for launch-to-backend smoke flows, Playwright for the SSR web. Desktop has no black-box flow runner, so the Hot Reload MCP stays exploratory there.
- The iOS presenter test that was flaky for four slices is consistent with the upgrade-sensitivity in the community threads, but nothing found here explains it; pinning Compose and Kotlin versions per experiment and using the v2 test API are the only sourced mitigations.

### Gaps
- No documented example of one Maestro flow file running unchanged on Android, iOS and web for a Compose app; selector differences (resource-id vs accessibilityIdentifier vs DOM) make this doubtful without text-based selectors.
- No flake rates for `iosSimulatorArm64Test` UI tests; GitHub issue [#4805](https://de.github.com/JetBrains/compose-multiplatform/issues/4805) surfaced in search but was not read.
- Whether common UI tests on iOS run headless without a booted simulator window, and their wall-clock cost, was not found.

## Patterns for cheap, trustworthy agent verification

### Takeaway
The tools now converge on the same loop shape — structured snapshot with element refs, action returns the new snapshot, wait-for and batch primitives, files written to disk — and the first-party examples (Journeys reports, Playwright agents) show how to turn exploration into artifacts. Most process patterns the reader listed are supported only indirectly by tool features; I found little direct evidence on their effect.

### Cited Findings
- Action-returns-state: MobileBuildMCP 2.6.0 returns "a compact snapshot of the foreground UI with stable element references and a screen hash" after each action, and adds `wait_for_ui` and `batch`. (fetched) — [MobileBuildMCP changelog](https://raw.githubusercontent.com/getsentry/MobileBuildMCP/main/CHANGELOG.md)
- Structure first, pixels second: Android CLI ("Use `layout` as a primary means", `screen capture` secondary), Playwright MCP ("Use browser_snapshot for actions by default"), mobile-mcp ("Accessibility-first"). (fetched) — [Android CLI skill](https://developer.android.com/agents/skills/devtools/android-cli/skill), [playwright-mcp](https://github.com/microsoft/playwright-mcp), [mobile-mcp](https://github.com/mobile-next/mobile-mcp)
- Keep large output out of context: Playwright MCP `browser_snapshot filename`, Android CLI `layout -o`, default layout filtering to elements with content or interactivity, agent-browser `snapshot -i`. (fetched) — [playwright-mcp](https://github.com/microsoft/playwright-mcp), [Android CLI skill](https://developer.android.com/agents/skills/devtools/android-cli/skill), [agent-browser](https://github.com/vercel-labs/agent-browser)
- Exploration to replayable test: Playwright planner → `specs/*.md` → generator → `tests/` → healer; Playwright MCP `--codegen`; Maestro MCP `run` executes YAML flows the agent writes. (fetched) — [Playwright test agents](https://playwright.dev/docs/test-agents), [playwright-mcp](https://github.com/microsoft/playwright-mcp), [Maestro MCP docs](https://docs.maestro.dev/get-started/maestro-mcp)
- Evidence format: the Journeys report template records, per action, pass/fail, the exact adb commands, a comment and a screenshot link, and leaves unevaluated actions unmarked when a run stops early. (fetched) — [Android CLI skill](https://developer.android.com/agents/skills/devtools/android-cli/skill)
- Video evidence is available on every surface: Playwright MCP `browser_start_video`, ios-simulator-mcp `record_video` (simctl), mobile-mcp screen recording, agent-browser `record`, MobileBuildMCP simulator video capture. (fetched) — [playwright-mcp](https://github.com/microsoft/playwright-mcp), [ios-simulator-mcp](https://github.com/joshuayoes/ios-simulator-mcp), [mobile-mcp](https://github.com/mobile-next/mobile-mcp), [agent-browser](https://github.com/vercel-labs/agent-browser), [MobileBuildMCP changelog](https://raw.githubusercontent.com/getsentry/MobileBuildMCP/main/CHANGELOG.md)
- Resettable state and deep links: mobile-mcp has "clear app data" and "open URLs"; ios-simulator-mcp has `open_url` (equivalent to `xcrun simctl openurl`); Hot Reload MCP has `reset_ui` and `restart`. (fetched) — [mobile-mcp](https://github.com/mobile-next/mobile-mcp), [ios-simulator-mcp](https://github.com/joshuayoes/ios-simulator-mcp), [compose-hot-reload](https://github.com/JetBrains/compose-hot-reload)
- Stall handling: Journeys stop and fail when the app "exits, crashes, or freezes"; Hot Reload MCP tools carry `timeout_seconds` and tell the agent to poll `status` on "reloading". (fetched) — [Android CLI skill](https://developer.android.com/agents/skills/devtools/android-cli/skill), [compose-hot-reload](https://github.com/JetBrains/compose-hot-reload)
- Headless and focus: MobileBuildMCP `XCODEBUILDMCP_HEADLESS_LAUNCH` avoids stealing macOS focus; Android CI practice is `-no-window` with a cached AVD snapshot. (fetched / search summary) — [MobileBuildMCP changelog](https://raw.githubusercontent.com/getsentry/MobileBuildMCP/main/CHANGELOG.md), [android-emulator-runner](https://github.com/ReactiveCircus/android-emulator-runner)
- Device-free rendering as the cheapest visual check: `android preview render` produces PNGs and component-tree JSON "without a device or an IDE"; Roborazzi offers experimental desktop and iOS capture. (fetched / search summary) — [Android CLI skill](https://developer.android.com/agents/skills/devtools/android-cli/skill), [Roborazzi](https://takahirom.github.io/roborazzi/compose-multiplatform.html)

### Inferences
- A layered gate follows from the evidence: (1) common `runComposeUiTest` and preview/Roborazzi renders with no device; (2) recorded deterministic flows (Maestro YAML, Playwright tests) on a booted emulator, simulator and browser; (3) agent exploration with MCP tools only when a slice adds a new flow or a gate fails, with the result committed as a new flow. Layer 3 is the only one that costs model tokens per step.
- The loop-of-400-clicks failure is a missing-invariant problem that tools do not solve on their own: a screen hash (MobileBuildMCP) or semantic-tree hash that does not change after N actions should abort the verb with a failure, in line with the reader's rule that the exit status is the outcome.
- Evidence lost in build directories is a path problem with ready knobs: every tool above accepts an output directory or filename, so a verb can force artifacts into a tracked evidence folder keyed by slice or commit, with a Journeys-style markdown index.
- Agent-evaluated assertions (Journeys) are appropriate for an evaluator agent separate from the implementer, since the verdict is a model judgement; deterministic flows are appropriate for the implementer's own gate. I found no source that measures this separation.

### Gaps
- No sources were found or sought on visual diffing thresholds, seeded backends, parallel emulators, or evaluator/implementer separation specific to device verification; these remain the reader's hypotheses, not sourced findings.
- No published account of an agent harness storing screenshots or video with commits was found.

## Reported numbers: time per interaction, tokens per snapshot, flake rates, boot times

### Takeaway
Hard numbers are scarce and mostly from vendors. The only same-task measurement found is for web (45k to 50k tokens per task for either Playwright interface); for mobile there is one heuristic vendor estimate and no flake rates at all.

### Cited Findings
- Web, per task: Playwright MCP 48k to 50k vs Playwright CLI 45k to 48k tokens of context, three runs each, Claude Code, July 2026. — [Checkly](https://www.checklyhq.com/blog/mcp-vs-cli-token-efficiency/)
- Web, older and contradicting: about 114K (MCP) vs 27K (CLI) tokens per task. (search summary) — [morphllm](https://morphllm.com/playwright-mcp); contradicted by [Checkly](https://www.checklyhq.com/blog/mcp-vs-cli-token-efficiency/)
- Web, tool-definition overhead: Playwright MCP about 13.7k tokens, Chrome DevTools MCP 17k to 19k. (search summary) — [browser automation MCP report](https://mintlify.com/shanraisshan/claude-code-best-practice/reports/browser-automation-mcp)
- Mobile, per step: a vendor page for "Podium MCP" reports about 3,117 tokens per step for an accessibility-tree loop vs about 16,557 for a screenshot loop, described by the vendor as heuristic chars-per-token estimates, not measured counts. (search summary; vendor, unverified) — [podium-mcp](https://images.glama.ai/mcp/servers/hoainho/podium-mcp)
- Android emulator: booting and saving a snapshot took "~50 seconds on each CI run" for Gradle Managed Devices before snapshot caching (host hardware not stated). (search summary) — [android-test PR 2115](https://www.github.com/android/android-test/pull/2115)
- Android emulator on Apple Silicon: a third-party tool's README claims restore from a saved snapshot in under two seconds (about 1.5 s). (search summary; vendor-style claim, unverified) — [avdslim wiki](https://github.com/kdbhalala/avdslim/wiki)
- Playwright MCP video with `cursor` enabled "paces actions by 800ms", a floor on interaction speed when recording that way. (fetched) — [playwright-mcp](https://github.com/microsoft/playwright-mcp)
- Hot Reload MCP default timeouts are 60 seconds for `reload`, `await_reload` and `restart`. (fetched) — [compose-hot-reload](https://github.com/JetBrains/compose-hot-reload)

### Inferences
- Since nothing comparable exists for mobile or desktop, the planned experiment can produce the missing numbers itself: tokens per snapshot per tool, seconds per interaction, cold boot vs snapshot restore on the reader's machine, and flake rate per layer over repeated runs of the same flow.
- The rough 5x gap between tree-based and screenshot-based steps in the one mobile estimate matches the direction every vendor argues, but the size of the gap is unverified.

### Gaps
- No flake rates for Maestro, XCUITest, compose ui-test on iOS, or any MCP driver against Compose Multiplatform.
- No time-per-interaction figures for Android CLI, MobileBuildMCP, mobile-mcp, Maestro MCP or the Hot Reload MCP.
- No iOS simulator boot times on Apple Silicon; no independently measured Android cold-boot time on Apple Silicon.
- Maestro's own "Maestro vs Appium: The Benchmark" post surfaced in search but was not read — [link](https://maestro.dev/blog/maestro-vs-appium-the-benchmark).
