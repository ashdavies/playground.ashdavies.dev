package dev.ashdavies.cloud.events

import dev.ashdavies.cloud.CloudRunGraph
import dev.zacsweers.metro.createGraph

public suspend fun main() {
    createGraph<CloudRunGraph>()
        .aggregateEventsJob()
}
