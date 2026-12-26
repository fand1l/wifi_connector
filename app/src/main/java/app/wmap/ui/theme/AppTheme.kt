package app.wmap.ui.theme

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.ui.platform.LocalContext
import app.wmap.R
import app.wmap.ui.kit.DesignKit
import app.wmap.ui.kit.LocalDesignKit
import app.wmap.ui.kit.MaterialKit
import app.wmap.ui.kit.glass.GlassKit
import app.wmap.ui.kit.glass.GlassTypography
import app.wmap.ui.kit.glass.LocalIsGlassSolid
import app.wmap.ui.kit.glass.glassColors

/** Everything that makes one theme different from another. Screens read only `MaterialTheme`. */
@Immutable
class AppTheme(
    /** Stored in the settings; never change it. */
    val id: String,
    @param:StringRes val title: Int,
    @param:StringRes val description: Int,
    val colors: (context: Context, dark: Boolean) -> ColorScheme,
    val typography: Typography = Typography(),
    val shapes: Shapes = Shapes(),
    val motion: MotionScheme = MotionScheme.expressive(),
    val kit: DesignKit = MaterialKit,
)

object AppThemes {
    private val wallpaperColors = { context: Context, dark: Boolean ->
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }

    val Dynamic = AppTheme(
        id = "dynamic",
        title = R.string.theme_dynamic,
        description = R.string.theme_dynamic_text,
        colors = wallpaperColors,
    )

    val Glass = AppTheme(
        id = "glass",
        title = R.string.theme_glass,
        description = R.string.theme_glass_text,
        colors = { _, dark -> glassColors(dark) },
        typography = GlassTypography,
        kit = GlassKit,
    )

    val all = listOf(Dynamic, Glass)

    fun byId(id: String?): AppTheme = all.find { it.id == id } ?: Dynamic
}

@Composable
fun WMapTheme(
    theme: AppTheme = AppThemes.Dynamic,
    dark: Boolean = isSystemInDarkTheme(),
    isGlassAllowed: Boolean = rememberGlassAllowed(),
    content: @Composable () -> Unit,
) {
    MaterialExpressiveTheme(
        colorScheme = theme.colors(LocalContext.current, dark),
        motionScheme = theme.motion,
        shapes = theme.shapes,
        typography = theme.typography,
    ) {
        CompositionLocalProvider(
            LocalDesignKit provides theme.kit,
            LocalIsGlassSolid provides !isGlassAllowed,
            content = content,
        )
    }
}
