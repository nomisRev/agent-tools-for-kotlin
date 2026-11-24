package conduit

import app.cash.molecule.RecompositionMode
import app.cash.molecule.moleculeFlow
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test as testFlow
import conduit.presenter.*
import de.infix.testBalloon.framework.core.testSuite
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

@IgnorableReturnValue
private suspend fun ReceiveTurbine<SignUpModel>.until(
  predicate: (SignUpModel) -> Boolean,
): SignUpModel {
  while (true) {
    val model = awaitItem()
    if (predicate(model)) return model
  }
}

val PresenterTest by testSuite {
  test("one presenter handles conflict, edit and retry without duplicate writes") {
    val gates = List(2) { CompletableDeferred<Unit>() }
    var requests = 0
    val client =
      HttpClient(
        MockEngine {
          val index = requests++
          gates[index].await()
          respond("", if (index == 0) HttpStatusCode.Conflict else HttpStatusCode.Created)
        },
      )
    val events = Channel<SignUpEvent>()
    val eventFlow = events.receiveAsFlow()
    val signedIn = mutableListOf<SessionResponse>()
    val initial = RegisterUserRequest("ada", "ada@example.com", "password")
    try {
      moleculeFlow(RecompositionMode.Immediate) {
          signUpPresenter(eventFlow, signedIn::add, client = client)
        }
        .testFlow {
          assertEquals(SignUpModel.Status.Editing, awaitItem().status)
          events.send(SignUpEvent.Submit(initial))
          until { it.status == SignUpModel.Status.Submitting }
          events.send(SignUpEvent.Submit(initial))
          events.send(SignUpEvent.Username("ignored during write"))
          gates[0].complete(Unit)
          until { it.status == SignUpModel.Status.Taken(UserConflict.UsernameTaken) }
          assertEquals(1, requests)
          events.send(SignUpEvent.Username("grace"))
          until { it.form.username == "grace" && it.status == SignUpModel.Status.Editing }
          events.send(SignUpEvent.Submit(initial.copy(username = "grace")))
          until { it.status == SignUpModel.Status.Submitting }
          gates[1].complete(Unit)
          until { it.status == SignUpModel.Status.Editing }
          assertEquals(2, requests)
          assertEquals(listOf(SessionResponse("grace")), signedIn)
        }
    } finally {
      events.close()
      client.close()
    }
  }
  test("submit snapshot wins over an older edit and invalid input sends no request") {
    var requests = 0
    val client =
      HttpClient(
        MockEngine {
          requests++
          respond("", HttpStatusCode.Created)
        },
      )
    val events = Channel<SignUpEvent>()
    val eventFlow = events.receiveAsFlow()
    try {
      moleculeFlow(RecompositionMode.Immediate) { signUpPresenter(eventFlow, client = client) {} }
        .testFlow {
          awaitItem()
          events.send(SignUpEvent.Username("old"))
          until { it.form.username == "old" }
          events.send(SignUpEvent.Submit(RegisterUserRequest("", "", "")))
          val invalid = until { it.status is SignUpModel.Status.Invalid }
          assertEquals("", invalid.form.username)
          assertTrue((invalid.status as SignUpModel.Status.Invalid).fields.containsKey("username"))
          assertEquals(0, requests)
        }
    } finally {
      events.close()
      client.close()
    }
  }
}
