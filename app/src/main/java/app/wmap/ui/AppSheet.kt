package app.wmap.ui

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import app.wmap.ui.theme.LocalAppSurfaces

@Composable
fun AppSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val surfaces = LocalAppSurfaces.current
    ModalBottomSheet(
        onDismissRequest = rememberHaptics().tap(onDismiss),
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        containerColor = surfaces.dialogColor(),
        // Not derived from the container: a translucent colour matches no Material role.
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        surfaces.DialogWindow()
        content()
    }
}
