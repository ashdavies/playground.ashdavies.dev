package dev.ashdavies.cloud.assertion

import com.yubico.webauthn.AssertionRequest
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
import java.util.concurrent.ConcurrentHashMap
import com.yubico.webauthn.data.ByteArray as YubicoByteArray

@Serializable
private data class AssertionOptionsRequest(val username: String)

@Inject
@ContributesIntoSet(AppScope::class)
internal class AssertionOptionsRoute(private val relyingParty: suspend () -> RelyingParty) : CloudRunRoute {

    private val assertions = ConcurrentHashMap<YubicoByteArray, AssertionRequest>()

    override fun Routing.invoke() = appCheckAuthentication {
        post("/assertion/options") {
            val request = call.receive<AssertionOptionsRequest>()
            val options = relyingParty().startAssertion(
                StartAssertionOptions.builder()
                    .username(request.username)
                    .build(),
            )

            assertions[options.publicKeyCredentialRequestOptions.challenge] = options

            call.respond(options.toCredentialsGetJson())
        }
    }
}
