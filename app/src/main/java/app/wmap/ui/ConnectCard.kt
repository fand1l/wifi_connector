package app.wmap.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.wmap.R
import app.wmap.ui.kit.Action
import app.wmap.ui.kit.ButtonRole
import app.wmap.ui.kit.Tone
import app.wmap.wifi.Bssid
import app.wmap.wifi.connect.ConnectState
import app.wmap.wifi.connect.ConnectState.Reason
import app.wmap.wifi.connect.ConnectState.Step

/** @param nameOf how to call a point: the user's name for it, or its BSSID. */
@Composable
fun ConnectCard(
    state: ConnectState.WithTarget,
    nameOf: (Bssid) -> String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onCheck: (() -> Unit)? = null,
) {
    val haptics = rememberHaptics()
    val name = nameOf(state.target.bssid)
    val announced = modifier.semantics { liveRegion = LiveRegionMode.Polite }
    val dismiss = Action(
        stringResource(R.string.connect_dismiss),
        ButtonRole.PLAIN,
        onClick = haptics.tap(onDismiss),
    )
    val retry = Action(stringResource(R.string.connect_retry), onClick = haptics.tap(onRetry))
    when (state) {
        is ConnectState.Connecting -> Notice(
            title = when (state.step) {
                Step.LEAVING_CURRENT -> stringResource(R.string.connect_leaving)
                Step.CONNECTING -> stringResource(R.string.connect_connecting, name)
                Step.RESTARTING_WIFI -> stringResource(R.string.connect_restarting)
            },
            icon = null,
            modifier = announced,
            actions = listOf(
                Action(
                    stringResource(R.string.connect_cancel),
                    ButtonRole.PLAIN,
                    onClick = haptics.tap(onDismiss),
                ),
            ),
        )

        is ConnectState.Connected -> Notice(
            title = stringResource(R.string.connect_done, name),
            icon = R.drawable.ic_check,
            modifier = announced,
            tone = Tone.SUCCESS,
            actions = listOfNotNull(
                dismiss,
                onCheck?.let {
                    Action(stringResource(R.string.connect_check), onClick = haptics.tap(it))
                },
            ),
        )

        is ConnectState.WrongPoint -> Notice(
            title = stringResource(R.string.connect_wrong),
            icon = R.drawable.ic_error,
            modifier = announced,
            text = stringResource(
                R.string.connect_wrong_text,
                name,
                state.actual?.let(nameOf) ?: stringResource(R.string.connect_wrong_unknown),
            ),
            tone = Tone.ERROR,
            actions = listOf(dismiss, retry),
        )

        is ConnectState.TimedOut -> Notice(
            title = stringResource(R.string.connect_timeout, name),
            icon = R.drawable.ic_error,
            modifier = announced,
            text = stringResource(R.string.connect_timeout_text),
            tone = Tone.ERROR,
            actions = listOf(dismiss, retry),
        )

        is ConnectState.Failed -> Notice(
            title = stringResource(R.string.connect_failed),
            icon = R.drawable.ic_error,
            modifier = announced,
            text = state.reason.label(),
            tone = Tone.ERROR,
            actions = listOf(dismiss, retry),
        )
    }
}

@Composable
fun Reason.label(): String = when (this) {
    Reason.ShellUnavailable -> stringResource(R.string.connect_shell_lost)
    Reason.NotSupportedByPhone -> stringResource(R.string.connect_not_supported)
    is Reason.Rejected -> stringResource(R.string.connect_rejected, firstLine)
}

private val Reason.Rejected.firstLine: String
    get() = message.lineSequence().firstOrNull { it.isNotBlank() }?.trim()?.take(200).orEmpty()
