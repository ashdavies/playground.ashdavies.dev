package dev.ashdavies.cloud.passkey

import com.google.firebase.auth.FirebaseAuth
import com.yubico.webauthn.FinishRegistrationOptions
import com.yubico.webauthn.RegisteredCredential
import com.yubico.webauthn.RelyingParty
import com.yubico.webauthn.StartRegistrationOptions
import com.yubico.webauthn.data.PublicKeyCredential
import com.yubico.webauthn.data.PublicKeyCredentialCreationOptions
import com.yubico.webauthn.data.UserIdentity
import dev.ashdavies.cloud.CloudRunRoute
import dev.ashdavies.cloud.appcheck.appCheckAuthentication
import dev.ashdavies.cloud.google.await
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.request.receiveText
import io.ktor.server.response.respond
import io.ktor.server.routing.Routing
import io.ktor.server.routing.post
import java.util.concurrent.ConcurrentHashMap
import kotlin.uuid.Uuid
import com.yubico.webauthn.data.ByteArray as YubicoByteArray

@Inject
@ContributesIntoSet(AppScope::class)
internal class AttestationRoute(
    private val credentials: InMemoryCredentialRepository,
    private val firebaseAuth: FirebaseAuth,
    private val relyingParty: suspend () -> RelyingParty,
) : CloudRunRoute {

    private val registrations = ConcurrentHashMap<YubicoByteArray, PublicKeyCredentialCreationOptions>()

    override fun Routing.invoke() = appCheckAuthentication {
        post("/attestation/options") {
            val request = call.receive<ServerOptionsRequest>()

            if (request.username in credentials || registrations.values.any { it.user.name == request.username }) {
                return@post call.respond(HttpStatusCode.Conflict, ServerResponse.failed("Username unavailable"))
            }

            val user = UserIdentity.builder()
                .name(request.username)
                .displayName(request.displayName ?: request.username)
                .id(YubicoByteArray(Uuid.generateV7().toByteArray()))
                .build()

            val options = relyingParty().startRegistration(StartRegistrationOptions.builder().user(user).build())
            registrations[options.challenge] = options

            call.respond(options.toCredentialsCreateJson().toServerResponse())
        }

        post("/attestation/result") {
            val credential = PublicKeyCredential.parseRegistrationResponseJson(call.receiveText())
            val request = registrations.remove(credential.response.clientData.challenge)
                ?: return@post call.respond(HttpStatusCode.NotFound, ServerResponse.failed("Challenge not found"))

            val result = relyingParty().finishRegistration(
                FinishRegistrationOptions.builder()
                    .request(request)
                    .response(credential)
                    .build(),
            )

            credentials[request.user.name] = RegisteredCredential.builder()
                .credentialId(result.keyId.id)
                .userHandle(request.user.id)
                .publicKeyCose(result.publicKeyCose)
                .signatureCount(result.signatureCount)
                .build()

            val token = firebaseAuth.createCustomTokenAsync(request.user.id.uuid.toString()).await()
            call.respond(ServerResponse.ok(token))
        }
    }
}
