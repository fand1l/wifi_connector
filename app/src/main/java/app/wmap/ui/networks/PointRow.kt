package app.wmap.ui.networks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import app.wmap.R
import app.wmap.ui.SignalBars
import app.wmap.ui.ageLabel
import app.wmap.ui.channelLabel
import app.wmap.ui.label
import app.wmap.ui.rememberHaptics
import app.wmap.wifi.Security

private const val STALE_AFTER_MS = 30_000L

/** @param onClick null for a row that only shows a point and does not react to touches. */
@Composable
fun PointRow(
    item: PointUi,
    index: Int,
    count: Int,
    nowElapsedMs: Long,
    onClick: (() -> Unit)?,
    onDetails: (() -> Unit)?,
    modifier: Modifier = Modifier,
    isCurrent: Boolean = false,
) {
    val haptics = rememberHaptics()
    val scheme = MaterialTheme.colorScheme
    val shapes = ListItemDefaults.segmentedShapes(index, count)
    val colors = ListItemDefaults.segmentedColors(
        containerColor = if (isCurrent) scheme.primaryContainer else scheme.surfaceContainer,
    )
    val leading = @Composable { Signal(item.point.rssiDbm) }
    val supporting = @Composable { PointFacts(item, nowElapsedMs) }
    val content = @Composable { PointTitle(item, isCurrent) }
    if (onClick == null) {
        SegmentedListItem(
            shapes = shapes,
            modifier = modifier,
            colors = colors,
            leadingContent = leading,
            supportingContent = supporting,
            content = content,
        )
    } else {
        SegmentedListItem(
            onClick = haptics.tap(onClick),
            shapes = shapes,
            modifier = modifier,
            colors = colors,
            onLongClick = onDetails,
            leadingContent = leading,
            trailingContent = onDetails?.let { { DetailsButton(item, haptics.tap(it)) } },
            supportingContent = supporting,
            content = content,
        )
    }
}

@Composable
private fun Signal(rssiDbm: Int) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        SignalBars(rssiDbm)
        Text(
            stringResource(R.string.point_signal, rssiDbm),
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

@Composable
private fun DetailsButton(item: PointUi, onClick: () -> Unit) {
    IconButton(onClick) {
        Icon(
            painterResource(R.drawable.ic_more_vert),
            stringResource(R.string.point_details, item.name ?: item.point.bssid.value),
        )
    }
}

@Composable
private fun PointFacts(item: PointUi, nowElapsedMs: Long) {
    val point = item.point
    Column {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(point.channelLabel())
            Text("·")
            Text(point.security.label())
            if (point.security != Security.OPEN) {
                Icon(painterResource(R.drawable.ic_lock), null, Modifier.size(14.dp))
            }
        }
        item.sameRouterAs?.let {
            Text(
                stringResource(R.string.point_same_router, it),
                color = MaterialTheme.colorScheme.tertiary,
            )
        }
        val age = nowElapsedMs - point.seenAtElapsedMs
        if (age > STALE_AFTER_MS) Text(stringResource(R.string.point_seen, ageLabel(age)))
    }
}

@Composable
private fun PointTitle(item: PointUi, isCurrent: Boolean) {
    val point = item.point
    Column {
        if (item.name != null) {
            Text(item.name, style = MaterialTheme.typography.titleMedium)
        } else if (isCurrent) {
            Text(point.ssid.label(), style = MaterialTheme.typography.titleMedium)
        }
        Text(
            point.bssid.value,
            fontFamily = FontFamily.Monospace,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}
