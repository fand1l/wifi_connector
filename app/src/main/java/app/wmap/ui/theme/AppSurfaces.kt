package app.wmap.ui.theme

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ListItemShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape

enum class BarEdge { TOP, BOTTOM }

/**
 * How a theme draws everything that Material colours alone cannot describe. Screens call these
 * instead of choosing between "solid" and "glass" themselves, so a new theme needs no new screens.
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

    /** Fill of a Material container that is already drawn by [panel]. */
    fun containerColor(color: Color): Color

    @Composable
    fun panel(shape: Shape, color: Color): Modifier

    @Composable
    fun rowShapes(index: Int, count: Int): ListItemShapes

    /**
     * Background of a bar that content scrolls under.
     * @param overlap from 0, when nothing is under the bar, to 1.
     */
    @Composable
    fun bar(edge: BarEdge, overlap: () -> Float): Modifier

    @Composable
    fun FloatingIconButton(
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        content: @Composable () -> Unit,
    )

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
