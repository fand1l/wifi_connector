package app.wmap.ui.check

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.wmap.R
import app.wmap.check.InternetResult
import app.wmap.check.NetworkProbe
import app.wmap.check.Speed
import app.wmap.ui.ConnectCard
import app.wmap.ui.Notice
import app.wmap.ui.OutcomeHaptics
import app.wmap.ui.kit.Action
import app.wmap.ui.kit.ButtonRole
import app.wmap.ui.kit.LocalDesignKit
import app.wmap.ui.kit.Tone
import app.wmap.ui.networks.NetworksActions
import app.wmap.ui.networks.NetworksUiState
import app.wmap.ui.networks.PointRow
import app.wmap.ui.networks.nameOf
import app.wmap.ui.rememberHaptics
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
    val kit = LocalDesignKit.current
    kit.Screen(
        title = stringResource(R.string.check_title),
        snackbar = snackbar,
        modifier = modifier,
        subtitle = null,
        onBack = haptics.tap(onBack),
        actions = emptyList(),
        bottomBar = if (state.canFinishCheck) ({ FinishBar(state, actions) }) else null,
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
                    icon = R.drawable.ic_wifi_off,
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
                    icon = R.drawable.ic_error,
                    tone = Tone.ERROR,
                    actions = listOf(
                        Action(
                            stringResource(R.string.connect_retry),
                            onClick = haptics.tap(actions::onRetry),
                        ),
                    ),
                )
            } else if (connect is ConnectState.WithTarget && connect !is ConnectState.Connected) {
                ConnectCard(connect, state::nameOf, actions::onRetry, actions::onDismissConnect)
            }

            if (onOpenStarlink != null) {
                kit.Button(
                    Action(
                        stringResource(R.string.check_open_starlink),
                        ButtonRole.SECONDARY,
                        onClick = haptics.tap(onOpenStarlink),
                    ),
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    R.drawable.ic_open_in_new,
                )
            }
            if (state.network != null) {
                InternetCard(check.internet, onCheckInternet)
                SpeedCard(check, onMeasureSpeed, onStopSpeed)
            }
        }
    }
}

/** Nothing to finish while the phone is on the user's own router and may roam freely. */
private val NetworksUiState.canFinishCheck: Boolean
    get() = isConnecting || pinned.isNotEmpty() ||
        working != null && list.current?.point?.bssid?.value != working.bssid

@Composable
private fun InternetCard(result: InternetResult?, onCheck: () -> Unit) = Notice(
    title = stringResource(R.string.check_internet),
    icon = when (result) {
        null -> null
        is InternetResult.Online -> R.drawable.ic_check
        else -> R.drawable.ic_error
    },
    text = when (result) {
        null -> stringResource(R.string.check_internet_running)
        is InternetResult.Online -> stringResource(R.string.check_internet_ok, result.latencyMs)
        InternetResult.Portal -> stringResource(R.string.check_internet_portal)
        InternetResult.Offline -> stringResource(R.string.check_internet_none)
    },
    tone = if (result == null || result is InternetResult.Online) Tone.NEUTRAL else Tone.ERROR,
    actions = listOf(
        Action(
            stringResource(R.string.check_again),
            ButtonRole.SECONDARY,
            isEnabled = result != null,
            onClick = rememberHaptics().tap(onCheck),
        ),
    ),
)

@Composable
private fun SpeedCard(check: CheckUiState, onStart: () -> Unit, onStop: () -> Unit) = Notice(
    title = stringResource(R.string.check_speed),
    icon = if (check.isMeasuringSpeed) null else R.drawable.ic_speed,
    text = when {
        check.speedFailed -> stringResource(R.string.check_speed_failed)
        check.speed == Speed() ->
            stringResource(R.string.check_speed_hint, NetworkProbe.MAX_TRAFFIC_MB)
        else -> null
    },
    tone = Tone.NEUTRAL,
    actions = listOf(
        Action(
            stringResource(
                if (check.isMeasuringSpeed) R.string.check_speed_stop else R.string.check_speed_start,
            ),
            ButtonRole.SECONDARY,
            onClick = rememberHaptics().tap(if (check.isMeasuringSpeed) onStop else onStart),
        ),
    ),
    content = {
        check.speed.downMbps?.let { SpeedValue(R.string.check_speed_down, it) }
        check.speed.upMbps?.let { SpeedValue(R.string.check_speed_up, it) }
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
    if (working == null) {
        Text(
            stringResource(R.string.check_no_working),
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
        )
    }
    LocalDesignKit.current.FloatingButton(
        Action(
            label = if (working != null) {
                stringResource(R.string.check_return, "«${working.name}»")
            } else {
                stringResource(R.string.check_finish)
            },
            isEnabled = state.canConnect && !state.isConnecting,
            onClick = rememberHaptics().mainTap(
                if (working != null) actions::onReturnToWorking else actions::onFinishCheck,
            ),
        ),
    )
}
