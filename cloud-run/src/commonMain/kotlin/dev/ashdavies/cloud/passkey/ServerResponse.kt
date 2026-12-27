package dev.ashdavies.cloud.passkey

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlin.uuid.Uuid
import com.yubico.webauthn.data.ByteArray as YubicoByteArray

@Serializable
internal data class ServerOptionsRequest(val username: String, val displayName: String? = null)

@Serializable
internal data class ServerResponse(val status: String, val errorMessage: String, val token: String? = null) {
    companion object {
        fun ok(token: String) = ServerResponse("ok", "", token)
        fun failed(errorMessage: String) = ServerResponse("failed", errorMessage)
    }
}

internal fun String.toServerResponse(): JsonObject {
    val options = Json.parseToJsonElement(this).jsonObject.getValue("publicKey").jsonObject
    return JsonObject(options + mapOf("status" to JsonPrimitive("ok"), "errorMessage" to JsonPrimitive("")))
}

internal val YubicoByteArray.uuid: Uuid
    get() = Uuid.fromByteArray(bytes)
