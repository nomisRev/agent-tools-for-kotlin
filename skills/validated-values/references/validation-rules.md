# Validation rules

Applies when adding or changing a rule such as `notBlank`, `minSize` or `maxSize`.

A rule is an extension with `context(_: Accumulate<String>)` that returns its receiver, so rules
chain:

```kotlin
context(_: Accumulate<String>)
fun String.notBlank(): String = also { ensureOrAccumulate(isNotBlank()) { "cannot be blank" } }
```

`notBlank`, `minSize` and `maxSize` are in the asset. Add a rule next to them when two values need
it; keep it inside the value otherwise, as `ensureOrAccumulate(condition) { "message" }`. A message
completes the sentence "<field> ...": "cannot be blank", "is too short (minimum is 8 characters)".
