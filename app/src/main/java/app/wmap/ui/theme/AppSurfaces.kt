package app.wmap.ui.theme

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

enum class BarEdge { TOP, BOTTOM }

/**
 * How a theme draws everything that Material colours alone cannot describe. Screens call these
 * instead of choosing between "solid" and "glass" themselves, so a new theme needs no new screens.
 * Only bars, controls and dialogs are here: rows and cards are content and stay solid everywhere.
 */
// The theme is the receiver here, so these cannot be extensions on Modifier.
@SuppressLint("ModifierFactoryExtensionFunction")
interface AppSurfaces {
    /** Wraps a whole screen: its [Body] and the bars floating above it. */
    @Composable
    fun Frame(content: @Composable () -> Unit)

    /** The scrolling part of a screen together with the background behind it. */
    @Composable
    fun Body(content: @Composable () -> Unit)

    /** Fill of a Material bar that already has the background from [bar]. */
    fun barColor(color: Color): Color

    /**
     * Background of a bar that content scrolls under.
     * @param overlap from 0, when nothing is under the bar, to 1.
     */
    @Composable
    fun bar(edge: BarEdge, overlap: () -> Float): Modifier

    /** Neighbouring icon buttons of a bar, drawn as one shape. */
    @Composable
    fun Controls(content: @Composable RowScope.() -> Unit)

    /** The one prominent action of a screen, floating above its content. */
    @Composable
    fun MainButton(
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        content: @Composable RowScope.() -> Unit,
    )

    @Composable
    fun dialogColor(): Color

    /** Call inside a dialog or a sheet to style the window it lives in. */
    @Composable
    fun DialogWindow()
}

val LocalAppSurfaces = staticCompositionLocalOf<AppSurfaces> { MaterialSurfaces }
