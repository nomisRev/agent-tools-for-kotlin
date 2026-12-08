package conduit

import app.cash.molecule.RecompositionMode
import app.cash.molecule.moleculeFlow
import conduit.api.InvalidField
import conduit.gate.*
import de.infix.testBalloon.framework.core.testSuite
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json

val GateTest by testSuite {
  test("item 2: a two-field value class validates, is structural and is a JSON object") {
    val fees = valid { Fees(cancelFee = 10, serviceFee = 3) }
    assertEquals(fees, valid { Fees(10, 3) })
    assertEquals(7, fees.sellerPayout)
    assertEquals("""{"cancelFee":10,"serviceFee":3}""", Json.encodeToString(fees))
    assertEquals(fees, Json.decodeFromString<Fees>("""{"cancelFee":10,"serviceFee":3}"""))
    val invalid = raised<InvalidField> { Fees(cancelFee = 3, serviceFee = 10) }
    assertEquals("serviceFee", assertNotNull(invalid).name)
    assertTrue(
      Fees::class.java.declaredConstructors.none {
        java.lang.reflect.Modifier.isPublic(it.modifiers) && it.parameterCount == 2
      },
    )
    assertTrue(Fees::class.java.methods.none { it.name == "copy" || it.name == "component1" })
  }
  test("item 3: explicit context arguments on an extension function") {
    assertEquals(
      "/users on gavel with bcrypt",
      Route("/users").userRoutes(database = Database("gavel"), hasher = Hasher("bcrypt")),
    )
  }
  test("item 3: one context explicit, Raise implicit") {
    assertEquals(
      "bcrypt:ada",
      valid { register("ada", hasher = Hasher("bcrypt:")) },
    )
    assertEquals(
      "username",
      assertNotNull(raised<InvalidField> { register(" ", hasher = Hasher("bcrypt:")) }).name,
    )
  }
  test("item 3: explicit context arguments on a composable function") {
    val client = Client("gavel.test")
    val session = Session("ada")
    assertEquals(
      "ada@gavel.test!",
      moleculeFlow(RecompositionMode.Immediate) {
          greeting("!", client = client, session = session)
        }
        .first(),
    )
  }
}

val CompanionGateTest by testSuite {
  test(
    "item 4: companion block with invoke and constants on a serializable multi-field value class",
  ) {
    val window = valid { Window(1, 2) }
    assertEquals("""{"opens":1,"closes":2}""", Json.encodeToString(window))
    assertEquals(window, Json.decodeFromString<Window>("""{"opens":1,"closes":2}"""))
    assertEquals(1_000, Window.MAX_LENGTH)
    assertEquals(Long.MAX_VALUE, Window.Always.closes)
    assertNotNull(raised<InvalidField> { Window(2, 1) })
  }
  test("item 4: companion block on a serializable single-field wrapper") {
    val title = valid { Title(" A chair ") }
    assertEquals(Title.Sample, title)
    assertEquals("\"A chair\"", Json.encodeToString(Title.Sample))
    assertEquals(120, Title.MAX)
    assertEquals("conduit.gate.Title", Title.serializer().descriptor.serialName)
  }
}
