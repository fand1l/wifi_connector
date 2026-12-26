package app.wmap.ui.theme

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.wmap.R
import app.wmap.ui.kit.LocalDesignKit
import app.wmap.ui.rememberHaptics

@Composable
fun ThemeSheet(selected: AppTheme, onSelect: (AppTheme) -> Unit, onDismiss: () -> Unit) {
    LocalDesignKit.current.Sheet(
        title = stringResource(R.string.theme_title),
        onDismiss = rememberHaptics().tap(onDismiss),
    ) { ThemeOptions(selected, onSelect) }
}

@Composable
fun ThemeOptions(
    selected: AppTheme,
    onSelect: (AppTheme) -> Unit,
    isGlassAllowed: Boolean = rememberGlassAllowed(),
) {
    val haptics = rememberHaptics()
    val kit = LocalDesignKit.current
    Column {
        kit.Group(
            AppThemes.all.map { theme ->
                {
                    kit.OptionRow(
                        title = stringResource(theme.title),
                        text = stringResource(theme.description),
                        isSelected = theme == selected,
                        onSelect = {
                            haptics.select()
                            onSelect(theme)
                        },
                    )
                }
            },
        )
        if (selected == AppThemes.Glass && !isGlassAllowed) {
            Text(
                stringResource(R.string.theme_glass_off),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
