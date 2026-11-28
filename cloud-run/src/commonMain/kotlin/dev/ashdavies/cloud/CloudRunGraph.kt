package dev.ashdavies.cloud

import com.google.firebase.FirebaseApp
import dev.ashdavies.asg.AsgService
import dev.ashdavies.cloud.appcheck.appCheck
import dev.ashdavies.cloud.events.AggregateEventsWriter
import dev.ashdavies.cloud.google.GoogleApiException
import dev.ashdavies.http.common.models.XVersionName
import dev.ashdavies.http.defaultHttpClient
import dev.ashdavies.http.throwClientRequestExceptionAs
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpCallValidator
import io.ktor.http.HttpHeaders
import io.ktor.serialization.Configuration
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.calllogging.CallLogging
import io.ktor.server.plugins.compression.Compression
import io.ktor.server.plugins.compression.CompressionConfig
import io.ktor.server.plugins.conditionalheaders.ConditionalHeaders
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.defaultheaders.DefaultHeaders
import io.ktor.server.routing.Route
import io.ktor.server.routing.Routing
import io.ktor.server.routing.routing
import kotlinx.serialization.json.Json

@DependencyGraph(AppScope::class)
internal interface CloudRunGraph {

    val aggregateEventsJob: AggregateEventsWriter
    val embeddedServer: EmbeddedServer<*, *>
    val routes: Set<CloudRunRoute>

    @Provides
    fun asgService(httpClient: HttpClient): AsgService = AsgService(httpClient)

    @Provides
    fun embeddedServer(routes: Set<CloudRunRoute>): EmbeddedServer<*, *> = embeddedServer(
        module = { main(routes) },
        factory = Netty,
        port = System.getenv("PORT")
            ?.toIntOrNull()
            ?: 8080,
    )

    @Provides
    @SingleIn(AppScope::class)
    fun firebaseApp(): FirebaseApp = FirebaseApp.getApps()
        .firstOrNull { it.name == FirebaseApp.DEFAULT_APP_NAME }
        ?: FirebaseApp.initializeApp()

    @Provides
    fun httpClient(): HttpClient = defaultHttpClient {
        install(HttpCallValidator) {
            throwClientRequestExceptionAs<GoogleApiException>()
        }

        expectSuccess = true
    }

    @Provides
    fun json(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }
}

internal fun Application.main(routes: Set<CloudRunRoute>) {
    install(Authentication) { appCheck(requireProjectNumber()) }

    install(CallLogging)
    install(Compression, CompressionConfig::default)
    install(ContentNegotiation, Configuration::json)
    install(ConditionalHeaders)

    install(DefaultHeaders) {
        header(HttpHeaders.XVersionName, BuildConfig.VERSION_NAME)
    }

    routing(routes)
}

private fun Application.routing(routes: Set<CloudRunRoute>) = routing {
    routes.forEach { with(it) { invoke() } }
}

public interface CloudRunRoute {
    public operator fun Routing.invoke(): Route
}

private fun requireProjectNumber() = requireNotNull(BuildConfig.PROJECT_NUMBER) {
    "PROJECT_NUMBER was null"
}
