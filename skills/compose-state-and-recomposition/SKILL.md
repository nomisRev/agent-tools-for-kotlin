---
name: compose-state-and-recomposition
description: Choose UI state ownership and lifetimes, and diagnose measured Compose recomposition costs.
---

# State and recomposition

Verification scope: [evidence matrix](../../verification/EVIDENCE.md).

Written against: toolchain 0.14.0.

## Rules

- Server-driven state lives in the presenter's model; element-only state in `remember`; app-wide
  state in a small class in the graph; computable state nowhere.
- One owner per piece of state. A composable below the screen is stateless: values in, events out.
- Pass a child the values it shows, not the model; for form edits capture `send`, not the form.
- Model types are immutable `data class`es of stable values.
- Optimise only what a count or a profiler shows.

## Read when

| When you are … | Read |
|---|---|
| deciding where state lives or how long it survives | [state-ownership](references/state-ownership.md) |
| a composable recomposes too often, or you shape parameters and callbacks for skipping | [recomposition](references/recomposition.md) |
| reviewing state code for known mistakes, or measuring recomposition | [mistakes-and-measuring](references/mistakes-and-measuring.md) |
