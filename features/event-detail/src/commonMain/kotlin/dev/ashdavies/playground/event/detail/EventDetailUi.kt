package dev.ashdavies.playground.event.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.slack.circuit.codegen.annotations.CircuitInject
import com.valentinilk.shimmer.shimmer
import dev.ashdavies.playground.event.EventScreen
import dev.ashdavies.playground.event.daysUntilCfpEnd
import dev.ashdavies.playground.event.formatDateRange
import dev.ashdavies.playground.material.padding
import dev.ashdavies.playground.material.sizing
import dev.ashdavies.playground.material.spacing
import dev.ashdavies.playground.material.uniform
import dev.ashdavies.playground.material.values
import dev.ashdavies.playground.ui.BackButton
import dev.ashdavies.playground.ui.CenterAlignedTopAppBar
import dev.ashdavies.playground.ui.emptyString
import dev.ashdavies.playground.ui.gradientBrush
import dev.ashdavies.playground.ui.resources.Res
import dev.ashdavies.playground.ui.resources.cfp_closed
import dev.ashdavies.playground.ui.resources.cfp_open
import dev.ashdavies.playground.ui.resources.event_date
import dev.ashdavies.playground.ui.resources.event_location
import dev.zacsweers.metro.AppScope
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toPersistentList
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

@Composable
@OptIn(ExperimentalMaterial3Api::class)
@CircuitInject(EventScreen.Detail::class, AppScope::class)
public fun EventDetailUi(state: EventDetailState, modifier: Modifier = Modifier) {
    val historyOrNull = (state.itemState as? EventDetailState.ItemState.Done)?.history
    val itemStateOrNull = (state.itemState as? EventDetailState.ItemState.Done)?.item
    val isLoading = state.itemState is EventDetailState.ItemState.Loading

    Scaffold(
        modifier = modifier,
        topBar = {
            CenterAlignedTopAppBar(
                title = itemStateOrNull?.name ?: emptyString(),
                navigationIcon = {
                    BackButton({ state.eventSink(EventDetailState.Event.BackPressed) })
                },
            )
        },
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .then(if (isLoading) Modifier.shimmer() else Modifier)
                .padding(horizontal = MaterialTheme.spacing.large.horizontal)
                .padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.medium.vertical),
        ) {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            ) {
                EventsDetailImage(
                    imageUrl = itemStateOrNull?.imageUrl,
                    seed = itemStateOrNull?.thumbnailImageSeed ?: 0L,
                )
            }

            if (itemStateOrNull != null) {
                EventsDetailRow(
                    leadingIcon = Icons.Outlined.Event,
                    title = itemStateOrNull.date,
                    subtitle = stringResource(Res.string.event_date),
                )
            }

            itemStateOrNull?.location?.let { location ->
                EventsDetailRow(
                    leadingIcon = Icons.Outlined.MyLocation,
                    title = location,
                    subtitle = stringResource(Res.string.event_location),
                )
            }

            itemStateOrNull?.cfp?.let { cfp ->
                EventsDetailCfp(
                    cfpSite = cfp.site,
                    cfpStart = cfp.start,
                    cfpEnd = cfp.end,
                )
            }

            historyOrNull?.let { history ->
                EventDetailHistoryRow(
                    itemList = history.toPersistentList(),
                    onItemClick = { state.eventSink(EventDetailState.Event.HistoryItemClick(it)) },
                )
            }
        }
    }
}

@Composable
private fun EventsDetailImage(
    imageUrl: String?,
    seed: Long,
    modifier: Modifier = Modifier,
) {
    AsyncImage(
        model = imageUrl,
        contentDescription = null,
        modifier = modifier
            .background(gradientBrush(seed))
            .fillMaxWidth()
            .height(200.dp),
        placeholder = null,
    )
}

@Composable
private fun EventsDetailRow(
    leadingIcon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    trailingIcon: ImageVector? = null,
) {
    val colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    val content: @Composable ColumnScope.() -> Unit = {
        Row(
            modifier = Modifier.padding(MaterialTheme.spacing.medium.uniform),
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.medium.horizontal),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
            )

            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (trailingIcon != null) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                )
            }
        }
    }

    when (onClick) {
        null -> Card(
            modifier = modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = colors,
            content = content,
        )

        else -> Card(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = colors,
            content = content,
        )
    }
}

@Composable
private fun EventsDetailCfp(
    cfpSite: String?,
    cfpStart: LocalDate?,
    cfpEnd: LocalDate,
    modifier: Modifier = Modifier,
) {
    val isOpen = LocalInspectionMode.current || daysUntilCfpEnd(cfpEnd) > 0
    val uriHandler = LocalUriHandler.current

    EventsDetailRow(
        leadingIcon = Icons.Outlined.Campaign,
        subtitle = stringResource(if (isOpen) Res.string.cfp_open else Res.string.cfp_closed),
        title = formatDateRange(cfpStart ?: cfpEnd, cfpEnd),
        modifier = modifier,
        onClick = if (isOpen && cfpSite != null) {
            { uriHandler.openUri(cfpSite) }
        } else {
            null
        },
        trailingIcon = if (isOpen && cfpSite != null) Icons.Outlined.Link else null,
    )
}

@Composable
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun EventDetailHistoryRow(
    itemList: ImmutableList<EventDetailState.ItemState.Done.Item.History>,
    onItemClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier,
        contentPadding = MaterialTheme.spacing.large.values,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small.horizontal),
    ) {
        itemsIndexed(itemList) { index, item ->
            MaterialTheme(darkColorScheme()) {
                Box(
                    modifier = Modifier
                        .width(MaterialTheme.sizing.icon.xLarge)
                        .padding(MaterialTheme.spacing.medium)
                        .clip(MaterialShapes.Cookie7Sided.toShape())
                        .background(gradientBrush(item.thumbnailImageSeed))
                        .clickable { onItemClick(index) }
                        .aspectRatio(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "'${item.year.substring(2)}",
                        modifier = Modifier.padding(MaterialTheme.spacing.medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.headlineSmall,
                    )
                }
            }
        }
    }
}
