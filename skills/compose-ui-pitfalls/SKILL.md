---
name: compose-ui-pitfalls
description: Write Compose effects, lazy lists, modifiers and accessibility semantics without common lifecycle and layout mistakes.
---

# Compose UI pitfalls

Verification scope: [evidence matrix](../../verification/EVIDENCE.md).

Written against: toolchain 0.14.0.

General Compose guidance, condensed from Compose's documentation. Unlike the other skills, this
page was not run in this project; where it matters, check with a UI test (`compose-testing`).
Project conventions are in `compose-mvi-presenters`, `compose-state-and-recomposition` and
`compose-navigation`.

## Rules

- Never launch a coroutine, navigate or call `send(event)` directly in a composable body.
- Every value an effect reads must be a key, or be wrapped in `rememberUpdatedState`.
- Always pass `key` to lazy list items; never use the index.
- Modifier order is meaning; each modifier wraps what follows.
- A meaningful image has a `contentDescription`; a clickable element has a label and a 48 dp target.

## Read when

| When you are … | Read |
|---|---|
| writing or splitting a composable, choosing parameters or slots | [structure](references/structure.md) |
| using `LaunchedEffect`, `DisposableEffect`, `rememberCoroutineScope` or `snapshotFlow` | [effects](references/effects.md) |
| writing a `LazyColumn`, keys, nested scrolling or paging | [lists](references/lists.md) |
| ordering modifiers or reacting to fast-changing state | [modifiers](references/modifiers.md) |
| adding semantics, descriptions, theming or user-visible strings | [accessibility-and-text](references/accessibility-and-text.md) |
