# More than one Raise in context

Applies when a function has two or more `Raise` contexts, or the compiler reports "Multiple potential context arguments" or "No context argument for Raise".

## More than one Raise in context

A Spine route has one `Raise` per declared failure. The compiler then cannot choose one for
functions that take the error from a lambda. Verified:

| Call | With two or more `Raise` contexts |
|---|---|
| `raise(Failure(...))` | compiles; chosen by the argument type |
| A non-generic function with its own `context(_: Raise<Failure>)` | compiles |
| `ensure(c) { Failure(...) }`, `ensureNotNull(x) { ... }`, `withError({ ... }) { ... }` | error: "Multiple potential context arguments" |

Write `if (!c) raise(Failure(...))` and `x ?: raise(Failure(...))`. A use case that raises the
endpoint's declared failures is called as it is. Where an error must become another type, `recover`
with `raise` does what `withError` cannot:

```kotlin
recover({ persistence.transact { currentUser(id) } }) { _: UserNotFound -> raise(Unauthenticated) }
```

## "No context argument for Raise"

A call that needs `Raise<E>` made where nothing supplies one: wrap it in the `recover` that handles
`E`, or declare `context(_: Raise<E>)` on the enclosing function. Inside `launch { }` or
`async { }` handle the error in the lambda: an outer `Raise` it captured may have returned before
the coroutine raises. In a test, `raised<E> { ... }` supplies it when no expected value gives `E`.
