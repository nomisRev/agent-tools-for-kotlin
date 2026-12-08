package conduit.presenter

import arrow.core.raise.context.Raise
import arrow.core.raise.context.raise
import conduit.api.InvalidRequest
import conduit.app.mvi.CallProblem
import conduit.app.mvi.attempt
import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.HttpStatusCode

// Minimal fixture contract. The extracted presenter is real; this is not a Spine endpoint test.
data class RegisterUserRequest(val username: String, val email: String, val password: String)

sealed interface UserConflict {
  data object UsernameTaken : UserConflict
}

data class SessionResponse(val username: String)

class Registration private constructor(val username: String) {
  companion {
    context(_: Raise<InvalidRequest>)
    operator fun invoke(request: RegisterUserRequest): Registration {
      if (request.username.isBlank()) {
        raise(InvalidRequest(mapOf("username" to ["cannot be blank"])))
      }
      return Registration(request.username)
    }
  }
}

context(client: HttpClient)
suspend fun register(
  request: RegisterUserRequest,
  onSignedIn: (SessionResponse) -> Unit,
): SignUpModel.Status =
  attempt(
    {
      when (client.post("https://example.test/register") { setBody(request.username) }.status) {
        HttpStatusCode.Conflict -> SignUpModel.Status.Taken(UserConflict.UsernameTaken)
        HttpStatusCode.Created -> {
          onSignedIn(SessionResponse(request.username))
          SignUpModel.Status.Editing
        }
        else -> error("Unexpected fixture response")
      }
    },
  ) { problem: CallProblem ->
    SignUpModel.Status.Failed(problem)
  }
