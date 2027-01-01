package dev.ashdavies.cloud.assertion

import com.yubico.webauthn.AssertionRequest
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import java.util.concurrent.ConcurrentHashMap
import com.yubico.webauthn.data.ByteArray as YubicoByteArray

@Inject
@SingleIn(AppScope::class)
internal class PendingAssertions : MutableMap<YubicoByteArray, AssertionRequest> by ConcurrentHashMap()
