# Where state lives

Applies when you decide where a piece of UI state lives or how long it must survive.


| The state | Lives in |
|---|---|
| Comes from the server, or decides what the screen shows (loaded data, form content, errors, submitting) | the presenter's model (`compose-mvi-presenters`) |
| Is only about how one composable looks right now (expanded, focused, scroll position, an animation) | `remember` inside that composable, hoisted to the lowest common parent that needs it |
| Is shared by the whole app (who is signed in) | a small class in the graph exposing a `StateFlow` (`compose-navigation`) |
| Can be computed from other state | nowhere: compute it, or `remember(inputs) { }` if it is expensive |

- One owner per piece of state. If two places can write it, hoist it to one and pass the value
  down and events up.
- A composable below the screen is stateless: `value` in, `(event) -> Unit` or `onX: () -> Unit`
  out. It never receives the model's owner, the `HttpClient` or the graph.
- Text editing buffers are local state. Use the synchronization and submit-snapshot contract in
  `compose-mvi-presenters`: asynchronous model echoes must not overwrite newer typing.
- Element state changes at frame rate and nobody else needs it; pushing it through the presenter
  costs a model per frame. Keep it local.
- Over-hoisting is safer than under-hoisting: a duplicated source of truth is a bug, an extra
  recomposition is a cost.

## Lifetimes

| API | Survives | Use for |
|---|---|---|
| `remember { }` | recomposition | element state, cached objects |
| `remember(key) { }` | recomposition while `key` is equal | state that must reset when its subject changes |
| `rememberSaveable { }` | also Android activity recreation and process death | small user input not held by a presenter; save ids, not objects |
| the presenter host | recreation, and the screen being off-screen on the back stack | everything in the model |

Because the model lives in the presenter host, most screens need no `rememberSaveable` at all.
