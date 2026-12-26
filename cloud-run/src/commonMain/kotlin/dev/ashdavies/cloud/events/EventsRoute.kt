package dev.ashdavies.cloud.events

import com.google.cloud.firestore.CollectionReference
import com.google.cloud.firestore.Query
import com.google.firebase.FirebaseApp
import com.google.firebase.cloud.FirestoreClient
import dev.ashdavies.cloud.CloudRunRoute
import dev.ashdavies.cloud.appcheck.appCheckAuthentication
import dev.ashdavies.cloud.google.attrs
import dev.ashdavies.cloud.google.getAndAwait
import dev.ashdavies.http.common.models.DomainEvent
import dev.ashdavies.http.common.models.DomainWrapper
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import io.ktor.server.response.respond
import io.ktor.server.routing.Routing
import io.ktor.server.routing.RoutingContext
import io.ktor.server.routing.get
import kotlinx.datetime.LocalDate
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.properties.Properties
import kotlinx.serialization.properties.decodeFromMap

private object EventsRouteDefaults {
    const val COLLECTION = "events"
    const val ORDER_BY = "dateStart"
    const val LIMIT = 100
}

@Inject
@ContributesIntoSet(AppScope::class)
internal class EventsRoute(firebaseApp: FirebaseApp, @Today private val today: LocalDate) : CloudRunRoute {

    private val firestore = FirestoreClient.getFirestore(firebaseApp)
    private val collection = firestore.collection(EventsRouteDefaults.COLLECTION)

    override fun Routing.invoke() = appCheckAuthentication {
        get("/events/upcoming") {
            call.respond(events(collection, Query.Direction.ASCENDING))
        }

        get("/events/past") {
            call.respond(events(collection, Query.Direction.DESCENDING))
        }
    }

    @OptIn(ExperimentalSerializationApi::class)
    private suspend fun RoutingContext.events(
        collection: CollectionReference,
        direction: Query.Direction,
    ): List<DomainWrapper<DomainEvent>> {
        val query = collection.orderBy(EventsRouteDefaults.ORDER_BY, direction)
            .startAt(call.request.queryParameters["startAt"] ?: "$today")
            .limit(call.request.queryParameters["limit"]?.toIntOrNull() ?: EventsRouteDefaults.LIMIT)
            .getAndAwait()

        return query.map { document ->
            DomainWrapper(
                value = Properties.decodeFromMap<DomainEvent>(document.data),
                attrs = document.data.attrs,
            )
        }
    }
}
