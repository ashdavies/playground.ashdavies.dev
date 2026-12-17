package dev.ashdavies.playground.event.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import app.cash.sqldelight.async.coroutines.awaitAsOne
import app.cash.sqldelight.coroutines.mapToList
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.ashdavies.playground.event.EventScreen
import dev.ashdavies.playground.event.common.PlaygroundDatabase
import dev.ashdavies.playground.metro.map
import dev.ashdavies.playground.metro.mapAsFlow
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ExperimentalMetroCoroutinesApi
import dev.zacsweers.metro.SuspendLazy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

@AssistedInject
@ExperimentalMetroCoroutinesApi
internal class EventDetailPresenter(
    @Assisted private val screen: EventScreen.Detail,
    @Assisted private val navigator: Navigator,
    private val database: SuspendLazy<PlaygroundDatabase>,
) : Presenter<EventDetailState> {

    @Composable
    override fun present(): EventDetailState {
        val itemState by produceState<EventDetailState.ItemState>(
            initialValue = EventDetailState.ItemState.Loading,
            key1 = screen.uuid,
        ) {
            value = EventDetailState.ItemState.Done(
                item = database
                    .map { it.eventQueries.getByUuid(screen.uuid) }
                    .await()
                    .awaitAsOne()
                    .toEventDetailItem(),
                history = database
                    .mapAsFlow { it.eventQueries.getAllWithNameAndLocationDescending(screen.uuid) }
                    .mapToList(Dispatchers.Default)
                    .map { list -> list.map { it.toEventHistoryItem() } }
                    .first(),
            )
        }

        val history = (itemState as? EventDetailState.ItemState.Done)?.history.orEmpty()

        return EventDetailState(
            itemState = itemState,
            eventSink = { event ->
                when (event) {
                    is EventDetailState.Event.HistoryItemClick -> navigator.goTo(
                        screen = EventScreen.Detail(history[event.index].uuid),
                    )

                    is EventDetailState.Event.BackPressed -> navigator.pop()
                }
            },
        )
    }

    @AssistedFactory
    @CircuitInject(EventScreen.Detail::class, AppScope::class)
    fun interface Factory {
        operator fun invoke(
            screen: EventScreen.Detail,
            navigator: Navigator,
        ): EventDetailPresenter
    }
}
