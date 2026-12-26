package dev.ashdavies.playground

import app.cash.sqldelight.async.coroutines.awaitAsOne
import dev.ashdavies.http.common.models.toDatabaseEvent
import dev.ashdavies.playground.metro.await
import dev.ashdavies.playground.paging.EventsCallable
import dev.ashdavies.playground.paging.EventsRequest
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ExperimentalMetroCoroutinesApi
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SuspendLazy
import kotlinx.datetime.LocalDate

public fun interface EventsSync : suspend () -> Result<Unit>

@Inject
@ContributesBinding(AppScope::class)
@OptIn(ExperimentalMetroCoroutinesApi::class)
internal class PastEventsSync(
    private val databaseFactory: SuspendLazy<PlaygroundDatabase>,
    private val eventsCallable: EventsCallable,
) : EventsSync {

    override suspend operator fun invoke(): Result<Unit> = runCatching {
        val eventQueries = databaseFactory.await { it.eventQueries }
        val count = eventQueries.countAll().awaitAsOne()
        var startAt: LocalDate? = null

        do {
            val page = eventsCallable(EventsRequest(startAt, EventsRequest.Type.Past)).getOrThrow()

            eventQueries.transaction { page.forEach { eventQueries.upsert(it.toDatabaseEvent()) } }

            // Older pages are likely to still be up-to-date, and startAt is inclusive,
            // so a full page of events on one date would repeat indefinitely
            val next = page.lastOrNull()?.value?.dateStart?.takeIf {
                count == 0L && it != startAt
            }

            startAt = next
        } while (next != null)
    }
}
