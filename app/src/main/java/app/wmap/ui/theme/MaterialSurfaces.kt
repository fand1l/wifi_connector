package app.wmap.ui.theme

import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape

/** Plain Material 3 Expressive. */
@SuppressLint("ModifierFactoryExtensionFunction")
object MaterialSurfaces : AppSurfaces {
    @Composable
    override fun Frame(content: @Composable () -> Unit) = content()

    @Composable
    override fun Body(content: @Composable () -> Unit) =
        Surface(color = MaterialTheme.colorScheme.surface, content = content)

    override fun containerColor(color: Color) = color

    @Composable
    override fun panel(shape: Shape, color: Color): Modifier = Modifier

    @Composable
    override fun rowShapes(index: Int, count: Int) = ListItemDefaults.segmentedShapes(index, count)

    @Composable
    override fun bar(edge: BarEdge, overlap: () -> Float): Modifier =
        // The top app bar changes its own colour while scrolling.
        if (edge == BarEdge.TOP) Modifier else Modifier.background(MaterialTheme.colorScheme.surface)

    @Composable
    override fun FloatingIconButton(
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        content: @Composable () -> Unit,
    ) = IconButton(onClick, modifier, enabled, content = content)

    @Composable
    override fun MainButton(
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        content: @Composable RowScope.() -> Unit,
    ) = Button(onClick, ButtonDefaults.shapes(), modifier, enabled, content = content)

    @Composable
    override fun dialogColor() = MaterialTheme.colorScheme.surfaceContainerLow

    @Composable
    override fun DialogWindow() = Unit
}
