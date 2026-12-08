package conduit.env

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

// Only settings consumed by the dependency factory; no application routes in this fixture.
data class Env(val datasource: DataSource) {
  data class DataSource(
    val url: String,
    val username: String,
    val password: String,
    val connectionTimeout: Duration = 1.seconds,
    val socketTimeout: Duration = 30.seconds,
  )
}
