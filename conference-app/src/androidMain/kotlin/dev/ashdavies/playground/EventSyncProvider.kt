package dev.ashdavies.playground

import android.content.Context
import dev.zacsweers.metro.createGraphFactory

public interface EventSyncProvider {
    public val eventsSync: EventsSync
}

// TODO Find a better way of sharing this to android module
public fun createEventsSync(context: Context): EventsSync {
    return createGraphFactory<AndroidConferenceGraph.Factory>()
        .create(context)
        .eventsSync
}
