package app.wmap.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.wmap.R
import app.wmap.ui.theme.LocalAppSurfaces

private const val MIN_LENGTH = 8

@Composable
fun PassphraseDialog(networkName: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    // Deliberately not saveable: the passphrase must not end up in the saved instance state.
    val passphrase = remember { TextFieldState() }
    val haptics = rememberHaptics()
    val surfaces = LocalAppSurfaces.current
    AlertDialog(
        onDismissRequest = haptics.tap(onDismiss),
        containerColor = surfaces.dialogColor(),
        title = { Text(stringResource(R.string.passphrase_title, networkName)) },
        text = {
            surfaces.DialogWindow()
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(stringResource(R.string.passphrase_text))
                OutlinedSecureTextField(
                    state = passphrase,
                    label = { Text(stringResource(R.string.passphrase_label)) },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = haptics.mainTap { onConfirm(passphrase.text.toString()) },
                enabled = passphrase.text.length >= MIN_LENGTH,
            ) { Text(stringResource(R.string.passphrase_confirm)) }
        },
        dismissButton = {
            TextButton(haptics.tap(onDismiss)) { Text(stringResource(R.string.connect_cancel)) }
        },
    )
}
