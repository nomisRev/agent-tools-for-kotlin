package conduit.gate

import arrow.core.nonEmptyListOf
import arrow.core.raise.context.Raise
import arrow.core.raise.context.raise
import conduit.api.InvalidField
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// Gate item 4, variant A: everything in one companion block, on a multi-field value class.
@Serializable
value class Window private constructor(val opens: Long, val closes: Long) {
  companion {
    const val MAX_LENGTH: Long = 1_000
    val Always: Window = Window(Long.MIN_VALUE, Long.MAX_VALUE)

    context(_: Raise<InvalidField>)
    operator fun invoke(opens: Long, closes: Long): Window {
      if (closes <= opens) raise(InvalidField("closes", nonEmptyListOf("must be after opens")))
      return Window(opens, closes)
    }
  }
}

// Variant A on a single-field wrapper: the common case, constants beside a validating invoke.
@Serializable
@JvmInline
value class Title private constructor(val value: String) {
  companion {
    const val MAX: Int = 120

    context(_: Raise<InvalidField>)
    operator fun invoke(raw: String): Title {
      if (raw.length > MAX) raise(InvalidField("title", nonEmptyListOf("is too long")))
      return Title(raw.trim())
    }
  }
}

// A companion extension declared outside the class, as a test fixture would.
companion val Title.Sample: Title
  get() = Json.decodeFromString("\"A chair\"")
