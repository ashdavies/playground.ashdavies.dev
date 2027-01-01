package dev.ashdavies.cloud.attestation

import com.yubico.webauthn.RelyingParty
import com.yubico.webauthn.StartRegistrationOptions
import com.yubico.webauthn.data.AuthenticatorSelectionCriteria
import com.yubico.webauthn.data.ResidentKeyRequirement
import com.yubico.webauthn.data.UserIdentity
import dev.ashdavies.cloud.CloudRunRoute
import dev.ashdavies.cloud.appcheck.appCheckAuthentication
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.Routing
import io.ktor.server.routing.post
import kotlinx.serialization.Serializable
import kotlin.uuid.Uuid
import com.yubico.webauthn.data.ByteArray as YubicoByteArray

@Inject
@ContributesIntoSet(AppScope::class)
internal class AttestationOptionsRoute(
    private val credentials: InMemoryCredentialRepository,
    private val registrations: PendingRegistrations,
    private val relyingParty: suspend () -> RelyingParty,
) : CloudRunRoute {

    override fun Routing.invoke() = appCheckAuthentication {
        post("/attestation/options") {
            val request = call.receive<Request>()

            if (request.username in credentials || registrations.values.any { it.user.name == request.username }) {
                return@post call.respond(HttpStatusCode.Conflict, mapOf("errorMessage" to "Username unavailable"))
            }

            val user = UserIdentity.builder()
                .name(request.username)
                .displayName(request.displayName)
                .id(YubicoByteArray(Uuid.generateV7().toByteArray()))
                .build()

            val options = relyingParty().startRegistration(
                StartRegistrationOptions.builder()
                    .user(user)
                    .authenticatorSelection(
                        AuthenticatorSelectionCriteria.builder()
                            .residentKey(ResidentKeyRequirement.REQUIRED)
                            .build(),
                    )
                    .build(),
            )

            registrations[options.challenge] = options

            call.respondText(options.toCredentialsCreateJson(), ContentType.Application.Json)
        }
    }

    @Serializable
    private data class Request(val username: String, val displayName: String = username)
}
