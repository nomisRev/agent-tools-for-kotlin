package conduit.env

import arrow.fx.coroutines.ResourceScope
import arrow.fx.coroutines.autoCloseable
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import conduit.persistence.Persistence
import javax.sql.DataSource
import kotlin.time.Clock
import kotlin.time.DurationUnit
import org.flywaydb.core.Flyway
import org.jetbrains.exposed.v1.core.DatabaseConfig
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager

class Dependencies(val persistence: Persistence, val clock: Clock)

suspend fun ResourceScope.dependencies(env: Env): Dependencies =
  dependencies(env, hikari(env.datasource))

/** Borrows [dataSource]: its caller owns any pool. */
suspend fun ResourceScope.dependencies(env: Env, dataSource: DataSource): Dependencies {
  val _ = Flyway.configure().dataSource(dataSource).load().migrate()
  val database =
    install(
      {
        // Exposed 1.6.0 re-runs a failed transaction block, three attempts by default, sleeping on
        // the caller's thread in between. Here a block runs once.
        Database.connect(dataSource, databaseConfig = DatabaseConfig { defaultMaxAttempts = 1 })
      },
    ) { db, _ ->
      TransactionManager.closeAndUnregister(db)
    }
  return Dependencies(Persistence(database), Clock.System)
}

suspend fun ResourceScope.hikari(env: Env.DataSource): HikariDataSource = autoCloseable {
  HikariDataSource(
    HikariConfig().apply {
      jdbcUrl = env.url
      username = env.username
      password = env.password
      connectionTimeout = env.connectionTimeout.inWholeMilliseconds
      // Hikari's 5 s default is not capped by the connection timeout.
      validationTimeout = env.connectionTimeout.inWholeMilliseconds
      // Whole seconds, so a dead host cannot outlive the pool's bound.
      addDataSourceProperty(
        "connectTimeout",
        env.connectionTimeout.toInt(DurationUnit.SECONDS).coerceAtLeast(1),
      )
      addDataSourceProperty("socketTimeout", env.socketTimeout.toInt(DurationUnit.SECONDS))
    },
  )
}
