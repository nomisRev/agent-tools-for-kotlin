---
name: compose-hot-reload-mcp
description: Run and drive the desktop Compose app through Hot Reload MCP to verify UI changes and full-stack flows.
---

# Compose Hot Reload MCP

Verification scope: [evidence matrix](../../verification/EVIDENCE.md).

Written against: toolchain 0.13.0.

This is the desktop JVM app only. For Android see `android-cli`.

## Rules

- Start with `tack stack up desktop` (server and desktop app with hot reload, in the
  background, waits for `/ready`), then poll `status` until `connected: true`; stop with
  `tack stack down`.
- Node ids change after a screen change or reload; fetch a fresh tree before acting.
- Verify a change by observing the semantic tree or a screenshot, not the reported flags.
- Give every node an agent or a test must find a `Modifier.testTag("name")`.
- A check here is evidence for the change just made, not a regression test.

## Read when

| When you are … | Read |
|---|---|
| starting the server and app, or configuring the MCP server in a client | [start-and-server](references/start-and-server.md) |
| reading the tree, typing, clicking, scrolling or taking screenshots | [driving-the-app](references/driving-the-app.md) |
| editing source while the app runs, verifying a reload, or stopping the processes | [applying-changes](references/applying-changes.md) |
| reporting what was verified, or choosing between a presenter test, UI test and this skill | [verification-scope](references/verification-scope.md) |
