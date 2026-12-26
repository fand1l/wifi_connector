package app.wmap.ui

import androidx.compose.material3.Button
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.wmap.R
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
    when (state) {
        is ConnectState.Connecting -> Notice(
            title = when (state.step) {
                Step.LEAVING_CURRENT -> stringResource(R.string.connect_leaving)
                Step.CONNECTING -> stringResource(R.string.connect_connecting, name)
                Step.RESTARTING_WIFI -> stringResource(R.string.connect_restarting)
            },
            modifier = announced,
            leading = { LoadingIndicator() },
            actions = {
                TextButton(haptics.tap(onDismiss)) { Text(stringResource(R.string.connect_cancel)) }
            },
        )

        is ConnectState.Connected -> Notice(
            title = stringResource(R.string.connect_done, name),
            modifier = announced,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            leading = { NoticeIcon(R.drawable.ic_check) },
            actions = {
                TextButton(haptics.tap(onDismiss)) { Text(stringResource(R.string.connect_dismiss)) }
                if (onCheck != null) {
                    Button(haptics.tap(onCheck)) { Text(stringResource(R.string.connect_check)) }
                }
            },
        )

        is ConnectState.WrongPoint -> FailureNotice(
            title = stringResource(R.string.connect_wrong),
            text = stringResource(
                R.string.connect_wrong_text,
                name,
                state.actual?.let(nameOf) ?: stringResource(R.string.connect_wrong_unknown),
            ),
            onRetry, onDismiss, announced,
        )

        is ConnectState.TimedOut -> FailureNotice(
            title = stringResource(R.string.connect_timeout, name),
            text = stringResource(R.string.connect_timeout_text),
            onRetry, onDismiss, announced,
        )

        is ConnectState.Failed -> FailureNotice(
            title = stringResource(R.string.connect_failed),
            text = state.reason.label(),
            onRetry, onDismiss, announced,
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

@Composable
private fun FailureNotice(
    title: String,
    text: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier,
) {
    val haptics = rememberHaptics()
    Notice(
        title = title,
        text = text,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.errorContainer,
        leading = { NoticeIcon(R.drawable.ic_error) },
        actions = {
            TextButton(haptics.tap(onDismiss)) { Text(stringResource(R.string.connect_dismiss)) }
            Button(haptics.tap(onRetry)) { Text(stringResource(R.string.connect_retry)) }
        },
    )
}
