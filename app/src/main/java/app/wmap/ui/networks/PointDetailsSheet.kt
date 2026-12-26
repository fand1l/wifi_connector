package app.wmap.ui.networks

import android.content.ClipData
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.toClipEntry
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.wmap.R
import app.wmap.ui.channelLabel
import app.wmap.ui.kit.Action
import app.wmap.ui.kit.ButtonRole
import app.wmap.ui.kit.IconAction
import app.wmap.ui.kit.LocalDesignKit
import app.wmap.ui.label
import app.wmap.ui.rememberHaptics
import kotlinx.coroutines.launch

@Composable
fun PointDetailsSheet(
    item: PointUi,
    canConnect: Boolean,
    onConnect: () -> Unit,
    onSave: (name: String, isWorking: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    LocalDesignKit.current.Sheet(item.point.ssid.label(), rememberHaptics().tap(onDismiss)) {
        PointDetails(item, canConnect, onConnect, onSave)
    }
}

@Composable
fun PointDetails(
    item: PointUi,
    canConnect: Boolean,
    onConnect: () -> Unit,
    onSave: (name: String, isWorking: Boolean) -> Unit,
) {
    val haptics = rememberHaptics()
    val point = item.point
    val name = key(point.bssid.value) { rememberTextFieldState(item.name.orEmpty()) }
    var isWorking by rememberSaveable(point.bssid.value) { mutableStateOf(item.isWorking) }
    val defaultName = stringResource(R.string.details_working_default_name)

    val obstacle = when {
        point.ssid.isHidden -> R.string.details_hidden_hint
        !point.security.isSupported -> R.string.details_unsupported_hint
        !canConnect -> R.string.details_shizuku_hint
        else -> null
    }
    val kit = LocalDesignKit.current
    val copy = rememberCopy(stringResource(R.string.details_bssid), point.bssid.value)

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        kit.Group(
            listOf(
                {
                    kit.BssidRow(
                        point.bssid.value,
                        IconAction(
                            R.drawable.ic_content_copy,
                            stringResource(R.string.details_copy),
                            onClick = haptics.tap(copy),
                        ),
                    )
                },
                {
                    val frequency = stringResource(R.string.point_frequency, point.frequencyMhz)
                    kit.PropertyRow(
                        stringResource(R.string.details_channel),
                        "${point.channelLabel()} · $frequency",
                    )
                },
                {
                    kit.PropertyRow(
                        stringResource(R.string.details_signal),
                        stringResource(R.string.point_signal, point.rssiDbm),
                    )
                },
                {
                    kit.PropertyRow(
                        stringResource(R.string.details_security),
                        point.security.label(),
                    )
                },
            ),
        )
        kit.Group(
            listOf(
                { kit.FieldRow(stringResource(R.string.details_name), name) },
                {
                    kit.SwitchRow(
                        title = stringResource(R.string.details_working),
                        text = stringResource(R.string.details_working_hint),
                        isOn = isWorking,
                        onChange = {
                            haptics.toggle(it)
                            isWorking = it
                            if (it && name.text.isBlank()) name.setTextAndPlaceCursorAtEnd(defaultName)
                        },
                    )
                },
            ),
        )
        if (obstacle != null) {
            Text(
                stringResource(obstacle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            kit.Button(
                Action(
                    stringResource(R.string.details_save),
                    ButtonRole.SECONDARY,
                    isEnabled = name.text.toString() != item.name.orEmpty() || isWorking != item.isWorking,
                    onClick = haptics.tap { onSave(name.text.toString(), isWorking) },
                ),
                Modifier.weight(1f),
                icon = null,
            )
            kit.Button(
                Action(
                    stringResource(R.string.point_connect),
                    isEnabled = obstacle == null,
                    onClick = haptics.mainTap(onConnect),
                ),
                Modifier.weight(1f),
                icon = null,
            )
        }
    }
}

@Composable
private fun rememberCopy(label: String, text: String): () -> Unit {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    return {
        scope.launch { clipboard.setClipEntry(ClipData.newPlainText(label, text).toClipEntry()) }
    }
}
