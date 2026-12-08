package conduit

import conduit.api.Update
import conduit.api.UpdateSerializer
import de.infix.testBalloon.framework.core.testSuite
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@OptIn(ExperimentalSerializationApi::class)
@Serializable
private data class Patch(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  @Serializable(with = UpdateSerializer::class)
  val bio: Update<String>? = null,
)

val UpdateTest by testSuite {
  for (defaults in listOf(false, true)) {
    val json = Json {
      explicitNulls = true
      encodeDefaults = defaults
    }
    for ([wire, value] in
      listOf(
        "{}" to Patch(),
        "{\"bio\":null}" to Patch(Update.Clear),
        "{\"bio\":\"hello\"}" to Patch(Update.Value("hello")),
      )) {
      test("patch round trip $wire with defaults $defaults") {
        assertEquals(value, json.decodeFromString<Patch>(wire))
        assertEquals(wire, json.encodeToString(value))
      }
    }
  }
  test("a wrong JSON shape fails instead of becoming unchanged") {
    assertFailsWith<SerializationException> {
      Json.decodeFromString<Patch>("""{"bio":{"type":"clear"}}""")
    }
  }
}
