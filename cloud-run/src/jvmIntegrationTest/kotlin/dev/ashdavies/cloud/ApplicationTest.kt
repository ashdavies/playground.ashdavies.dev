package dev.ashdavies.cloud

import com.google.firebase.FirebaseApp
import dev.ashdavies.cloud.events.EventAggregateSource
import dev.ashdavies.cloud.events.FirebaseEventWriter
import dev.ashdavies.cloud.google.FirestoreBulkWriter
import dev.ashdavies.http.common.models.DomainEvent
import dev.ashdavies.http.common.models.DomainWrapper
import dev.ashdavies.playground.event.EventFixtures
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.coroutines.Dispatchers
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.junit.Before
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock

internal class ApplicationTest {

    @Before
    fun setUp() {
        requireNotNull(System.getenv("FIRESTORE_EMULATOR_HOST"))
        // TODO Clear emulator on tear down
    }

    @Test
    fun `should aggregate and fetch upcoming events`() = testMainApplication { client ->
        suspend fun HttpClient.getUpcomingEvents(appCheckToken: String) = get("/events/upcoming") {
            headers["X-Firebase-AppCheck"] = appCheckToken
            contentType(ContentType.Application.Json)
        }

        val empty = client.getUpcomingEvents(appCheckToken())

        assertEquals(HttpStatusCode.OK, empty.status)

        assertTrue(
            actual = empty
                .body<List<DomainWrapper<DomainEvent>>>()
                .isEmpty(),
        )

        FirebaseEventWriter(
            provider = FirestoreBulkWriter.Provider(FirebaseApp.getInstance()),
            context = Dispatchers.Unconfined,
        ).write(
            source = EventAggregateSource.AndroidStudyGroup,
            value = EventFixtures.upcoming { it },
        )

        val aggregated = client.getUpcomingEvents(appCheckToken())

        assertEquals(HttpStatusCode.OK, aggregated.status)

        val today = Clock.System.now()
            .toLocalDateTime(TimeZone.UTC)
            .date

        aggregated
            .body<List<DomainWrapper<DomainEvent>>>()
            .onEach { assertTrue(it.value.dateStart > today) }
            .also { assertFalse(it.isEmpty()) }
    }
}

private fun appCheckToken() = requireNotNull(JvmIntegrationTestBuildConfig.APP_CHECK_TOKEN) {
    "APP_CHECK_TOKEN was null"
}
