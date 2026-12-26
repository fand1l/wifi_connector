package app.wmap.ui.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.wmap.R
import app.wmap.ui.AppSheet
import app.wmap.ui.rememberHaptics

@Composable
fun ThemeSheet(selected: AppTheme, onSelect: (AppTheme) -> Unit, onDismiss: () -> Unit) {
    AppSheet(onDismiss) { ThemeOptions(selected, onSelect) }
}

@Composable
fun ThemeOptions(
    selected: AppTheme,
    onSelect: (AppTheme) -> Unit,
    isGlassAllowed: Boolean = rememberGlassAllowed(),
) {
    val haptics = rememberHaptics()
    Column(
        Modifier
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
    ) {
        Text(
            stringResource(R.string.theme_title),
            modifier = Modifier
                .padding(start = 8.dp, bottom = 8.dp)
                .semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        Column(Modifier.selectableGroup()) {
            AppThemes.all.forEach { theme ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .selectable(theme == selected, role = Role.RadioButton) {
                            haptics.select()
                            onSelect(theme)
                        }
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(theme == selected, onClick = null)
                    Column {
                        Text(
                            stringResource(theme.title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            stringResource(theme.description),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        if (selected == AppThemes.Glass && !isGlassAllowed) {
            Text(
                stringResource(R.string.theme_glass_off),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
