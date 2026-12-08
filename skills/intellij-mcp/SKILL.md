---
name: intellij-mcp
description: Inspect dependency signatures and sources through IntelliJ MCP when imports, overloads or library behavior are uncertain.
---

# IntelliJ MCP: dependency lookup

Verification scope: [evidence matrix](../../verification/EVIDENCE.md).

IntelliJ IDEA MCP Server 2026.2.4, checked on 2026-11-14 with this repository open in the IDE,
imported from the Kotlin Toolchain files. The IDE resolves the libraries itself; no generated
workspace is needed.

Use it to read what a dependency really exposes instead of recalling it.

## Rules

- Call it through `tack ij`, one shell command per question, chained with `&&`: `tack ij info <file>:<line>:<name>`,
  `tack ij symbol <name> [-x]`, `tack ij callers <function>`, `tack ij problems <file>...`, `tack ij rename`,
  `tack ij read '<jar>!/<path>' <from> <to>`. It finds the port, adds `projectPath` and prints short text.
  `tack ij call <tool> '{json}'` reaches any other tool; the references describe the tools themselves.
- `tack ij problems` is the IDE's analysis, not a build: an empty result does not replace `tack build`.
- IntelliJ must be running with the project open (`tack ij status`).
- A limited or partial answer is not proof that something does not exist.
- `read_file`'s `limit` bounds the amount of output, not a contiguous range: read with a generous limit.
- If IntelliJ is not running or not connected, use `tack dep find`, `tack dep grep` or `tack dep src`.

## Read when

| When you are … | Read |
|---|---|
| making the first call, or registering the server | [before-the-first-call](references/before-the-first-call.md) |
| finding a library symbol or reading its declaration | [find-and-read](references/find-and-read.md) |
| resolving which overload a call uses, or listing the project's libraries | [resolve-and-dependencies](references/resolve-and-dependencies.md) |
| IntelliJ is unavailable, or you need bytecode, tests or compile errors | [alternatives](references/alternatives.md) |
