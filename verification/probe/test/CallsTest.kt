package conduit

import conduit.app.mvi.CallProblem
import conduit.app.mvi.attempt
import de.infix.testBalloon.framework.core.testSuite
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.fail
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException

private data object Other

val CallsTest by testSuite {
  test("malformed response is a protocol problem") {
    assertEquals(
      CallProblem.Unexpected,
      raised<CallProblem> { attempt<Unit> { throw SerializationException("bad JSON") } },
    )
  }
  test("offline is a transport problem") {
    assertEquals(
      CallProblem.Unreachable,
      raised<CallProblem> { attempt<Unit> { throw IOException("offline") } },
    )
  }
  test("a raise of the call itself passes through") {
    assertEquals(
      Other,
      raised<Any> { attempt<Unit> { raise(Other) } },
    )
  }
  test("cancellation propagates unchanged") {
    val cancellation = CancellationException("navigation")
    try {
      attempt<Unit>({ throw cancellation }) { _: CallProblem -> }
      fail("Cancellation was swallowed")
    } catch (actual: CancellationException) {
      assertSame(cancellation, actual)
    }
  }
  test("programming errors are not reported as offline") {
    val bug = IllegalStateException("bug")
    try {
      attempt<Unit>({ throw bug }) { _: CallProblem -> }
      fail("Bug was swallowed")
    } catch (actual: IllegalStateException) {
      assertSame(bug, actual)
    }
  }
}
