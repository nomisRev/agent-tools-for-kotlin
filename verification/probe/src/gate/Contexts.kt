package conduit.gate

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import arrow.core.nonEmptyListOf
import arrow.core.raise.context.Raise
import arrow.core.raise.context.raise
import conduit.api.InvalidField

// Gate item 3: stand-ins for Ktor's Route and the server's collaborators.
class Route(val path: String)

class Database(val name: String)

class Hasher(val prefix: String)

class Client(val host: String)

class Session(val user: String)

context(database: Database, hasher: Hasher)
fun Route.userRoutes(): String = "$path on ${database.name} with ${hasher.prefix}"

context(hasher: Hasher, _: Raise<InvalidField>)
fun register(username: String): String {
  if (username.isBlank()) raise(InvalidField("username", nonEmptyListOf("cannot be blank")))
  return hasher.prefix + username
}

context(client: Client, session: Session)
@Composable
fun greeting(punctuation: String): String =
  remember(client, session, punctuation) { "${session.user}@${client.host}$punctuation" }
