package dev.ashdavies.playground

import com.slack.circuit.foundation.Circuit
import dev.ashdavies.content.PlatformContext
import dev.zacsweers.metro.Provides

internal interface ConferenceGraph {

    val circuit: Circuit

    fun interface Factory<T : ConferenceGraph> {

        fun create(@Provides context: PlatformContext): T
    }
}
