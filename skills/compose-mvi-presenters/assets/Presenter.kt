package conduit.app.mvi

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import app.cash.molecule.RecompositionMode
import app.cash.molecule.launchMolecule
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * A screen's logic: events in, one immutable model out. Written as a composable function, run by
 * Molecule.
 */
typealias Presenter<Event, Model> = @Composable (events: Flow<Event>) -> Model

/**
 * Keeps a [Presenter] running for as long as its navigation entry lives, across recomposition and
 * across an Android activity being recreated. It holds no logic of its own.
 */
class PresenterHost<Event, Model>(presenter: Presenter<Event, Model>) : ViewModel() {
  var presenter by mutableStateOf(presenter)

  private val events = Channel<Event>(capacity = 64)
  private val eventFlow = events.receiveAsFlow()

  val models: StateFlow<Model> =
    viewModelScope.launchMolecule(RecompositionMode.Immediate) {
      this@PresenterHost.presenter(eventFlow)
    }

  fun send(event: Event) {
    check(events.trySend(event).isSuccess) { "Presenter event queue is closed or full" }
  }

  override fun onCleared() {
    events.close()
  }
}

/** What [present] returns: the screen's current [model] and the function that sends it events. */
value class Presented<Event, Model>(val model: Model, val send: (Event) -> Unit)

/** The current model of [presenter] and the function that sends it events. */
@Composable
inline fun <reified Event, reified Model> present(
  key: String? = null,
  noinline presenter: Presenter<Event, Model>,
): Presented<Event, Model> {
  val host = viewModel(key = key) { PresenterHost(presenter) }
  SideEffect { host.presenter = presenter }
  val model by host.models.collectAsStateWithLifecycle()
  return Presented(model, host::send)
}
