# Concurrent work inside a request

Applies when a request runs independent work, fans out over a collection, opens several
transactions, wraps a callback API or runs a long computation. Not run in this harness: the
behaviour is that of kotlinx.coroutines and Arrow as documented.

```kotlin
val dashboard =
  parZip(                                             // arrow.fx.coroutines
    { persistence.transact { ArticleTable.list(filter, viewer) } },
    { recommendations.fetch(viewer) },
  ) { feed, recommended -> Dashboard(feed, recommended) }
```

- Both start at once. A failure or a raise in one cancels the other and leaves through `parZip`;
  cancelling the request cancels both.
- The same with `coroutineScope { val a = async { … }; val b = async { … }; f(a.await(), b.await()) }`
  has a trap: a raise travels as a cancellation exception, so a child that raised does not fail its
  parent, and the raise arrives only when that child is awaited. A slow first `await` is not
  interrupted by a later child's raise. Prefer `parZip`.
- Two `transact` calls are two transactions; one committing does not undo the other. Writes that
  must succeed or fail together belong in one `transact` block, in sequence.

## Collections and streams, with a bound

```kotlin
ids.parMap(concurrency = 8) { fetch(it) }          // arrow.fx.coroutines, on Iterable
events.parMap(concurrency = 64) { handle(it) }     // arrow.fx.coroutines, on Flow
```

Never fan out unbounded input with `map { async { } }`. Every `transact` holds a pooled
connection; keep the bound below the pool size.

## Blocking calls

JDBC and file IO block. `Persistence.transact` runs its block on `Dispatchers.IO`, so a route that
calls it stays suspending. Every other blocking call names its dispatcher, once, at the boundary:
`withContext(Dispatchers.IO) { … }`. Never leave it to the caller's dispatcher.

## Cancellation in code that does not suspend

From the user's deck, not run in this harness.

A callback API becomes cancellable with `suspendCancellableCoroutine`, which must also cancel the
underlying call:

```kotlin
suspend fun insertSdkUser(create: CreateUser): SdkUser =
  suspendCancellableCoroutine { cont ->
    val call = sdk.execute(create.toSdkRequest(), object : RequestHandler<SdkUser>() {
      override fun onSuccess(value: SdkUser) = cont.resume(value)
      override fun onFailure(error: Throwable) = cont.resumeWithException(error)
    })
    cont.invokeOnCancellation { call.cancel() }
  }
```

A CPU loop never suspends, so it is cancelled only where it checks:

```kotlin
suspend fun ByteArray.checksum(): Long =
  foldIndexed(0L) { index, acc, byte ->
    if (index % 1024 == 0) currentCoroutineContext().ensureActive()
    acc * 31 + byte
  }
```
