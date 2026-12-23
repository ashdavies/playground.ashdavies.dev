package dev.ashdavies.playground.paging

import androidx.paging.ExperimentalPagingApi
import androidx.paging.InvalidatingPagingSourceFactory
import androidx.paging.Pager
import androidx.paging.PagingConfig
import dev.ashdavies.paging.PagerConfig
import dev.ashdavies.paging.PagerFactory
import dev.ashdavies.playground.PlaygroundDatabase
import dev.ashdavies.playground.event.Event
import dev.ashdavies.playground.metro.map
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ExperimentalMetroCoroutinesApi
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SuspendLazy
import kotlinx.coroutines.Dispatchers
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.coroutines.CoroutineContext
import kotlin.time.Clock

@ExperimentalMetroCoroutinesApi
@ContributesBinding(AppScope::class)
internal class EventPagerFactory(
    private val databaseFactory: SuspendLazy<PlaygroundDatabase>,
    private val eventsCallable: EventsCallable,
    private val clock: Clock,
    private val coroutineContext: CoroutineContext,
) : PagerFactory<Int, Event> {

    @Inject constructor(
        databaseFactory: SuspendLazy<PlaygroundDatabase>,
        eventsCallable: EventsCallable,
        clock: Clock,
    ) : this(
        databaseFactory = databaseFactory,
        eventsCallable = eventsCallable,
        clock = clock,
        coroutineContext = Dispatchers.Main,
    )

    @OptIn(ExperimentalPagingApi::class)
    override suspend fun create(config: PagerConfig<Int>): Pager<Int, Event> = databaseFactory.map { database ->
        val eventQueries = database.eventQueries
        val today = clock.todayIn(TimeZone.currentSystemDefault())

        val pagingSourceFactory = InvalidatingPagingSourceFactory {
            AsyncOffsetQueryPagingSource(
                countQuery = eventQueries.countUpcoming(today),
                transacter = eventQueries,
                context = coroutineContext,
                queryProvider = { limit, offset ->
                    eventQueries.getUpcomingAscending(
                        today = today,
                        limit = limit,
                        offset = offset,
                    )
                },
                placeholderCount = config.placeholderCount,
            )
        }

        Pager(
            config = PagingConfig(config.pageSize),
            initialKey = config.initialKey,
            remoteMediator = EventsRemoteMediator(
                eventQueries = eventQueries,
                eventsCallable = eventsCallable,
                onInvalidate = pagingSourceFactory::invalidate,
            ),
            pagingSourceFactory = pagingSourceFactory::invoke,
        )
    }.await()
}
