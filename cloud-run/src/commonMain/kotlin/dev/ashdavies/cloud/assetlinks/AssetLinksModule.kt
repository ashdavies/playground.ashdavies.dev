package dev.ashdavies.cloud.assetlinks

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get

@ContributesTo(AppScope::class)
internal interface AssetLinksModule {

    @Provides
    suspend fun digitalAssetLinks(httpClient: HttpClient): List<DigitalAssetLink> {
        val assetLinks = httpClient
            .get("https://playground.ashdavies.dev/.well-known/assetlinks.json")
            .body<List<DigitalAssetLink>>()

        return assetLinks.map {
            it.copy(relation = it.relation + DigitalAssetLink.GET_LOGIN_CREDS)
        }
    }
}
