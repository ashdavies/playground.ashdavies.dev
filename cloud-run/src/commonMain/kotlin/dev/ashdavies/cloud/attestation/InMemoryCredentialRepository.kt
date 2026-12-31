package dev.ashdavies.cloud.attestation

import com.yubico.webauthn.CredentialRepository
import com.yubico.webauthn.RegisteredCredential
import com.yubico.webauthn.data.PublicKeyCredentialDescriptor
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import java.util.Optional
import java.util.concurrent.ConcurrentHashMap
import com.yubico.webauthn.data.ByteArray as YubicoByteArray

@Inject
@SingleIn(AppScope::class)
internal class InMemoryCredentialRepository : CredentialRepository {

    private val credentials = ConcurrentHashMap<String, RegisteredCredential>()

    operator fun contains(username: String): Boolean = credentials.containsKey(username)

    operator fun set(username: String, credential: RegisteredCredential) {
        credentials[username] = credential
    }

    override fun getCredentialIdsForUsername(username: String) = setOfNotNull(
        credentials[username]?.let { PublicKeyCredentialDescriptor.builder().id(it.credentialId).build() },
    )

    override fun getUserHandleForUsername(username: String) = Optional.ofNullable(
        credentials[username]?.userHandle,
    )

    override fun getUsernameForUserHandle(userHandle: YubicoByteArray) = Optional.ofNullable(
        credentials.entries.firstOrNull { it.value.userHandle == userHandle }?.key,
    )

    override fun lookup(credentialId: YubicoByteArray, userHandle: YubicoByteArray) = Optional.ofNullable(
        lookupAll(credentialId).firstOrNull { it.userHandle == userHandle },
    )

    override fun lookupAll(credentialId: YubicoByteArray) = credentials.values.filterTo(mutableSetOf()) {
        it.credentialId == credentialId
    }
}
