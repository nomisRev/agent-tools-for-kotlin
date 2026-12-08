# Mistakes

Applies when reviewing state code for known mistakes, or when you measure recomposition.


| Looks like | Problem |
|---|---|
| `var x = 0` in a composable | reset on every recomposition; use `remember { mutableStateOf(0) }` |
| `mutableStateOf` holding a `MutableList`, mutated in place | no recomposition; replace the list or use `mutableStateListOf` |
| `LaunchedEffect(Unit) { use(value) }` | captures the first `value` for ever; make it a key |
| `remember { expensive(input) }` without `input` as key | never recomputed |
| The same field in the model and in a `remember` | two owners; delete one (text being typed is the exception) |
| A `data class` with a `var` used as a parameter | Compose cannot see the change |
| Passing the presenter host or the graph to a child composable | couples the child to the screen; pass values and callbacks |

## Measuring instead of guessing

Count compositions in a UI test with `SideEffect { count++ }` in the composable under test
(`compose-testing` has the pattern). Optimise only what a count or a profiler shows.

## Not verified here

Rules 5 and 6 and the table of mistakes are Compose's documented behaviour; only the skipping
experiment above was run in this project.
