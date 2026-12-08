# Lists

Applies when you write a LazyColumn or LazyRow, keys, nested scrolling or paging.


- `LazyColumn`/`LazyRow` for lists that can be long; a plain `Column` for a handful of fixed
  items.
- Always pass `key`: `items(articles, key = { it.id.value })`. Without it, state and animations
  attach to positions, and an insert at the top recomposes everything. Never use the index.
- Pass `contentType` when the list mixes item kinds.
- Avoid unbounded same-direction nested scrolling. Prefer one lazy list with `item { }` blocks;
  independently scrollable regions need explicit size constraints.
- Hoist `rememberLazyListState()` only when something outside the list needs it. Derive
  "is scrolled" values with `remember { derivedStateOf { state.firstVisibleItemIndex > 0 } }`.
- Paging: load the next page when the last visible index approaches the end; the page size and
  offset come from the endpoint's validated parameters (`spine-endpoints`).
