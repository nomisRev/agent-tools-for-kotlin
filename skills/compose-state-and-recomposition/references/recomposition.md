# What makes a composable skip

Applies when a composable recomposes too often or you shape parameters, callbacks and model types for skipping.


A composable call is skipped when every parameter equals its previous value. Strong skipping is on
by default in the Compose compiler: a parameter of a stable type is compared with `equals`, one of
an unstable type by instance, and lambdas are remembered automatically by what they capture.

Measured with a Compose UI test, three text fields fed from one immutable form, typing six
characters into the first:

| Shape | Recompositions: first / second / third field |
|---|---|
| `onChange = { send(Edit(form.copy(username = it))) }` (captures `form`) | 7 / 7 / 7 |
| `onChange = { send(Username(it)) }` (captures only `send`) | 7 / 1 / 1 |

So one model for a whole screen is not the performance problem; what a child receives is.

1. **Pass a child the values it shows, not the model.** `Field(value = model.form.email, ...)`,
   not `Field(model)`.
2. **Avoid unnecessary changing captures in frequently recomposed children.** For form edits,
   capture `send` and put the new field value in the event. Capturing current state is otherwise
   valid when the callback needs it; use `rememberUpdatedState` for long-lived effects.
3. **Model types are immutable `data class`es of stable values**: primitives, `String`, value
   classes, enums, other such data classes. A `List` or `Map` property is compared by instance, so
   keep the same instance when the content did not change (`copy` does) and never rebuild it in
   the composable.
4. **Cache expensive work or unstable allocations when measurement shows a cost.** Ordinary
   modifier chains and cheap values belong inline. Use `remember(inputs)` where identity matters.
5. **Read fast-changing state as late as possible.** For values that change every frame (scroll
   offset, animation), use the lambda forms (`Modifier.offset { }`, `graphicsLayer { }`) so the
   read happens in layout or draw, not in composition.
6. **`derivedStateOf` only inside `remember`, and only when the inputs change more often than the
   result** (a "show scroll-to-top" boolean from a scroll position). For cheap mappings, compute
   directly.
7. **Lazy lists take a stable `key`** (`items(articles, key = { it.id.value })`), never the index.
