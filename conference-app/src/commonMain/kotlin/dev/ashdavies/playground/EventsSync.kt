package dev.ashdavies.playground

import dev.ashdavies.http.common.models.toDatabaseEvent
import dev.ashdavies.playground.paging.EventsCallable
import dev.ashdavies.playground.paging.EventsRequest
import dev.zacsweers.metro.ExperimentalMetroCoroutinesApi
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SuspendLazy
import kotlinx.datetime.LocalDate

public fun interface EventsSync : suspend () -> Result<Unit>

@Inject
@OptIn(ExperimentalMetroCoroutinesApi::class)
internal class PastEventsSync(
    private val databaseFactory: SuspendLazy<PlaygroundDatabase>,
    private val eventsCallable: EventsCallable,
) : EventsSync {

    // TODO Only fetch first page if existing content is found
    // TODO Verify wasmJs data storage
    override suspend operator fun invoke(): Result<Unit> = runCatching {
        val eventQueries = databaseFactory.await().eventQueries
        var startAt: LocalDate? = null

        while (true) {
            val page = eventsCallable(EventsRequest(startAt, EventsRequest.Type.Past)).getOrThrow()

            eventQueries.transaction {
                page.forEach {
                    eventQueries.upsert(it.toDatabaseEvent())
                }
            }

            // startAt is inclusive, so a full page of events on one date would repeat indefinitely
            val next = page.lastOrNull()?.value?.dateStart
            if (next == null || next == startAt) continue
            startAt = next
        }
    }
}
