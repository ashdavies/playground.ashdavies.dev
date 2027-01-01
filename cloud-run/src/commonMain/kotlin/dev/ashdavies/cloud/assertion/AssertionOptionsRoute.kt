package dev.ashdavies.cloud.assertion

import com.yubico.webauthn.RelyingParty
import com.yubico.webauthn.StartAssertionOptions
import dev.ashdavies.cloud.CloudRunRoute
import dev.ashdavies.cloud.appcheck.appCheckAuthentication
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Routing
import io.ktor.server.routing.post
import kotlinx.serialization.Serializable
import kotlin.jvm.optionals.getOrNull

@Inject
@ContributesIntoSet(AppScope::class)
internal class AssertionOptionsRoute(
    private val assertions: PendingAssertions,
    private val relyingParty: suspend () -> RelyingParty,
) : CloudRunRoute {

    override fun Routing.invoke() = appCheckAuthentication {
        post("/assertion/options") {
            val request = call.receive<Request>()
            val assertion = relyingParty().startAssertion(
                StartAssertionOptions.builder()
                    .username(request.username)
                    .build(),
            )

            assertions[assertion.publicKeyCredentialRequestOptions.challenge] = assertion

            val options = assertion.publicKeyCredentialRequestOptions
            val response = Response(
                allowCredentials = options.allowCredentials.getOrNull()
                    ?.map { Response.Credential(it.type.id, it.id.base64Url) }
                    ?: emptyList(),
                challenge = options.challenge.base64Url,
                rpId = options.rpId,
            )

            call.respond(response)
        }
    }

    @Serializable
    private data class Request(val username: String)

    @Serializable
    private data class Response(
        val allowCredentials: List<Credential>,
        val challenge: String,
        val rpId: String,
    ) {

        @Serializable
        data class Credential(val type: String, val id: String)
    }
}
