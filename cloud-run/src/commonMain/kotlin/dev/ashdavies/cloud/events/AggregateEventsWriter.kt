package dev.ashdavies.cloud.events

import dev.zacsweers.metro.Inject

@Inject
internal class AggregateEventsWriter(
    private val aggregateProviders: Map<EventAggregateSource, EventAggregateProvider>,
    private val firebaseEventWriter: FirebaseEventWriter,
) {

    suspend operator fun invoke() = aggregateProviders.forEach { (source, provider) ->
        firebaseEventWriter.write(source, provider())
    }
}
