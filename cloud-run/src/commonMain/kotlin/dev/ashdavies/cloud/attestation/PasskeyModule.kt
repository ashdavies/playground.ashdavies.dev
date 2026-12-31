package dev.ashdavies.cloud.attestation

import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.yubico.webauthn.RelyingParty
import com.yubico.webauthn.data.RelyingPartyIdentity
import dev.ashdavies.cloud.assetlinks.DigitalAssetLink
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlin.io.encoding.Base64

private object PasskeyModuleDefaults {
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
        .identity(
            RelyingPartyIdentity.builder()
                .id(PasskeyModuleDefaults.RP_ID)
                .name(PasskeyModuleDefaults.RP_NAME)
                .build(),
        )
        .credentialRepository(credentials)
        .origins(
            assetLinks
                .flatMap { it.target.sha256CertFingerprints }
                .mapTo(mutableSetOf()) { it.toApkKeyHash() }
                .also { println("=== PasskeyModule.relyingParty.origins = $it") },
        )
        .build()
        .also { println("=== PasskeyModule.relyingParty = $it") }
}

private fun String.toApkKeyHash(): String = "android:apk-key-hash:" +
    Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT).encode(
        replace(":", "").hexToByteArray(),
    )
