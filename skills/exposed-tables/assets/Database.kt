package conduit.persistence

import arrow.core.raise.context.Raise
import arrow.core.raise.recover
import conduit.api.InvalidField
import java.sql.SQLException
import java.time.ZoneOffset
import kotlin.time.Instant
import kotlin.time.toJavaInstant
import kotlin.time.toKotlinInstant
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.QueryBuilder
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.datetime.timestampWithTimeZone
import org.jetbrains.exposed.v1.jdbc.JdbcTransaction
import org.postgresql.util.PSQLException

typealias Transaction = JdbcTransaction

/** A stored value that fails validation is a bug, not a failure. */
context(_: Table)
inline fun <A> stored(block: context(Raise<InvalidField>) () -> A): A =
  recover({ block(this) }) { e: InvalidField ->
    error("Stored ${e.name} is invalid: ${e.errors.joinToString()}")
  }

/** A CHECK the typed columns cannot express, as PostgreSQL reads it in the migration. */
class SqlCondition(private val sql: String) : Op<Boolean>() {
  override fun toQueryBuilder(queryBuilder: QueryBuilder) {
    queryBuilder.append(sql)
  }
}

fun SQLException.violatesUnique(name: String): Boolean =
  generateSequence<Throwable>(this) { it.cause }
    .filterIsInstance<PSQLException>()
    .any { it.sqlState == "23505" && it.serverErrorMessage?.constraint == name }

// Not Exposed's `timestamp()`: it stores the JVM's local wall-clock time, so the value depends on
// the zone of the JVM.
fun Table.instant(name: String): Column<Instant> =
  timestampWithTimeZone(name)
    .transform(
      { it.toInstant().toKotlinInstant() },
      { it.toJavaInstant().atOffset(ZoneOffset.UTC) },
    )
