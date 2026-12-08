package conduit

import arrow.core.raise.recover
import arrow.fx.coroutines.resourceScope
import arrow.resilience.retry
import conduit.env.Env
import conduit.env.dependencies
import conduit.persistence.Persistence
import conduit.persistence.contention
import de.infix.testBalloon.framework.core.testSuite
import java.sql.SQLException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import org.postgresql.ds.PGSimpleDataSource
import org.testcontainers.postgresql.PostgreSQLContainer

private val postgres by lazy { PostgreSQLContainer("postgres:17-alpine").apply { start() } }

private suspend fun <A> withPersistence(block: suspend (Persistence) -> A): A {
  val source =
    PGSimpleDataSource().apply {
      setURL(postgres.jdbcUrl)
      user = postgres.username
      password = postgres.password
    }
  val env = Env(Env.DataSource(postgres.jdbcUrl, postgres.username, postgres.password))
  return resourceScope { block(dependencies(env, source).persistence) }
}

val ContentionTest by testSuite {
  test("a serialization failure runs the whole transaction again, in a new transaction") {
    withPersistence { persistence ->
      var attempts = 0
      val result =
        contention.retry(SQLException::class) {
          persistence.transact {
            attempts++
            if (attempts < 3) throw SQLException("could not serialize", "40001")
            exec("SELECT 1") {
              it.next()
              it.getInt(1)
            }
          }
        }
      assertEquals([3, 1], [attempts, result])
    }
  }

  test("a deadlock is retried at most three times, any other failure not at all") {
    withPersistence { persistence ->
      var deadlocks = 0
      var violations = 0
      val _ =
        assertFailsWith<SQLException> {
          contention.retry(SQLException::class) {
            persistence.transact {
              deadlocks++
              throw SQLException("deadlock detected", "40P01")
            }
          }
        }
      val _ =
        assertFailsWith<SQLException> {
          contention.retry(SQLException::class) {
            persistence.transact {
              violations++
              throw SQLException("duplicate key", "23505")
            }
          }
        }
      assertEquals([4, 1], [deadlocks, violations])
    }
  }

  test("a raise leaves at once") {
    withPersistence { persistence ->
      var attempts = 0
      val raised =
        recover(
          {
            contention.retry(SQLException::class) {
              persistence.transact {
                attempts++
                raise("refused")
              }
            }
          },
        ) { reason: String ->
          reason
        }
      assertEquals(["1", "refused"], [attempts.toString(), raised])
    }
  }
}
