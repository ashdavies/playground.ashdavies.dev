package dev.ashdavies.cloud.assetlinks

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class DigitalAssetLink(
    @SerialName("relation") val relation: List<String>,
    @SerialName("target") val target: Target,
) {

    @Serializable
    data class Target(
        @SerialName("namespace") val namespace: String,
        @SerialName("package_name") val packageName: String,
        @SerialName("sha256_cert_fingerprints") val sha256CertFingerprints: List<String>,
    )

    companion object Relation {
        const val GET_LOGIN_CREDS = "delegate_permission/common.get_login_creds"
    }
}
