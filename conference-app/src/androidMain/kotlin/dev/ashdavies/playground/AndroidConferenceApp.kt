package dev.ashdavies.playground

import android.app.Activity
import androidx.compose.runtime.Composable
import dev.ashdavies.playground.circuit.ReportFullyDrawnDecoration
import dev.zacsweers.metro.createGraphFactory

@Composable
public fun ConferenceApp(activity: Activity) {
    val graph = rememberConferenceGraph(createGraphFactory<AndroidConferenceGraph.Factory>(), activity)

    ConferenceApp(
        graph = graph,
        decoration = {
            ReportFullyDrawnDecoration(
                decoration = graph.circuit.defaultNavDecoration,
                activity = activity,
            )
        },
        onClose = { },
    )
}
