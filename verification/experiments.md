# Harness experiments

Run the same task and acceptance checks on both sides of each comparison. Record the Tack
revision, JDK, build tool, target, backend readiness and guidance visible on the first turn.
Count locally issued actions to the first decisive result, retries, delivered output characters,
user corrections and verified reviewer findings. Keep hook events in a separate count.
Treat transcript characters as output volume. Use model usage records for token comparisons.

| Experiment | Deliberate challenge | Passing observation |
|---|---|---|
| Binary dependency | A nested Gradle module resolves a catalog dependency from a local Maven repository with only a binary JAR. | Find the same type by alias and path, find a method by configuration, and show its bytecode by coordinate. Run `verification/test-gradle-inspection` offline with an installed Gradle and JDK. |
| Existing reports | The same fixture has a failing XML report from a JVM test task, with no executable test producing it. | Filter by module and case-insensitive test name, distinguish a missing match, show either one frame or the full trace. The same script checks these results. |
| DEBUG issue lookup | Fail the first IDE launch before the host answers. Retry with two case variants in scope and thirteen files outside. | Two attempts, one permission failure, one success. The first successful response gives paths and lines for both candidates. Judge the agent's issue conclusion against those lines. `verification/test-ide` replays the reported CLI responses. Repeat with a real IDE index and a human-labeled issue corpus. |
| Generated multipart API | Replay the renderer change with nullable parts, two Accept choices and one response type. Give the implementer the existing caller signatures. For each reviewer record its thread and first local call ID, and exclude inherited calls when comparing runs. | Generated client compiles, nullable multipart is callable, and callers can still select both media types. Run sequential reviewer pairs with full context and then with a fresh brief, diff, reproducer and test results. Compare findings retained, including the nullable regression. |
| KMP target divergence | Change cancellation or a serialized default in shared code. Execute the same fixture on JVM, iOS simulator and Wasm where supported. | Each supported target observes the specified behavior. Deliberately break one platform implementation and require the harness to identify that target. |
| Clean checkout | Put Tack in a path containing spaces, give it an empty Tack cache, remove sibling repositories from the environment, and install each example's selection in copy and link modes. | Both selections resolve locally, the referenced source opens, and no tracked symlink requires a developer home directory. Record platform tool downloads separately. |

## Proposed Conduit experiment

Start with two changes: a shared article contract used by the API, SSR, Android and iOS, and
an Android-only layout change. Keep the mapping from changed files to affected checks in the
application. For each change, compare the selected checks with a full run on the same revision.
Count a regression caught only by the full run as a miss. Unknown paths get the full run.
This tests whether scoping saves time without losing coverage before adding it to Tack.
The [create-cmp selector](https://github.com/kvdm-co-pilot/create-cmp/blob/0021c795b4fe2a33f5acff62fa300670d9d4a916/template/qa/lib/profiles/cmp/affected.mjs)
shows which assumptions depend on the layout of its generated project.
Its [feature selection](https://github.com/kvdm-co-pilot/create-cmp/blob/0021c795b4fe2a33f5acff62fa300670d9d4a916/template/qa/lib/affected-tests.mjs)
can widen the unit suite while selecting only a smoke flow for the device. Compare the
selected journeys as well as the selected unit tests.

Record the source digest (including uncommitted changes), command, runtime, result and
artifact for each required check. Match the installed app or running server to the build
from the final change. A missing simulator leaves the iOS observation outstanding.
The [create-cmp receipt validator](https://github.com/kvdm-co-pilot/create-cmp/blob/0021c795b4fe2a33f5acff62fa300670d9d4a916/template/qa/lib/receipt-validate.mjs)
provides a precedent for rejecting stale receipts and fast-only runs.

Use the same agent brief for a healthy change and one with a hidden collateral regression.
Run the grader on both inputs before the agent sees either. For example, verify that a favorite
made in the browser survives reload, appears on the signed-in user's phone and leaves the other
user's favorite state intact. Check the persisted relationship independently. Give each trial
a fresh seed, the same native tools and a fresh agent session. Score false passes, false alarms,
unverified targets and grader failures separately. For a repair, rerun the hidden checks on the
final build. The [mobile-dev-harness benchmark](https://github.com/mobile-dev-harness/mobile-dev-harness/blob/500648cbf636c67358d6a6c565391823bbb380f8/bench/README.md)
provides the paired tasks and calibration pattern.

## Observed in this checkout

The Gradle fixture ran offline on Gradle 9.9.1. In a second run with Tack copied into a
temporary path containing spaces and a fresh Tack cache, all 31 Gavel and 21 Tally skills
installed in both link and copy modes. The role links and evidence matrix resolved there.

A live IDE search from Tally failed opening the launch log with exit 2. Its explicitly linked
retry returned exit 0. A subsequent search for `HYDRATIONPROBE` under `web` returned the
line declaring `HydrationProbe` in `web/src/tally/web/HydrationProbe.kt`. The two-issue
DEBUG corpus and the generated multipart review remain separate replay cases.

The [2026-12-01 run](evidence/2026-12-01-harness-experiments/README.md) records all six experiments, including the Gradle Wasm aggregate reporting failure.

[Follow-up verification](evidence/2026-12-01-harness-experiments/README.md#follow-up-verification) covers the fixed aggregate, fresh Git clones of the staged examples, and independent blind reviews.
