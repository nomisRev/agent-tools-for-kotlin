# Measuring the workflow

What the five-session review measures, how, and what the figures do not say. The aim is fewer
tokens, tool calls and tool output for the same quality, so every figure is read beside the
slice's quality lines. Money is an estimate on the side, not the measure.

## When

At the five-session checkpoint of `workflow-review`, and only then: one snapshot per review, no
per-turn reporting, no telemetry calls during work.

## The command

```sh
tack workflow-metrics snapshot --from <head of the previous snapshot> [--to <rev|time>] [--out <dir>]
tack workflow-metrics compare <previous snapshot dir> <new snapshot dir> [--kind pattern]
```

`--from` and `--to` take a revision or an ISO time; a request belongs to the window by its time.
Inputs, all local and read-only:

| Input | Where |
|---|---|
| Claude Code transcripts, subagents included | `~/.claude/projects/<repository path with / as ->/` (`*.jsonl`, `*/subagents/agent-*.jsonl` with `.meta.json`) |
| Codex rollouts whose `cwd` is this repository | `~/.codex/sessions/**/*.jsonl` |
| Slice notes and their quality lines | `.workflow/state.json` |
| Slice commits, rework | `git log` |

Needs `python3` and `git`; no network. `verification/test-workflow-metrics` runs it on fixed
transcripts.

## Snapshots

A snapshot is a directory written once: the command refuses an existing one and leaves its files
read-only. Default: `~/Developer/workflow-baseline/<date>-<head>/`. Snapshots stay on this
machine; they hold repository paths and command names, not prompts, messages, source, or command
arguments. A review cites a snapshot by its directory and quotes the figures it uses.

| Period | From | Change |
|---|---|---|
| P0 | start | Initial tooling |

Add a row when a tooling change lands, with its commit. A comparison across a row compares
periods; within one, it compares slices.

## Definitions

| Measure | Definition |
|---|---|
| request | one model call. Claude: one `requestId`, whose usage repeats on every content block's line and in a resumed transcript; counted once. Codex: one change of `total_token_usage`; a repeated `token_count` is not a request |
| input tokens processed | per request, every prompt token: Claude `input + cache_read + cache_creation`; Codex `input_tokens` (which includes cached input). The main driver: each request re-reads its whole context |
| output tokens | per request, as reported (Codex `output_tokens`; reasoning is part of it) |
| context | input tokens processed of one request; per agent first, median and peak |
| tool call | one tool use. A shell call `a && b \| c` is one call with the operations `a, b, c`; its output and time go to the first operation (`calls_first`), the others count in `calls_any`. A Codex `exec` that runs several commands is one call |
| tool output | bytes of the text a tool returned (images 0). Bytes are not tokens and are not converted |
| wall time | seconds from a call to its result, including permission waits; minutes from a slice's first to last request |
| slice | the requests of a session up to its `tack workflow record --session <slice>` call, capped at the slice's last non-`Workflow:` commit + 15 s (a note recorded late does not take the next slice's work). A subagent belongs to the slice it was spawned in |
| role | the declared one: the Claude agent type (`implementer`, `reviewer`) or the Codex source; for older spawns a guess from the spawn description, marked `inferred from description` |
| avoidable patterns | in `waste.jsonl`: a range read again, three or more reads of one file in a row, a call repeated unchanged after its error, `./kb`/`./tb`/`./dep`/`./ij`/`ide` output piped through a filter, `./kotlin build/test` instead of `./kb`/`./tb`, `grep`/`rg`/`find` instead of `ide search`, a result over 20 kB |
| skill reads | `SKILL.md` and `references/*.md` read by `Read`, `cat`, `sed -n`, or the Skill tool |
| estimated cost | `est_usd`, at the dated prices in the script, labelled as an API-equivalent estimate; not what a subscription costs. Codex: Standard tier assumed and no cache writes charged (a lower bound); above 272k input tokens a request's input rates double and its output rate rises by half |

## Quality, beside every figure

Read from the fixed lines that end a delegated slice's note (`workflow-review`):

| Measure | From |
|---|---|
| kind, planned kind | `Kind:`; decided in the plan |
| first pass | `Repairs: 0` |
| repairs | `Repairs:`, agents started to fix what an earlier agent delivered |
| review findings, major, fixed | `Review:` |
| stop-the-line events | `Stop-the-line:` |
| checks on the final tree | `Checks on final tree (orchestrator):`, kept as text |
| rework | from git: within two days or ten commits after the slice, a commit whose subject says fix, correct, revert or regression and that touches a file of the slice. `pending` until that window has passed |

A slice without these lines has unknown quality; it is shown, not compared.

## Comparing

1. Snapshot the batch: `--from` the previous snapshot's head.
2. `compare` the previous snapshot with the new one. It groups recorded slices by kind and prints
   the medians and the quality totals side by side.
3. Compare within one kind and one period change at a time. Two slices per side is a lead; say so.
4. A slice that used fewer tokens and needed a repair, left rework or more review fixes is not an
   improvement. Name such a trade-off explicitly.
5. Look for the cause in `agents.jsonl` (which agent grew its context), `ops.jsonl` (which
   operation returned the output) and `waste.jsonl` before proposing a change.

## Known gaps

- Whether a lookup answered the question is not judged.
- Tool runtime is not separable from permission waits.
- Codex logs no request ids, so its ids are synthetic; the model of a request is the last
  `turn_context` before it.
