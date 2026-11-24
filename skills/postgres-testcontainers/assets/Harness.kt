package conduit

import arrow.core.raise.Raise
import arrow.core.raise.recover
import arrow.fx.coroutines.Resource
import arrow.fx.coroutines.ResourceScope
import arrow.fx.coroutines.allocate
import arrow.fx.coroutines.resource
import arrow.fx.coroutines.resourceScope
import conduit.env.Dependencies
import conduit.env.Env
import conduit.env.dependencies
import conduit.persistence.Persistence
import de.infix.testBalloon.framework.core.TestSuite
import de.infix.testBalloon.framework.shared.TestRegistering
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngineConfig
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.runTestApplication
import java.util.concurrent.atomic.AtomicInteger
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.postgresql.ds.PGSimpleDataSource
import org.testcontainers.postgresql.PostgreSQLContainer

/**
 * One PostgreSQL container and one database every test shares, migrated by `dependencies`. Tests
 * run concurrently and nothing is emptied between them: a test reads and changes only its own rows.
 */
object TestEnvironment {
  private val container by lazy {
    PostgreSQLContainer("postgres:17-alpine").apply { start() }
  }
  private val mutex = Mutex()
  @Volatile private var cached: Dependencies? = null
  private val databases = AtomicInteger()

  /** For a test that needs JDBC itself: unpooled connections to the shared database. */
  val dataSource: PGSimpleDataSource by lazy { dataSource(container.databaseName) }

  private fun dataSource(database: String): PGSimpleDataSource =
    PGSimpleDataSource().apply {
      serverNames = arrayOf(container.host)
      portNumbers = intArrayOf(container.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT))
      databaseName = database
      user = container.username
      password = container.password
    }

  /**
   * What a test's server is configured with. Every group the application's `Env` has goes here,
   * with the value tests want: one hash iteration, a short lifetime.
   */
  private fun env(source: PGSimpleDataSource): Env =
    Env(
      Env.Server("localhost", 8080),
      Env.DataSource(
        source.getURL(),
        container.username,
        container.password,
        connectionTimeout = 1.seconds,
        socketTimeout = 30.seconds,
      ),
    )

  @OptIn(DelicateCoroutinesApi::class)
  suspend fun dependencies(): Dependencies =
    cached
      ?: mutex.withLock {
        cached
          ?: run {
            // Process-lifetime fixture: never released, Testcontainers removes the container.
            val (real = first) = resource { dependencies(env(dataSource), dataSource) }.allocate()
            real.also { cached = it }
          }
      }

  /**
   * A database of its own on the same container, migrated like the shared one and dropped on
   * release: for a test of an operation over a whole table (a job that deletes every expired row, a
   * feed of every article), which no choice of data separates from the other tests.
   */
  val ownDatabase: Resource<Dependencies> = resource {
    val name = "own_${databases.incrementAndGet()}"
    install({ execute("CREATE DATABASE $name") }) { _, _ ->
      execute("DROP DATABASE $name WITH (FORCE)")
    }
    val source = dataSource(name)
    dependencies(env(source), source)
  }

  private suspend fun execute(sql: String) {
    withContext(Dispatchers.IO) {
      dataSource.connection.use { connection ->
        connection.createStatement().use { statement ->
          val _ = statement.execute(sql)
        }
      }
    }
  }
}

/**
 * A name no other test has, the label and nine characters: `unique("ada")` is `ada-1f9k3x7q`.
 * Whatever must be unique in a table (a username, an email address) is built from one.
 */
fun unique(label: String = "user"): String =
  "$label-${Random.nextLong(0, 36L * 36 * 36 * 36 * 36 * 36 * 36 * 36).toString(36).padStart(8, '0')}"

class TestClock(var time: Instant = Instant.fromEpochSeconds(Clock.System.now().epochSeconds)) :
  Clock {
  override fun now(): Instant = time

  fun advance(by: Duration) {
    time += by
  }
}

private suspend fun ResourceScope.dependencies(ownDatabase: Boolean): Dependencies =
  if (ownDatabase) TestEnvironment.ownDatabase.bind() else TestEnvironment.dependencies()

/** A test against the database alone. [ownDatabase] gives it [TestEnvironment.ownDatabase]. */
@TestRegistering
fun TestSuite.database(
  name: String,
  ownDatabase: Boolean = false,
  block: suspend (Persistence) -> Unit,
) = test(name) { resourceScope { block(dependencies(ownDatabase).persistence) } }

/**
 * A test against the running application, with a clock of its own. [ownDatabase] gives it
 * [TestEnvironment.ownDatabase].
 */
@TestRegistering
fun TestSuite.conduit(
  name: String,
  ownDatabase: Boolean = false,
  block: suspend Conduit.() -> Unit,
) =
  test(name) {
    resourceScope {
      val shared = dependencies(ownDatabase)
      val clock = TestClock()
      // Shared: what holds the database. Per test: the clock, and whatever is built from it.
      val dependencies = Dependencies(shared.persistence, clock)
      runTestApplication {
        application { app(dependencies) }
        Conduit(this, clock, dependencies.persistence).block()
      }
    }
  }

/**
 * What a test body sees. It grows with the application: a client that is signed in, a request
 * helper, a query for the test's own rows (`ktor-endpoint-tests`).
 */
class Conduit(
  private val application: ApplicationTestBuilder,
  val clock: TestClock,
  val persistence: Persistence,
) {
  val anonymous: HttpClient = client()

  fun client(configure: HttpClientConfig<out HttpClientEngineConfig>.() -> Unit = {}): HttpClient =
    application.createClient {
      install(ContentNegotiation) { json() }
      configure()
    }
}

/**
 * The value [block] builds; the test fails with what it raised. For test data that is valid by
 * design: `valid { Username("ada") }`.
 */
inline fun <A> valid(block: Raise<Any?>.() -> A): A =
  recover(block) { e: Any? -> error("invalid test value: $e") }

/**
 * What [block] raised, or null when it returned: `assertEquals(InvalidRequest(fields), raised {
 * Registration(request) })`.
 */
inline fun <E> raised(block: Raise<E>.() -> Any?): E? =
  recover(
    {
      val _ = block(this)
      null
    },
  ) { e: E ->
    e
  }
