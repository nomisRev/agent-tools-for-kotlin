package conduit

import arrow.fx.coroutines.resourceScope
import conduit.env.Env
import conduit.env.dependencies
import de.infix.testBalloon.framework.core.testSuite
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.postgresql.ds.PGSimpleDataSource
import org.testcontainers.postgresql.PostgreSQLContainer

private val postgres by lazy { PostgreSQLContainer("postgres:17-alpine").apply { start() } }

val DatabaseTest by testSuite {
  test("injected unpooled source runs shared migrations and transactions") {
    val source =
      PGSimpleDataSource().apply {
        setURL(postgres.jdbcUrl)
        user = postgres.username
        password = postgres.password
      }
    // Invalid configured URL proves the injected source takes precedence.
    val env = Env(Env.DataSource("jdbc:postgresql://invalid.invalid/no", "unused", "unused"))
    resourceScope {
      val deps = dependencies(env, source)
      deps.persistence.transact {
        exec("INSERT INTO probe (id, value) VALUES (1, 'hello')")
        exec("UPDATE probe SET value = NULL WHERE id = 1")
        assertEquals(
          1,
          exec("SELECT count(*) FROM probe WHERE value IS NULL") {
            it.next()
            it.getInt(1)
          },
        )
      }
    }
    // Borrowed source still opens connections after the dependency scope releases.
    source.connection.use { connection ->
      connection.createStatement().use { statement ->
        statement.executeQuery("SELECT count(*) FROM flyway_schema_history WHERE success").use {
          it.next()
          assertEquals(1, it.getInt(1))
        }
      }
    }
  }
  test("production overload acquires and releases Hikari") {
    val env = Env(Env.DataSource(postgres.jdbcUrl, postgres.username, postgres.password))
    resourceScope {
      val _ = dependencies(env)
    }
  }
}
