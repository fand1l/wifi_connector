package app.wmap.ui.theme

import android.annotation.SuppressLint
import android.view.WindowManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.drawPlainBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow

/**
 * What bars and controls of one screen see through themselves: the wallpaper with the content on it.
 */
private val LocalGlassBackdrop = staticCompositionLocalOf<LayerBackdrop> {
    error("Glass has to be inside AppSurfaces.Frame")
}

/**
 * Liquid glass on the layer of controls. The only place that draws glass: screens never build their
 * own out of blur, opacity and borders. Shown only while [rememberGlassAllowed] agrees.
 */
@SuppressLint("ModifierFactoryExtensionFunction")
object GlassSurfaces : AppSurfaces {
    private val PressedGrowth = 4.dp

    @Composable
    override fun Frame(content: @Composable () -> Unit) =
        CompositionLocalProvider(
            LocalGlassBackdrop provides rememberLayerBackdrop(),
            content = content,
        )

    @Composable
    override fun Body(content: @Composable () -> Unit) {
        val colors = MaterialTheme.colorScheme
        Box(
            Modifier
                .fillMaxSize()
                .layerBackdrop(LocalGlassBackdrop.current)
                .drawBehind { drawWallpaper(colors) },
        ) {
            CompositionLocalProvider(LocalContentColor provides colors.onSurface, content = content)
        }
    }

    override fun barColor(color: Color) = Color.Transparent

    @Composable
    override fun bar(edge: BarEdge, overlap: () -> Float): Modifier {
        val surface = MaterialTheme.colorScheme.surface
        return Modifier.drawPlainBackdrop(
            backdrop = LocalGlassBackdrop.current,
            shape = { RectangleShape },
            effects = { blur(10.dp.toPx()) },
            onDrawSurface = {
                drawRect(surface, alpha = 0.5f * overlap())
                // Fades out towards the content instead of ending in a hard line.
                val fade = 10.dp.toPx().coerceAtMost(size.height)
                val mask = when (edge) {
                    BarEdge.TOP -> Brush.verticalGradient(
                        listOf(Color.Black, Color.Transparent), size.height - fade, size.height,
                    )
                    BarEdge.BOTTOM -> Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black), 0f, fade,
                    )
                }
                drawRect(mask, blendMode = BlendMode.DstIn)
            },
        )
    }

    @Composable
    override fun Controls(content: @Composable RowScope.() -> Unit) {
        var isPressed by remember { mutableStateOf(false) }
        Row(
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .then(interactiveGlass(MaterialTheme.colorScheme.surface, 0.3f, 2.dp, isPressed))
                // The buttons inside handle the touches; the shared shape only reacts to them.
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        isPressed = true
                        do { val event = awaitPointerEvent() } while (event.changes.any { it.pressed })
                        isPressed = false
                    }
                },
            content = content,
        )
    }

    @Composable
    override fun MainButton(
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        content: @Composable RowScope.() -> Unit,
    ) {
        val colors = MaterialTheme.colorScheme
        val interactions = remember { MutableInteractionSource() }
        val isPressed by interactions.collectIsPressedAsState()
        val tint = if (enabled) colors.primary else colors.surfaceContainerHighest
        Row(
            modifier = modifier
                .then(interactiveGlass(tint, 0.85f, 10.dp, isPressed))
                .clickable(interactions, ripple(), enabled, role = Role.Button, onClick = onClick)
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CompositionLocalProvider(
                LocalContentColor provides
                    if (enabled) colors.onPrimary else colors.onSurface.copy(alpha = 0.5f),
            ) { content() }
        }
    }

    @Composable
    override fun dialogColor() = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.6f)

    /** A dialog is a separate window and cannot see our layers, so the system blurs behind it. */
    @Composable
    override fun DialogWindow() {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window ?: return
        val radius = with(LocalDensity.current) { 24.dp.roundToPx() }
        DisposableEffect(window, radius) {
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            window.attributes = window.attributes.apply { blurBehindRadius = radius }
            onDispose { window.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND) }
        }
    }

    @Composable
    private fun interactiveGlass(
        tint: Color,
        tintAlpha: Float,
        blurRadius: Dp,
        isPressed: Boolean,
    ): Modifier {
        val press by animateFloatAsState(
            if (isPressed) 1f else 0f,
            MaterialTheme.motionScheme.fastSpatialSpec(),
            label = "press",
        )
        return Modifier.drawBackdrop(
            backdrop = LocalGlassBackdrop.current,
            shape = { CircleShape },
            effects = {
                vibrancy()
                blur(blurRadius.toPx())
                lens(12.dp.toPx(), 24.dp.toPx(), chromaticAberration = true)
            },
            highlight = { Highlight.Default },
            shadow = { Shadow(radius = 12.dp) },
            layerBlock = {
                // The same growth for a small and for a screen-wide button.
                val growth = PressedGrowth.toPx() * press
                scaleX = 1f + growth / size.width
                scaleY = 1f + growth / size.height
            },
            onDrawSurface = { drawRect(tint, alpha = tintAlpha) },
        )
    }
}

/** Large soft spots in the theme colours: glass over a flat fill would have nothing to refract. */
private fun DrawScope.drawWallpaper(colors: ColorScheme) {
    drawRect(colors.surface)
    fun spot(color: Color, x: Float, y: Float, radius: Float) {
        val center = Offset(size.width * x, size.height * y)
        val radiusPx = size.width * radius
        drawCircle(
            Brush.radialGradient(
                // Fading to Color.Transparent would go through grey: it is transparent black.
                0f to color, 0.5f to color.copy(alpha = 0.8f), 1f to color.copy(alpha = 0f),
                center = center, radius = radiusPx,
            ),
            radiusPx, center,
        )
    }
    // Container tones keep text readable in both the light and the dark scheme.
    spot(colors.inversePrimary, 0.0f, 0.05f, 0.80f)
    spot(colors.tertiaryContainer, 1.05f, 0.28f, 0.85f)
    spot(colors.primaryContainer, 0.0f, 0.58f, 0.80f)
    spot(colors.inversePrimary, 1.0f, 0.85f, 0.70f)
    spot(colors.tertiaryContainer, 0.1f, 1.0f, 0.70f)
}
