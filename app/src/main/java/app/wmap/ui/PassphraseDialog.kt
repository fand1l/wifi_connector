package app.wmap.ui

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import app.wmap.R
import app.wmap.ui.kit.Action
import app.wmap.ui.kit.ButtonRole
import app.wmap.ui.kit.LocalDesignKit

private const val MIN_LENGTH = 8

@Composable
fun PassphraseDialog(networkName: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    // Deliberately not saveable: the passphrase must not end up in the saved instance state.
    val passphrase = remember { TextFieldState() }
    val haptics = rememberHaptics()
    val kit = LocalDesignKit.current
    kit.Dialog(
        title = stringResource(R.string.passphrase_title, networkName),
        text = stringResource(R.string.passphrase_text),
        confirm = Action(
            label = stringResource(R.string.passphrase_confirm),
            isEnabled = passphrase.text.length >= MIN_LENGTH,
            onClick = haptics.mainTap { onConfirm(passphrase.text.toString()) },
        ),
        dismiss = Action(
            stringResource(R.string.connect_cancel),
            ButtonRole.PLAIN,
            onClick = haptics.tap(onDismiss),
        ),
    ) {
        kit.PasswordField(passphrase, stringResource(R.string.passphrase_label))
    }
}
