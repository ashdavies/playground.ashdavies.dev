package dev.ashdavies.cloud.assetlinks

import dev.ashdavies.cloud.CloudRunRoute
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import io.ktor.server.response.respond
import io.ktor.server.routing.Routing
import io.ktor.server.routing.get

@Inject
@ContributesIntoSet(AppScope::class)
internal class AssetLinksRoute(private val assetLinks: suspend () -> List<DigitalAssetLink>) : CloudRunRoute {
    override fun Routing.invoke() = get(".well-known/assetlinks.json") { call.respond(assetLinks()) }
}
