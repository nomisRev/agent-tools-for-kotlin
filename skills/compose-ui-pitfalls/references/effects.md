# Effects

Applies when you use LaunchedEffect, DisposableEffect, rememberCoroutineScope, snapshotFlow or SideEffect.


| Need | Use |
|---|---|
| Run suspending work when something appears or a key changes | `LaunchedEffect(key) { }` |
| Start work from a click or other callback | `val scope = rememberCoroutineScope()`, then `scope.launch { }` in the callback |
| Register and unregister a listener | `DisposableEffect(key) { ...; onDispose { } }` |
| Turn Compose state into a `Flow` | `snapshotFlow { state }` inside a `LaunchedEffect` |
| Use the latest value of a parameter inside a long-running effect without restarting it | `val latest by rememberUpdatedState(value)` |
| Publish a value to non-Compose code after every composition | `SideEffect { }` |

- The key decides when the effect restarts. Every value the effect reads must be a key, or be
  wrapped in `rememberUpdatedState`. `LaunchedEffect(Unit)` means "once, with the values of the
  first composition".
- Never launch a coroutine, navigate or call `send(event)` directly in a composable body. Do it
  in a callback or an effect.
- In this project, loading and server calls belong in the presenter, not in a screen's
  `LaunchedEffect`. Effects in screens are for UI: focus, scrolling, snackbars.
- `DisposableEffect` must end with `onDispose`; put every release there.
- `rememberCoroutineScope` is cancelled when its composable leaves the composition. Do not pass
  the scope to a presenter or keep it in an object that lives longer.
