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
import app.wmap.ui.theme.LocalAppSurfaces
import app.wmap.wifi.Security

private const val STALE_AFTER_MS = 30_000L

@Composable
fun PointRow(
    item: PointUi,
    index: Int,
    count: Int,
    nowElapsedMs: Long,
    onClick: () -> Unit,
    onDetails: (() -> Unit)?,
    modifier: Modifier = Modifier,
    isCurrent: Boolean = false,
) {
    val point = item.point
    val scheme = MaterialTheme.colorScheme
    val surfaces = LocalAppSurfaces.current
    val shapes = surfaces.rowShapes(index, count)
    val color = if (isCurrent) scheme.primaryContainer else scheme.surfaceContainer
    SegmentedListItem(
        onClick = onClick,
        shapes = shapes,
        modifier = modifier.then(surfaces.panel(shapes.shape, color)),
        colors = ListItemDefaults.segmentedColors(containerColor = surfaces.containerColor(color)),
        onLongClick = onDetails,
        leadingContent = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                SignalBars(point.rssiDbm)
                Text(
                    stringResource(R.string.point_signal, point.rssiDbm),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        },
        trailingContent = onDetails?.let {
            {
                IconButton(it) {
                    Icon(
                        painterResource(R.drawable.ic_more_vert),
                        stringResource(R.string.point_details, item.name ?: point.bssid.value),
                    )
                }
            }
        },
        supportingContent = {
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
                    Text(stringResource(R.string.point_same_router, it), color = scheme.tertiary)
                }
                val age = nowElapsedMs - point.seenAtElapsedMs
                if (age > STALE_AFTER_MS) Text(stringResource(R.string.point_seen, ageLabel(age)))
            }
        },
    ) {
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
}
