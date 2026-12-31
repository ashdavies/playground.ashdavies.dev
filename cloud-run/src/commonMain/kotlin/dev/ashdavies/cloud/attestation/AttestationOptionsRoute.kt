package dev.ashdavies.cloud.attestation

import com.yubico.webauthn.RelyingParty
import com.yubico.webauthn.StartRegistrationOptions
import com.yubico.webauthn.data.PublicKeyCredentialCreationOptions
import com.yubico.webauthn.data.UserIdentity
import dev.ashdavies.cloud.CloudRunRoute
import dev.ashdavies.cloud.appcheck.appCheckAuthentication
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Routing
import io.ktor.server.routing.post
import kotlinx.serialization.Serializable
import java.util.concurrent.ConcurrentHashMap
import kotlin.uuid.Uuid
import com.yubico.webauthn.data.ByteArray as YubicoByteArray

@Serializable
private data class AttestationOptionsRequest(val username: String, val displayName: String)

@Inject
@ContributesIntoSet(AppScope::class)
internal class AttestationOptionsRoute(
    private val credentials: InMemoryCredentialRepository,
    private val relyingParty: suspend () -> RelyingParty,
) : CloudRunRoute {

    private val registrations = ConcurrentHashMap<YubicoByteArray, PublicKeyCredentialCreationOptions>()

    override fun Routing.invoke() = appCheckAuthentication {
        post("/attestation/options") {
            val request = call.receive<AttestationOptionsRequest>()

            if (request.username in credentials || registrations.values.any { it.user.name == request.username }) {
                return@post call.respond(HttpStatusCode.Conflict, mapOf("errorResponse" to "Username unavailable"))
            }

            val user = UserIdentity.builder()
                .name(request.username)
                .displayName(request.displayName)
                .id(YubicoByteArray(Uuid.generateV7().toByteArray()))
                .build()

            val options = relyingParty().startRegistration(StartRegistrationOptions.builder().user(user).build())
            registrations[options.challenge] = options

            call.respond(options.toCredentialsCreateJson())
        }
    }
}
