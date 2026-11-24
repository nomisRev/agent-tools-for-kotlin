package conduit

import arrow.core.raise.Raise
import arrow.core.raise.recover

/**
 * The value [block] builds; the test fails with what it raised. For test data that is valid by
 * design: `valid { Username("ada") }`.
 */
inline fun <A> valid(block: Raise<Any?>.() -> A): A =
  recover(block) { e: Any? -> error("invalid test value: $e") }

/**
 * What [block] raised, or null when it returned: `assertEquals(InvalidRequest(fields), raised {
 * Registration(request) })`, or the outcome of one of several concurrent calls, `async {
 * raised<CallProblem> { attempt { … } } }`.
 */
inline fun <E> raised(block: Raise<E>.() -> Any?): E? =
  recover(
    {
      val _ = block(this)
      null
    },
  ) { e: E ->
    e
  }
