package dev.ashdavies.playground

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.slack.circuit.foundation.Circuit
import dev.ashdavies.content.PlatformContext
import dev.zacsweers.metro.Provides

internal interface ConferenceGraph {

    val circuit: Circuit

    val eventsSync: EventsSync

    fun interface Factory<T : ConferenceGraph> {

        fun create(@Provides context: PlatformContext): T
    }
}

@Composable
internal fun <T : ConferenceGraph> rememberConferenceGraph(
    factory: ConferenceGraph.Factory<T>,
    context: PlatformContext,
): T = remember(context) { factory.create(context) }
