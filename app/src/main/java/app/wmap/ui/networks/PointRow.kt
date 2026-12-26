package app.wmap.ui.networks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.wmap.R
import app.wmap.ui.ageLabel
import app.wmap.ui.channelLabel
import app.wmap.ui.kit.IconAction
import app.wmap.ui.kit.LocalDesignKit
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
    val kit = LocalDesignKit.current
    val name = item.name ?: item.point.bssid.value
    kit.ListRow(
        index = index,
        count = count,
        modifier = modifier,
        isCurrent = isCurrent,
        onClick = onClick?.let(haptics::tap),
        onLongClick = onDetails,
        details = onDetails?.let {
            IconAction(
                R.drawable.ic_info,
                stringResource(R.string.point_details, name),
                onClick = haptics.tap(it),
            )
        },
        leading = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                kit.Signal(item.point.rssiDbm)
                Text(
                    stringResource(R.string.point_signal, item.point.rssiDbm),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        },
        supporting = { PointFacts(item, nowElapsedMs) },
        title = { PointTitle(item, isCurrent) },
    )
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
            fontFamily = LocalDesignKit.current.bssidFont,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}
