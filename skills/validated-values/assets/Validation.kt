package conduit.api

import arrow.core.NonEmptyList
import arrow.core.raise.Accumulate
import arrow.core.raise.RaiseAccumulate.Value
import arrow.core.raise.accumulating
import arrow.core.raise.context.Raise
import arrow.core.raise.context.RaiseAccumulate
import arrow.core.raise.context.accumulate
import arrow.core.raise.ensureOrAccumulate
import arrow.core.raise.withError

data class InvalidField(val name: String, val errors: NonEmptyList<String>)

data class InvalidRequest(val fields: Map<String, List<String>>)

/** The rules inside [block] accumulate into one [InvalidField]. */
context(raise: Raise<InvalidField>)
inline fun <A> validate(
  name: String,
  block: context(Accumulate<String>) () -> A,
): A = raise.withError({ InvalidField(name, it) }) { accumulate(block) }

/** The fields inside [block] accumulate into one [InvalidRequest]. */
context(raise: Raise<InvalidRequest>)
inline fun <A> validateRequest(
  block: context(Accumulate<InvalidField>) () -> A,
): A =
  raise.withError(
    { fields: NonEmptyList<InvalidField> ->
      InvalidRequest(fields.groupBy({ it.name }, { it.errors }).mapValues { it.value.flatten() })
    },
  ) {
    accumulate(block)
  }

@IgnorableReturnValue
context(raise: Accumulate<Error>)
inline fun <Error> ensureOrAccumulate(condition: Boolean, error: () -> Error): Value<Unit> =
  raise.ensureOrAccumulate(condition, error)

context(raise: Accumulate<Error>)
inline fun <Error, A> accumulating(block: context(RaiseAccumulate<Error>) () -> A): Value<A> =
  raise.accumulating(block)

context(_: Accumulate<String>)
fun String.notBlank(): String = also { ensureOrAccumulate(isNotBlank()) { "cannot be blank" } }

context(_: Accumulate<String>)
fun String.minSize(size: Int): String = also {
  ensureOrAccumulate(length >= size) { "is too short (minimum is $size characters)" }
}

context(_: Accumulate<String>)
fun String.maxSize(size: Int): String = also {
  ensureOrAccumulate(length <= size) { "is too long (maximum is $size characters)" }
}
