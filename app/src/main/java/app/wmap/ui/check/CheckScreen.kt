package app.wmap.ui.check

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.wmap.R
import app.wmap.check.InternetResult
import app.wmap.check.NetworkProbe
import app.wmap.check.Speed
import app.wmap.ui.AppScreen
import app.wmap.ui.ConnectCard
import app.wmap.ui.Notice
import app.wmap.ui.NoticeIcon
import app.wmap.ui.OutcomeHaptics
import app.wmap.ui.networks.NetworksActions
import app.wmap.ui.networks.NetworksUiState
import app.wmap.ui.networks.PointRow
import app.wmap.ui.networks.nameOf
import app.wmap.ui.rememberHaptics
import app.wmap.ui.theme.BarEdge
import app.wmap.ui.theme.LocalAppSurfaces
import app.wmap.wifi.connect.ConnectState
import kotlinx.coroutines.delay

private const val MOVED_AWAY_GRACE_MS = 3_000L

@Composable
fun CheckScreen(
    state: NetworksUiState,
    check: CheckUiState,
    nowElapsedMs: Long,
    actions: NetworksActions,
    onCheckInternet: () -> Unit,
    onMeasureSpeed: () -> Unit,
    onStopSpeed: () -> Unit,
    /** Null when the Starlink app is not installed. */
    onOpenStarlink: (() -> Unit)?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    snackbar: SnackbarHostState = SnackbarHostState(),
) {
    val haptics = rememberHaptics()
    OutcomeHaptics(check.speedOutcome)
    // Only a failure: success right after connecting would repeat the vibration of the connection.
    OutcomeHaptics(false.takeIf { check.internet is InternetResult.Offline || check.internet is InternetResult.Portal })
    AppScreen(
        title = stringResource(R.string.check_title),
        snackbar = snackbar,
        modifier = modifier,
        navigationIcon = {
            IconButton(haptics.tap(onBack)) {
                Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.back))
            }
        },
        bottomBar = { FinishBar(state, actions) },
    ) { insets ->
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(insets)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val current = state.list.current
            if (current != null) {
                PointRow(
                    item = current,
                    index = 0,
                    count = 1,
                    nowElapsedMs = nowElapsedMs,
                    onClick = null,
                    onDetails = null,
                    isCurrent = true,
                )
            } else if (!state.isConnecting) {
                Notice(
                    title = stringResource(R.string.check_disconnected),
                    leading = { NoticeIcon(R.drawable.ic_wifi_off) },
                )
            }

            val connect = state.connect
            // The connector sees the new point a moment before Android tells ordinary apps.
            val movedAway by produceState(false, state.hasMovedAway) {
                if (state.hasMovedAway) delay(MOVED_AWAY_GRACE_MS)
                value = state.hasMovedAway
            }
            if (movedAway && connect is ConnectState.Connected && current != null) {
                Notice(
                    title = stringResource(R.string.connect_wrong),
                    text = stringResource(
                        R.string.connect_wrong_text,
                        state.nameOf(connect.target.bssid),
                        state.nameOf(current.point.bssid),
                    ),
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    leading = { NoticeIcon(R.drawable.ic_error) },
                    actions = {
                        Button(haptics.tap(actions::onRetry)) { Text(stringResource(R.string.connect_retry)) }
                    },
                )
            } else if (connect is ConnectState.WithTarget && connect !is ConnectState.Connected) {
                ConnectCard(connect, state::nameOf, actions::onRetry, actions::onDismissConnect)
            }

            if (onOpenStarlink != null) {
                FilledTonalButton(
                    onClick = haptics.tap(onOpenStarlink),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                ) {
                    Icon(painterResource(R.drawable.ic_open_in_new), null)
                    Text(stringResource(R.string.check_open_starlink), Modifier.padding(start = 8.dp))
                }
            }
            if (state.network != null) {
                InternetCard(check.internet, onCheckInternet)
                SpeedCard(check, onMeasureSpeed, onStopSpeed)
            }
        }
    }
}

@Composable
private fun InternetCard(result: InternetResult?, onCheck: () -> Unit) = Notice(
    title = stringResource(R.string.check_internet),
    text = when (result) {
        null -> stringResource(R.string.check_internet_running)
        is InternetResult.Online -> stringResource(R.string.check_internet_ok, result.latencyMs)
        InternetResult.Portal -> stringResource(R.string.check_internet_portal)
        InternetResult.Offline -> stringResource(R.string.check_internet_none)
    },
    containerColor = when (result) {
        null, is InternetResult.Online -> MaterialTheme.colorScheme.surfaceContainer
        else -> MaterialTheme.colorScheme.errorContainer
    },
    leading = {
        when (result) {
            null -> LoadingIndicator()
            is InternetResult.Online -> NoticeIcon(R.drawable.ic_check)
            else -> NoticeIcon(R.drawable.ic_error)
        }
    },
    actions = {
        FilledTonalButton(rememberHaptics().tap(onCheck), enabled = result != null) {
            Text(stringResource(R.string.check_again))
        }
    },
)

@Composable
private fun SpeedCard(check: CheckUiState, onStart: () -> Unit, onStop: () -> Unit) = Notice(
    title = stringResource(R.string.check_speed),
    text = when {
        check.speedFailed -> stringResource(R.string.check_speed_failed)
        check.speed == Speed() ->
            stringResource(R.string.check_speed_hint, NetworkProbe.MAX_TRAFFIC_MB)
        else -> null
    },
    containerColor = MaterialTheme.colorScheme.surfaceContainer,
    leading = {
        if (check.isMeasuringSpeed) LoadingIndicator() else NoticeIcon(R.drawable.ic_speed)
    },
    actions = {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            check.speed.downMbps?.let { SpeedValue(R.string.check_speed_down, it) }
            check.speed.upMbps?.let { SpeedValue(R.string.check_speed_up, it) }
        }
        FilledTonalButton(
            onClick = rememberHaptics().tap(if (check.isMeasuringSpeed) onStop else onStart),
            modifier = Modifier.align(Alignment.Bottom),
        ) {
            Text(
                stringResource(
                    if (check.isMeasuringSpeed) R.string.check_speed_stop else R.string.check_speed_start,
                ),
            )
        }
    },
)

@Composable
private fun SpeedValue(label: Int, mbps: Double) {
    val value = if (mbps < 10) "%.1f".format(mbps) else "%.0f".format(mbps)
    Text(stringResource(label, value), style = MaterialTheme.typography.headlineSmall)
}

@Composable
private fun FinishBar(state: NetworksUiState, actions: NetworksActions) {
    val working = state.working
    val surfaces = LocalAppSurfaces.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(surfaces.bar(BarEdge.BOTTOM) { 1f })
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (working == null) {
            Text(
                stringResource(R.string.check_no_working),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
            )
        }
        surfaces.MainButton(
            onClick = rememberHaptics().mainTap(
                if (working != null) actions::onReturnToWorking else actions::onFinishCheck,
            ),
            enabled = state.canConnect && !state.isConnecting,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp),
        ) {
            Text(
                if (working != null) {
                    stringResource(R.string.check_return, "«${working.name}»")
                } else {
                    stringResource(R.string.check_finish)
                },
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
        }
    }
}
