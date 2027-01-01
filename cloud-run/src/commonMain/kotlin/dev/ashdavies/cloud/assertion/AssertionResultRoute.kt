package dev.ashdavies.cloud.assertion

import com.google.firebase.auth.FirebaseAuth
import com.yubico.webauthn.FinishAssertionOptions
import com.yubico.webauthn.RelyingParty
import com.yubico.webauthn.data.PublicKeyCredential
import dev.ashdavies.cloud.CloudRunRoute
import dev.ashdavies.cloud.appcheck.appCheckAuthentication
import dev.ashdavies.cloud.attestation.InMemoryCredentialRepository
import dev.ashdavies.cloud.google.await
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receiveText
import io.ktor.server.response.respond
import io.ktor.server.routing.Routing
import io.ktor.server.routing.post
import kotlin.uuid.Uuid

@Inject
@ContributesIntoSet(AppScope::class)
internal class AssertionResultRoute(
    private val assertions: PendingAssertions,
    private val credentials: InMemoryCredentialRepository,
    private val firebaseAuth: FirebaseAuth,
    private val relyingParty: suspend () -> RelyingParty,
) : CloudRunRoute {

    override fun Routing.invoke() = appCheckAuthentication {
        post("/assertion/result") {
            val credential = PublicKeyCredential.parseAssertionResponseJson(call.receiveText())
            val request = assertions.remove(credential.response.clientData.challenge) ?: return@post call.respond(
                message = mapOf("errorMessage" to "Challenge not found"),
                status = HttpStatusCode.NotFound,
            )

            val result = relyingParty().finishAssertion(
                FinishAssertionOptions.builder()
                    .request(request)
                    .response(credential)
                    .build(),
            )

            if (!result.isSuccess) {
                return@post call.respond(HttpStatusCode.Unauthorized, mapOf("errorMessage" to "Assertion failed"))
            }

            credentials[result.username] = result.credential.toBuilder()
                .signatureCount(result.signatureCount)
                .build()

            val token = firebaseAuth
                .createCustomTokenAsync("${Uuid.fromByteArray(result.credential.userHandle.bytes)}")
                .await()

            call.respond(mapOf("token" to token))
        }
    }
}
