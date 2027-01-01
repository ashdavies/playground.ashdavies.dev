package dev.ashdavies.cloud.attestation

import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.yubico.webauthn.RelyingParty
import com.yubico.webauthn.data.PublicKeyCredentialParameters
import com.yubico.webauthn.data.RelyingPartyIdentity
import dev.ashdavies.cloud.assetlinks.DigitalAssetLink
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlin.io.encoding.Base64

private object PasskeyModuleConfig {
    const val RP_ID = "api.ashdavies.dev"
    const val RP_NAME = "Playground"
}

@ContributesTo(AppScope::class)
internal interface PasskeyModule {

    @Provides
    fun firebaseAuth(firebaseApp: FirebaseApp): FirebaseAuth = FirebaseAuth.getInstance(firebaseApp)

    @Provides
    @SingleIn(AppScope::class)
    suspend fun relyingParty(
        credentials: InMemoryCredentialRepository,
        assetLinks: List<DigitalAssetLink>,
    ): RelyingParty = RelyingParty.builder()
        .identity(relyingPartyIdentity())
        .credentialRepository(credentials)
        .preferredPubkeyParams(listOf(PublicKeyCredentialParameters.ES256, PublicKeyCredentialParameters.RS256))
        .origins(relyingPartyOrigin(assetLinks))
        .build()

    private fun relyingPartyIdentity() = RelyingPartyIdentity.builder()
        .id(PasskeyModuleConfig.RP_ID)
        .name(PasskeyModuleConfig.RP_NAME)
        .build()

    private fun relyingPartyOrigin(assetLinks: List<DigitalAssetLink>) = assetLinks.flatMap { link ->
        link.target.sha256CertFingerprints.map {
            "android:apk-key-hash:" + it.urlSafeByteArray()
        } + "https://${PasskeyModuleConfig.RP_ID}"
    }.toSet()
}

private fun String.urlSafeByteArray() = Base64.UrlSafe
    .withPadding(Base64.PaddingOption.ABSENT)
    .encode(replace(":", "").hexToByteArray())
