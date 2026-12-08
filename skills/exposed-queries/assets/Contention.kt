package conduit.persistence

import arrow.resilience.Schedule
import java.sql.SQLException
import kotlin.coroutines.cancellation.CancellationException
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds

/**
 * Retries a whole transaction after a serialization failure or a deadlock, and nothing else: up to
 * three more attempts, each after a random wait below 10, 20 and 40 ms.
 */
val contention: Schedule<SQLException, *> =
  Schedule.recurs<SQLException>(3)
    .zipLeft(Schedule.exponential<SQLException>(10.milliseconds))
    .jitteredEveryWait()
    .doWhile { failure, _ -> failure.isContention() }

// Not Arrow's `jittered`: in 2.3.0 it changes only the first wait. Fixed upstream, not released.
private fun <Input, Output> Schedule<Input, Output>.jitteredEveryWait(): Schedule<Input, Output> =
  mapDecision { decision ->
    when (decision) {
      is Continue ->
        Schedule.Decision.Continue(
          decision.output,
          decision.delay * Random.nextDouble(),
          decision.step,
        )
      is Done -> decision
    }
  }

fun Throwable.isContention(): Boolean =
  this !is CancellationException &&
    generateSequence(this) { it.cause }
      .filterIsInstance<SQLException>()
      .any { it.sqlState == SERIALIZATION_FAILURE || it.sqlState == DEADLOCK_DETECTED }

private const val SERIALIZATION_FAILURE = "40001"
private const val DEADLOCK_DETECTED = "40P01"
