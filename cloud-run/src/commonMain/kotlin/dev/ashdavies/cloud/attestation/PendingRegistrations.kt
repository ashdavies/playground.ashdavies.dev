package dev.ashdavies.cloud.attestation

import com.yubico.webauthn.data.PublicKeyCredentialCreationOptions
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import java.util.concurrent.ConcurrentHashMap
import com.yubico.webauthn.data.ByteArray as YubicoByteArray

@Inject
@SingleIn(AppScope::class)
internal class PendingRegistrations :
    MutableMap<YubicoByteArray, PublicKeyCredentialCreationOptions> by ConcurrentHashMap()
