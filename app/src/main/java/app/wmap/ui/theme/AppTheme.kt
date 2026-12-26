package app.wmap.ui.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.platform.LocalContext

/** Everything that makes one theme different from another. Screens read only `MaterialTheme`. */
@Immutable
class AppTheme(
    val id: String,
    val colors: (context: Context, dark: Boolean) -> ColorScheme,
    val typography: Typography = Typography(),
    val shapes: Shapes = Shapes(),
    val motion: MotionScheme = MotionScheme.expressive(),
)

object AppThemes {
    val Dynamic = AppTheme(
        id = "dynamic",
        colors = { context, dark ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        },
    )
}

@Composable
fun WMapTheme(
    theme: AppTheme = AppThemes.Dynamic,
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialExpressiveTheme(
        colorScheme = theme.colors(LocalContext.current, dark),
        motionScheme = theme.motion,
        shapes = theme.shapes,
        typography = theme.typography,
        content = content,
    )
}
