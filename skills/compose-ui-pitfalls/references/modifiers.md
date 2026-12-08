# Modifiers

Applies when you order modifiers, add conditional ones, or react to fast-changing state in a modifier.


- Order is meaning; each modifier wraps what follows. `padding(16.dp).background(c)` leaves the
  padding uncoloured, `background(c).padding(16.dp)` colours it. `clickable` before `padding`
  makes the padding clickable.
- `clip(shape)` before `background` and `clickable`, or the ripple and colour ignore the shape.
- Size before content: `fillMaxWidth()`, `size`, `weight` come early in the chain.
- Conditional modifiers stay in one chain: `Modifier.then(if (selected) Modifier.border(...) else
  Modifier)`.
- Do not build a different chain from fast-changing state in the composable body; use the lambda
  forms (`offset { }`, `graphicsLayer { }`) so only layout or draw re-runs.
- A reusable custom modifier with state is a `Modifier.Node`, not `composed { }`.
