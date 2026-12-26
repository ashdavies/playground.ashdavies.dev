package dev.ashdavies.playground

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import dev.ashdavies.content.PlatformContext
import dev.zacsweers.metro.createGraphFactory

public fun main() {
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Conference App",
        ) {
            val graph = rememberConferenceGraph(createGraphFactory<JvmConferenceGraph.Factory>(), PlatformContext)

            LaunchedEffect(Unit) {
                graph.eventsSync()
            }

            ConferenceApp(
                graph = graph,
                decoration = { backStack ->
                    KeyNavigationDecoration(
                        decoration = graph.circuit.defaultNavDecoration,
                        onBackInvoked = backStack::pop,
                    )
                },
                onClose = ::exitApplication,
            )
        }
    }
}
