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
    val surfaces: AppSurfaces = MaterialSurfaces,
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
        colors = { context, dark ->
            val colors = wallpaperColors(context, dark)
            // Grey cards look dirty on the coloured background of this theme.
            if (dark) colors else colors.copy(surfaceContainer = colors.surfaceContainerLowest)
        },
        surfaces = GlassSurfaces,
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
    // Never a paler imitation of glass: when it is not allowed, the app is plain Material.
    val shown = if (theme == AppThemes.Glass && !isGlassAllowed) AppThemes.Dynamic else theme
    MaterialExpressiveTheme(
        colorScheme = shown.colors(LocalContext.current, dark),
        motionScheme = shown.motion,
        shapes = shown.shapes,
        typography = shown.typography,
    ) {
        CompositionLocalProvider(LocalAppSurfaces provides shown.surfaces, content = content)
    }
}
