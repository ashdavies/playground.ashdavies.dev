package dev.ashdavies.cloud.passkey

import com.google.firebase.auth.FirebaseAuth
import com.yubico.webauthn.AssertionRequest
import com.yubico.webauthn.FinishAssertionOptions
import com.yubico.webauthn.RelyingParty
import com.yubico.webauthn.StartAssertionOptions
import com.yubico.webauthn.data.PublicKeyCredential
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
import com.yubico.webauthn.data.ByteArray as YubicoByteArray

@Inject
@ContributesIntoSet(AppScope::class)
internal class AssertionRoute(
    private val credentials: InMemoryCredentialRepository,
    private val firebaseAuth: FirebaseAuth,
    private val relyingParty: suspend () -> RelyingParty,
) : CloudRunRoute {

    private val assertions = ConcurrentHashMap<YubicoByteArray, AssertionRequest>()

    override fun Routing.invoke() = appCheckAuthentication {
        post("/assertion/options") {
            val request = call.receive<ServerOptionsRequest>()
            val options = relyingParty().startAssertion(
                StartAssertionOptions.builder()
                    .username(request.username)
                    .build(),
            )

            assertions[options.publicKeyCredentialRequestOptions.challenge] = options

            call.respond(options.toCredentialsGetJson().toServerResponse())
        }

        post("/assertion/result") {
            val credential = PublicKeyCredential.parseAssertionResponseJson(call.receiveText())
            val request = assertions.remove(credential.response.clientData.challenge)
                ?: return@post call.respond(HttpStatusCode.NotFound, ServerResponse.failed("Challenge not found"))

            val result = relyingParty().finishAssertion(
                FinishAssertionOptions.builder()
                    .request(request)
                    .response(credential)
                    .build(),
            )

            if (!result.isSuccess) {
                return@post call.respond(HttpStatusCode.Unauthorized, ServerResponse.failed("Assertion failed"))
            }

            credentials[result.username] = result.credential.toBuilder()
                .signatureCount(result.signatureCount)
                .build()

            val token = firebaseAuth.createCustomTokenAsync(
                result.credential
                    .userHandle.uuid
                    .toString(),
            ).await()

            call.respond(ServerResponse.ok(token))
        }
    }
}
