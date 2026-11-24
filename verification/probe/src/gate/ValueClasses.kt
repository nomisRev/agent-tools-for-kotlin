package conduit.gate

import arrow.core.nonEmptyListOf
import arrow.core.raise.context.Raise
import arrow.core.raise.context.raise
import conduit.api.InvalidField
import kotlinx.serialization.Serializable

// Gate item 2: a two-field serializable value class whose only public constructor validates.
@Serializable
value class Fees private constructor(val cancelFee: Long, val serviceFee: Long) {
  val sellerPayout: Long
    get() = cancelFee - serviceFee

  companion object {
    context(_: Raise<InvalidField>)
    operator fun invoke(cancelFee: Long, serviceFee: Long): Fees {
      if (serviceFee > cancelFee)
        raise(InvalidField("serviceFee", nonEmptyListOf("exceeds the cancel fee")))
      return Fees(cancelFee, serviceFee)
    }
  }
}
