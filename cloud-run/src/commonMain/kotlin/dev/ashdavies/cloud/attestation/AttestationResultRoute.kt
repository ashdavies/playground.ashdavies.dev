package dev.ashdavies.cloud.attestation

import com.google.firebase.auth.FirebaseAuth
import com.yubico.webauthn.FinishRegistrationOptions
import com.yubico.webauthn.RegisteredCredential
import com.yubico.webauthn.RelyingParty
import com.yubico.webauthn.data.PublicKeyCredential
import com.yubico.webauthn.data.PublicKeyCredentialCreationOptions
import dev.ashdavies.cloud.CloudRunRoute
import dev.ashdavies.cloud.appcheck.appCheckAuthentication
import dev.ashdavies.cloud.google.await
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receiveText
import io.ktor.server.response.respond
import io.ktor.server.routing.Routing
import io.ktor.server.routing.post
import java.util.concurrent.ConcurrentHashMap
import kotlin.uuid.Uuid
import com.yubico.webauthn.data.ByteArray as YubicoByteArray

@Inject
@ContributesIntoSet(AppScope::class)
internal class AttestationResultRoute(
    private val credentials: InMemoryCredentialRepository,
    private val firebaseAuth: FirebaseAuth,
    private val relyingParty: suspend () -> RelyingParty,
) : CloudRunRoute {

    private val registrations = ConcurrentHashMap<YubicoByteArray, PublicKeyCredentialCreationOptions>()

    override fun Routing.invoke() = appCheckAuthentication {
        post("/attestation/result") {
            val credential = PublicKeyCredential.parseRegistrationResponseJson(call.receiveText())
            val request = registrations.remove(credential.response.clientData.challenge) ?: return@post call.respond(
                message = mapOf("errorMessage" to "Challenge not found"),
                status = HttpStatusCode.NotFound,
            )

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

            val token = firebaseAuth
                .createCustomTokenAsync("${Uuid.fromByteArray(request.user.id.bytes)}")
                .await()

            call.respond(mapOf("token" to token))
        }
    }
}
