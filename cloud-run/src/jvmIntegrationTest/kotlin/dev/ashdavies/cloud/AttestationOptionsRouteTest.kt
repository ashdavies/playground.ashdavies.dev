package dev.ashdavies.cloud

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlin.test.Test
import kotlin.test.assertEquals

internal class AttestationOptionsRouteTest {

    @Test
    fun `should return attestation options for username`() = testMainApplication { client ->
        val response = client.attestationOptions(mapOf("username" to "ash", "displayName" to "Ash"))

        assertEquals(HttpStatusCode.OK, response.status)

        val expected = mapOf(
            "rp" to mapOf("id" to "api.ashdavies.dev"),
            "status" to "ok",
            "user" to mapOf(
                "displayName" to "Ash",
                "name" to "ash",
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
}

private suspend fun HttpClient.attestationOptions(request: Map<String, String>) = post("/attestation/options") {
    headers["X-Firebase-AppCheck"] = requireAppCheckToken()
    contentType(ContentType.Application.Json)
    setBody(request)
}

private fun requireAppCheckToken() = requireNotNull(JvmIntegrationTestBuildConfig.APP_CHECK_TOKEN) {
    "APP_CHECK_TOKEN was null"
}
