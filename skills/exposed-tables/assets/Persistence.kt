package conduit.persistence

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

/** Exposed's own retry must be off where [database] is connected (`defaultMaxAttempts = 1`). */
class Persistence(private val database: Database) {
  /** One transaction: committed when [block] returns, rolled back when it throws or raises. */
  suspend fun <A> transact(block: Transaction.() -> A): A =
    withContext(Dispatchers.IO) { transaction(database) { block() } }
}
