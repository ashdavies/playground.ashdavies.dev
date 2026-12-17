package dev.ashdavies.playground.event

import com.slack.circuit.serialization.CircuitSerializable
import com.slack.circuitx.adaptive.ExperimentalCircuitAdaptiveApi
import com.slack.circuitx.adaptive.PaneScreen
import com.slack.circuitx.adaptive.PaneStyle
import dev.zacsweers.metro.AppScope
import kotlinx.serialization.Serializable
import kotlin.uuid.Uuid

@Serializable
@OptIn(ExperimentalCircuitAdaptiveApi::class)
@CircuitSerializable(AppScope::class)
public sealed interface EventScreen : PaneScreen {

    @Serializable
    public data class List(val initialKey: Int? = null) : EventScreen {
        override val paneStyle: PaneStyle = PaneStyle.List
    }

    @Serializable
    public data class Detail(val uuid: Uuid) : EventScreen {
        override val paneStyle: PaneStyle = PaneStyle.ListDetail
    }
}
