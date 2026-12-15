package dev.ashdavies.playground

import androidx.compose.foundation.background
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.slack.circuit.backstack.SaveableBackStack
import com.slack.circuit.backstack.rememberSaveableBackStack
import com.slack.circuit.foundation.CircuitCompositionLocals
import com.slack.circuit.foundation.NavDecoration
import com.slack.circuit.foundation.NavigableCircuitContent
import com.slack.circuit.foundation.rememberCircuitNavigator
import com.slack.circuit.overlay.ContentWithOverlays
import com.slack.circuitx.adaptive.ExperimentalCircuitAdaptiveApi
import com.slack.circuitx.adaptive.rememberPaneNavigation
import dev.ashdavies.content.PlatformContext
import dev.ashdavies.playground.material.dynamicColorScheme
import dev.ashdavies.playground.ui.scaffold.navigation.BottomBarScaffoldScreen

@Composable
internal fun ConferenceApp(
    graph: ConferenceGraph,
    decoration: (SaveableBackStack) -> NavDecoration = { graph.circuit.defaultNavDecoration },
    onClose: (() -> Unit)? = null,
) {
    MaterialExpressiveTheme(dynamicColorScheme()) {
        CircuitCompositionLocals(graph.circuit) {
            ContentWithOverlays {
                val backStack = rememberSaveableBackStack(BottomBarScaffoldScreen)

                @OptIn(ExperimentalCircuitAdaptiveApi::class)
                    val (navigator, decoration) = rememberPaneNavigation(
                    navigator = rememberCircuitNavigator(
                        backStack = backStack,
                        onRootPop = { if (onClose != null) onClose() },
                        enableBackHandler = false,
                    ),
                    delegate = decoration(backStack),
                )

                NavigableCircuitContent(
                    navigator = navigator,
                    backStack = backStack,
                    modifier = Modifier.background(MaterialTheme.colorScheme.surface),
                    decoration = decoration,
                )
            }
        }
    }
}

@Composable
internal fun <T : ConferenceGraph> rememberConferenceGraph(
    factory: ConferenceGraph.Factory<T>,
    context: PlatformContext,
): T = remember(context) { factory.create(context) }
