package dev.ashdavies.playground

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.ComposeViewport
import dev.ashdavies.content.PlatformContext
import dev.ashdavies.playground.material.padding
import dev.ashdavies.playground.material.spacing
import dev.zacsweers.metro.createGraphFactory

public fun main() {
    ComposeViewport {
        val graph = rememberConferenceGraph(createGraphFactory<WasmConferenceGraph.Factory>(), PlatformContext)

        LaunchedEffect(Unit) {
            graph.eventsSync()
        }

        ConferenceApp(
            graph = graph,
            onClose = { },
        )

        Box(
            modifier = Modifier
                .padding(MaterialTheme.spacing.medium)
                .fillMaxSize(),
            contentAlignment = Alignment.BottomEnd,
        ) {
            Text(
                text = BuildConfig.VERSION_NAME,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
