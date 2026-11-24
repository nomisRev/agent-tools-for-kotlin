---
name: slice-delegation
description: Plan a feature slice and build it with sequential contract, server and app subagents, a fresh review and the orchestrator's own final checks; read before delegating any slice, sweep or harness change.
---

# Delegating a slice

A feature slice is planned and decided before any code is written; open product questions go to
the user first. The plan names the slice's kind (`pattern`, `new-protocol`, `ui`, `device`,
`sweep`, `harness`) and, from it, each agent's role; the slice note repeats the kind, so slices
are compared with their own kind (`workflow-review`). Then it is built by sequential subagents,
one layer each, because the typed contract makes the hand-over compile-checked and each agent
needs only its layer's skills. Slices in one checkout also run one after the other: one slice's
edit breaks another's build or test run.

One conversation runs one slice; its main agent is that slice's orchestrator. Its context then
starts at the plan, not at every earlier slice: 10.2's ran at a 73k median, against 251k and
270k for slices that came eighth and ninth in one conversation. The hand-over between slices is
the plan, `DECISIONS.md`, the slice notes and `git log`.

| Agent | Module | Does | Checks |
|---|---|---|---|
| contract | `api` | values, raw requests and the validated types' companion `invoke`, responses, failures, the endpoint tree | `tack build api`, `tack test api` |
| server | `server` | migration, tables, use cases, routes, endpoint tests | `tack test server` |
| app | `app/shared` | presenter and its tests, screen, navigation, the desktop check | `tack test shared` (JVM and iOS), the running desktop app |

With the web frontend (`compose-html-ssr`) the roles are:

| Agent | Module | Does | Checks |
|---|---|---|---|
| contract | `api` | values with their rules, raw forms and the validated types' companion `invoke`, failures | `tack build all`, `tack test api` |
| server | `server` | migration, tables, use cases, routes, the pages and their tests | `tack build all`, `tack test server` |
| web | `web`, `browser` | an island, its state, the browser check | `tack build all`, `tack stack up`, `scripts/browser <check>` |

A slice without an island has no web agent: the server agent writes the pages, and the
orchestrator writes and runs the browser check of the flow. `tack build all` because `api` and `web`
compile for both the JVM and `wasmJs`. A server agent whose slice brings a protocol the project
has not built yet (a session, a cookie, a cross-site rule) is a general agent on the session's
model, not an implementer.

- A brief states the goal, the decided product rules, the existing code to copy the pattern from,
  and the exact checks. "Existing code" means a file that already does the same kind of thing,
  with the functions to look at named (`placeBid` in `server/src/gavel/bids/Bids.kt`, and its test),
  so the agent reads those and not the directory. Skills come second: at most five, to read only
  where that code does not answer the question. It bundles no unrelated repairs. A later agent that needs
  a contract change makes it and reports it; it does not work around the contract.
- Two roles carry the model and the standing instructions, so a brief holds only the task:
  `implementer` for work by an existing pattern (Sonnet; Codex `gpt-6.1-sol` low) and `reviewer`
  for the fresh review of the diff (Opus 5.5; Codex the session's model). Claude Code: the agent
  type in `.claude/agents/`. Codex: `agent_type` from `.codex/config.toml`, whose role files in
  `.codex/agents/` repeat the Claude bodies word for word. Designing a contract with new
  concurrency or protocol rules, and a failure an implementer stopped on, go to a general agent
  on the session's model, not to another implementer. The slice note records each agent's role
  and model.
- After the three agents, a fresh agent reviews the slice's `git diff`. The orchestrator then runs
  the slice's checks itself on the final tree, after the last review fix, and keeps their summary
  lines as evidence; a result only an agent reported is listed as such. Then the slice is one
  commit. Nothing is merged unread.
- Stop the line: a flaky, failing or unavailable check is fixed before the next agent starts. A
  report never carries a "known flake" forward.
- A sweep over files that do not depend on each other (test suites, say) may run its implementers
  at the same time, one set of whole files each, once the code they all call is finished and
  builds. They then run no build and no test: a half-edited file fails every build of the module.
  The orchestrator builds, runs and sends each failure to the agent that owns the file. `ide
  diagnostics` answers "OutsideModel" for test files, so the first compile is the orchestrator's.
- A plan that says "no app change" has searched `app/` for the words of what changes (an order's
  name, a heading, a label), not only the resources: in 10.3 and 10.4 the text was a literal in a
  screen, found by the desktop walkthrough.
- A sweep (one rule applied across the code) is done when a search that the brief names comes back
  empty, run by the orchestrator over `api`, `server` and `app`, sources and tests; what must stay
  is listed with its reason. A passing build does not show that a sweep is complete.
- A skill found wrong is corrected in the same slice, in the skill, with the working code as the
  source. There is no backlog file of corrections.
- Evidence goes to `verification/evidence/<date>-<what>/` (text logs, tokens and passwords
  redacted) and is linked from `verification/EVIDENCE.md` in the same slice. `build/` is not
  evidence. Screenshots are committed only after checking they show nothing but the app.
- A device or desktop walkthrough with more than a few steps is delivered as a `sh` script beside
  its log in the evidence directory. The orchestrator re-runs that script on the final tree; it
  does not retype the steps.
- An agent stops what it started, once, with `tack stack down`, which waits and reports what is
  left. No follow-up process or container sweeps.
- Product choices an agent had to make are listed in its report and entered in `DECISIONS.md` as
  proposed; the user confirms or changes them.
