package app.wmap.ui.networks

import android.content.ClipData
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.toClipEntry
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import app.wmap.R
import app.wmap.ui.channelLabel
import app.wmap.ui.label
import kotlinx.coroutines.launch

@Composable
fun PointDetailsSheet(
    item: PointUi,
    canConnect: Boolean,
    onConnect: () -> Unit,
    onSave: (name: String, isWorking: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    ) {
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
    val point = item.point
    var name by rememberSaveable(point.bssid.value) { mutableStateOf(item.name.orEmpty()) }
    var isWorking by rememberSaveable(point.bssid.value) { mutableStateOf(item.isWorking) }
    val defaultName = stringResource(R.string.details_working_default_name)

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(point.ssid.label(), style = MaterialTheme.typography.headlineMedium)
        BssidRow(point.bssid.value)
        Property(
            stringResource(R.string.details_channel),
            "${point.channelLabel()} · ${stringResource(R.string.point_frequency, point.frequencyMhz)}",
        )
        Property(
            stringResource(R.string.details_signal),
            stringResource(R.string.point_signal, point.rssiDbm),
        )
        Property(stringResource(R.string.details_security), point.security.label())

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.details_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .toggleable(isWorking, role = Role.Switch) {
                    isWorking = it
                    if (it && name.isBlank()) name = defaultName
                },
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.details_working))
                Text(
                    stringResource(R.string.details_working_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(isWorking, onCheckedChange = null)
        }

        val obstacle = when {
            point.ssid.isHidden -> R.string.details_hidden_hint
            !point.security.isSupported -> R.string.details_unsupported_hint
            !canConnect -> R.string.details_shizuku_hint
            else -> null
        }
        if (obstacle != null) {
            Text(stringResource(obstacle), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(
                onClick = { onSave(name, isWorking) },
                enabled = name != item.name.orEmpty() || isWorking != item.isWorking,
                modifier = Modifier.weight(1f),
            ) { Text(stringResource(R.string.details_save)) }
            Button(
                onClick = onConnect,
                enabled = obstacle == null,
                modifier = Modifier.weight(1f),
            ) { Text(stringResource(R.string.point_connect)) }
        }
    }
}

@Composable
private fun BssidRow(bssid: String) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val label = stringResource(R.string.details_bssid)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            bssid,
            modifier = Modifier.weight(1f),
            fontFamily = FontFamily.Monospace,
            style = MaterialTheme.typography.titleLarge,
        )
        IconButton(
            onClick = {
                scope.launch {
                    clipboard.setClipEntry(ClipData.newPlainText(label, bssid).toClipEntry())
                }
            },
        ) {
            Icon(
                painterResource(R.drawable.ic_content_copy),
                stringResource(R.string.details_copy),
            )
        }
    }
}

@Composable
private fun Property(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            label,
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(value)
    }
}
