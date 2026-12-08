package conduit.api

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.nullable
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/** null means unchanged; Clear means SQL null; Value replaces the value. */
sealed interface Update<out A : Any> {
  value class Value<A : Any>(val value: A) : Update<A>

  data object Clear : Update<Nothing>
}

/** Property serializer: omission is handled by the property's default null. */
@OptIn(ExperimentalSerializationApi::class)
class UpdateSerializer<A : Any>(private val valueSerializer: KSerializer<A>) :
  KSerializer<Update<A>?> {
  override val descriptor: SerialDescriptor = valueSerializer.nullable.descriptor

  override fun deserialize(decoder: Decoder): Update<A> =
    if (decoder.decodeNotNullMark()) Update.Value(valueSerializer.deserialize(decoder))
    else {
      decoder.decodeNull()
      Update.Clear
    }

  override fun serialize(encoder: Encoder, value: Update<A>?) {
    when (value) {
      null ->
        throw SerializationException(
          "Unchanged updates must be omitted; use default null and EncodeDefault.NEVER",
        )
      Clear -> encoder.encodeNull()
      is Value -> valueSerializer.serialize(encoder, value.value)
    }
  }
}
