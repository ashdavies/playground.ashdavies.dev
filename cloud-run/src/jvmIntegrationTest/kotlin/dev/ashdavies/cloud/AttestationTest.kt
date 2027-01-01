package dev.ashdavies.cloud

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.test.assertEquals

// CBOR "none" attestation with zeroed authenticator data, enough to parse but never to verify
private const val NONE_ATTESTATION_OBJECT =
    "o2NmbXRkbm9uZWdhdHRTdG10oGhhdXRoRGF0YVglAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"

internal class AttestationTest {

    @Test
    fun `should return attestation options for username`() = testMainApplication { client ->
        val response = client.attestationOptions(mapOf("username" to "ash", "displayName" to "Ash"))

        assertEquals(HttpStatusCode.OK, response.status)

        val expected = AttestationOptionsResponse(
            publicKey = AttestationOptionsResponse.PublicKey(
                relyingParty = AttestationOptionsResponse.PublicKey.RelyingParty("Playground", "api.ashdavies.dev"),
                user = AttestationOptionsResponse.PublicKey.User("Ash", "ash"),
            ),
        )

        assertEquals(expected, response.body())
    }

    @Test
    fun `should reject username with pending registration`() = testMainApplication { client ->
        assertEquals(HttpStatusCode.OK, client.attestationOptions(mapOf("username" to "ash")).status)

        val response = client.attestationOptions(mapOf("username" to "ash"))

        assertEquals(HttpStatusCode.Conflict, response.status)
        assertEquals(mapOf("errorMessage" to "Username unavailable"), response.body<Map<String, String>>())
    }

    @Test
    fun `should reject result with unknown challenge`() = testMainApplication { client ->
        val response = client.attestationResult(challenge = "unknown")

        assertEquals(HttpStatusCode.NotFound, response.status)

        assertEquals(mapOf("errorMessage" to "Challenge not found"), response.body<Map<String, String>>())
    }

    @Test
    fun `should reject result with invalid attestation`() = testMainApplication { client ->
        val options = client.attestationOptions(mapOf("username" to "ash")).body<JsonObject>()
        val challenge = options.getValue("publicKey").jsonObject.getValue("challenge").jsonPrimitive.content

        val response = client.attestationResult(challenge)

        assertEquals(HttpStatusCode.BadRequest, response.status)

        assertEquals(mapOf("errorMessage" to "Registration failed"), response.body<Map<String, String>>())
    }
}

private suspend fun HttpClient.attestationOptions(request: Map<String, String>) = post("/attestation/options") {
    headers["X-Firebase-AppCheck"] = requireAppCheckToken()
    contentType(ContentType.Application.Json)
    setBody(request)
}

private suspend fun HttpClient.attestationResult(challenge: String) = post("/attestation/result") {
    headers["X-Firebase-AppCheck"] = requireAppCheckToken()
    contentType(ContentType.Application.Json)
    setBody(registrationResponse(challenge))
}

private fun requireAppCheckToken() = requireNotNull(JvmIntegrationTestBuildConfig.APP_CHECK_TOKEN) {
    "APP_CHECK_TOKEN was null"
}

private fun registrationResponse(challenge: String) = AttestationResultRequest(
    id = "AA",
    type = "public-key",
    response = AttestationResultRequest.Response(
        clientDataJSON = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT).encode(
            Json
                .encodeToString(ClientData("webauthn.create", challenge, "https://api.ashdavies.dev"))
                .encodeToByteArray(),
        ),
        attestationObject = NONE_ATTESTATION_OBJECT,
    ),
    clientExtensionResults = JsonObject(emptyMap()),
)

@Serializable
private data class AttestationOptionsResponse(val publicKey: PublicKey) {

    @Serializable
    data class PublicKey(
        @SerialName("rp") val relyingParty: RelyingParty,
        @SerialName("user") val user: User,
    ) {

        @Serializable
        data class RelyingParty(
            @SerialName("name") val name: String,
            @SerialName("id") val id: String,
        )

        @Serializable
        data class User(
            @SerialName("displayName") val displayName: String,
            @SerialName("name") val name: String,
        )
    }
}

@Serializable
private data class ClientData(val type: String, val challenge: String, val origin: String)

@Serializable
private data class AttestationResultRequest(
    val id: String,
    val type: String,
    val response: Response,
    val clientExtensionResults: JsonObject,
) {

    @Serializable
    data class Response(val clientDataJSON: String, val attestationObject: String)
}
