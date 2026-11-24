package conduit

import de.infix.testBalloon.framework.core.Test
import de.infix.testBalloon.framework.core.TestConfig
import de.infix.testBalloon.framework.core.TestElement
import de.infix.testBalloon.framework.core.TestExecutionReport
import de.infix.testBalloon.framework.core.TestSession
import de.infix.testBalloon.framework.core.executionReport
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Applies [FailureSummary] to every test of this module. TestBalloon finds this class by itself.
 */
class ModuleTestSession :
  TestSession(
    testConfig =
      TestConfig.executionReport(FailureSummary(module = "server", ownPackage = "conduit")),
  )

/**
 * Prints one block at the end of the run: the counts, and for every failure its path, its message
 * and the stack frames in [ownPackage]. Everything between the two marker lines is the result.
 */
class FailureSummary(private val module: String, private val ownPackage: String) :
  TestExecutionReport() {
  private val failures = mutableListOf<Failed>()
  private var passed = 0
  // Concurrent tests report from several threads.
  private val mutex = Mutex()

  override suspend fun add(event: TestElement.Event) {
    if (event !is TestElement.Event.Finished) return
    val element = event.element
    val failure = event.throwable
    mutex.withLock {
      when {
        failure != null ->
          failures += Failed(element.testElementPath.toString().trim('«', '»'), failure)
        element is Test -> passed++
      }
    }
    if (element is TestSession) println(summary())
  }

  private fun summary(): String = buildString {
    appendLine("=== TESTS $module: ${failures.size} failed, $passed passed")
    // A failure many tests share (no database, say) is printed once, with a few of its tests named.
    for (same in failures.groupBy { it.failure.headline() }.values) {
      val (path, failure) = same.first()
      appendLine("FAILED $path")
      appendLine("  ${failure.headline()}")
      failure
        .stackTraceToString()
        .lineSequence()
        .filter { "at $ownPackage." in it && ".kt:" in it }
        .take(6)
        .forEach { appendLine("    ${it.trim()}") }
      val others = same.drop(1)
      if (others.isEmpty()) continue
      appendLine("  the same failure in ${others.size} more:")
      others.take(NAMED).forEach { appendLine("FAILED ${it.path}") }
      if (others.size > NAMED) appendLine("  ... ${others.size - NAMED} more")
    }
    append("=== END")
  }
}

private const val NAMED = 3

private fun Throwable.headline(): String = "${this::class.simpleName}: $message"

private value class Failed(val path: String, val failure: Throwable)
