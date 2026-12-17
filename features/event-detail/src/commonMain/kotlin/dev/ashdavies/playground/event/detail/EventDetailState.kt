package dev.ashdavies.playground.event.detail

import com.slack.circuit.runtime.CircuitUiState
import dev.ashdavies.http.common.models.EventAttrs
import dev.ashdavies.playground.event.Event
import dev.ashdavies.playground.event.formatDateRange
import kotlinx.datetime.LocalDate
import kotlin.uuid.Uuid

private val Event.thumbnailImageSeed: Long
    get() = "$name$location"
        .hashCode()
        .toLong()

public data class EventDetailState(
    public val itemState: ItemState,
    public val eventSink: (Event) -> Unit,
) : CircuitUiState {

    public sealed interface ItemState {

        public data object Loading : ItemState

        public data class Done(
            public val item: Item.Detail,
            public val history: List<Item.History>,
        ) : ItemState {

            public sealed interface Item {
                public data class Detail(
                    public val thumbnailImageSeed: Long,
                    public val name: String,
                    public val imageUrl: String?,
                    public val date: String,
                    public val location: String,
                    public val cfp: Cfp?,
                ) : Item {

                    public data class Cfp(
                        public val site: String,
                        public val start: LocalDate,
                        public val end: LocalDate,
                    )
                }

                public data class History(
                    public val thumbnailImageSeed: Long,
                    public val uuid: Uuid,
                    public val year: String,
                ) : Item
            }
        }
    }

    public sealed interface Event : CircuitUiState {

        public data class HistoryItemClick(public val index: Int) : Event

        public data object BackPressed : Event
    }
}

public fun Event.toEventDetailItem(): EventDetailState.ItemState.Done.Item.Detail {
    return EventDetailState.ItemState.Done.Item.Detail(
        thumbnailImageSeed = thumbnailImageSeed,
        name = name,
        imageUrl = attrs.imageUrl,
        date = formatDateRange(dateStart, dateEnd),
        location = location,
        cfp = attrs.toCfpOrNull(),
    )
}

public fun Event.toEventHistoryItem(): EventDetailState.ItemState.Done.Item.History {
    return EventDetailState.ItemState.Done.Item.History(
        thumbnailImageSeed = thumbnailImageSeed,
        uuid = uuid,
        year = "${dateStart.year}",
    )
}

@Suppress("ReturnCount")
public fun EventAttrs.toCfpOrNull(): EventDetailState.ItemState.Done.Item.Detail.Cfp? {
    return EventDetailState.ItemState.Done.Item.Detail.Cfp(
        site = cfpSite ?: return null,
        start = cfpStart
            ?.let(LocalDate::parse)
            ?: return null,
        end = cfpEnd
            ?.let(LocalDate::parse)
            ?: return null,
    )
}
