package dev.ashdavies.cloud

import com.google.firebase.FirebaseApp
import dev.ashdavies.cloud.events.EventAggregateSource
import dev.ashdavies.cloud.events.FirebaseEventWriter
import dev.ashdavies.cloud.google.FirestoreBulkWriter
import dev.ashdavies.http.common.models.DomainEvent
import dev.ashdavies.http.common.models.DomainWrapper
import dev.ashdavies.playground.event.EventFixtures
import dev.zacsweers.metro.createGraph
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngineConfig
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import kotlinx.coroutines.Dispatchers
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.Json
import org.junit.Before
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock

private val DefaultHttpConfig: HttpClientConfig<out HttpClientEngineConfig>.() -> Unit = {
    install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
}

internal class ApplicationTest {

    @Before
    fun setUp() {
        requireNotNull(System.getenv("FIRESTORE_EMULATOR_HOST"))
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

private fun testMainApplication(block: suspend ApplicationTestBuilder.(HttpClient) -> Unit) = testApplication {
    val client = createClient(DefaultHttpConfig)
    val graph = createGraph<CloudRunGraph>()
    application { main(graph.routes) }
    block(client)
}
