package conduit.app.mvi

import arrow.core.raise.Raise
import arrow.core.raise.catch
import arrow.core.raise.recover
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.serialization.ContentConvertException
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException
import opensavvy.spine.client.SpineReceptionException

/** What can go wrong with any call, beyond the failures its endpoint declares. */
sealed interface CallProblem {
  /** The server could not be reached. */
  data object Unreachable : CallProblem

  /** The server answered with something the endpoint does not declare. */
  data object Unexpected : CallProblem
}

/**
 * Runs [call], and turns the two undeclared ways it can fail into a value with [onProblem]: the
 * shape of `recover`, and the one call a presenter makes, `attempt({ … }) { problem: CallProblem ->
 * Status.Failed(problem) }`. Cancellation and any other throwable pass through.
 */
suspend inline fun <A> attempt(call: () -> A, onProblem: (CallProblem) -> A): A =
  recover({ attempt(call) }, onProblem)

/**
 * Runs [call] and raises the two undeclared ways it can fail as a [CallProblem], for a caller that
 * goes on in `Raise`: `withError({ problem: CallProblem -> Outer(problem) }) { attempt { … } }`.
 * Cancellation, a raise of [call] itself and any other throwable pass through.
 */
context(raise: Raise<CallProblem>)
suspend inline fun <A> attempt(call: () -> A): A =
  catch(call) { thrown ->
    when (thrown) {
      // A refused connection, and a request that timed out.
      is IOException,
      is HttpRequestTimeoutException -> raise.raise(CallProblem.Unreachable)
      // Ktor wraps whatever a response body throws while decoding, so ContentConvertException is
      // what an undecodable answer arrives as; SerializationException is decoding that Ktor does
      // not wrap, such as a failure body read by Spine.
      is ContentConvertException,
      is SerializationException,
      is SpineReceptionException -> raise.raise(CallProblem.Unexpected)
      else -> throw thrown
    }
  }
