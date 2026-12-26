package app.wmap.ui.theme

import android.annotation.SuppressLint
import android.view.WindowManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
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

/** What glass on one screen can see: panels only the wallpaper, floating controls also the panels. */
@Immutable
private class GlassLayers(val wallpaper: LayerBackdrop, val body: LayerBackdrop)

private val LocalGlassLayers = staticCompositionLocalOf<GlassLayers> {
    error("Glass has to be inside AppSurfaces.Frame")
}

@SuppressLint("ModifierFactoryExtensionFunction")
object GlassSurfaces : AppSurfaces {
    private const val PANEL_ALPHA = 0.55f
    private const val PRESSED_SCALE = 1.06f

    @Composable
    override fun Frame(content: @Composable () -> Unit) {
        val wallpaper = rememberLayerBackdrop()
        val body = rememberLayerBackdrop()
        val layers = remember(wallpaper, body) { GlassLayers(wallpaper, body) }
        CompositionLocalProvider(LocalGlassLayers provides layers, content = content)
    }

    @Composable
    override fun Body(content: @Composable () -> Unit) {
        val layers = LocalGlassLayers.current
        val colors = MaterialTheme.colorScheme
        Box(
            Modifier
                .fillMaxSize()
                .layerBackdrop(layers.body),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .layerBackdrop(layers.wallpaper)
                    .drawBehind { drawWallpaper(colors) },
            )
            CompositionLocalProvider(LocalContentColor provides colors.onSurface, content = content)
        }
    }

    override fun containerColor(color: Color) = Color.Transparent

    @Composable
    override fun panel(shape: Shape, color: Color): Modifier = Modifier.drawBackdrop(
        backdrop = LocalGlassLayers.current.wallpaper,
        shape = { shape },
        effects = {
            vibrancy()
            blur(4.dp.toPx())
            lens(refractionHeight = 14.dp.toPx(), refractionAmount = 28.dp.toPx())
        },
        highlight = { Highlight.Ambient },
        shadow = null,
        onDrawSurface = { drawRect(color, alpha = PANEL_ALPHA) },
    )

    @Composable
    override fun rowShapes(index: Int, count: Int) =
        // The glass keeps its outline, so the row inside must not morph away from it.
        ListItemDefaults.segmentedShapes(index, count).shape.let {
            ListItemDefaults.shapes(it, it, it, it, it, it)
        }

    @Composable
    override fun bar(edge: BarEdge, overlap: () -> Float): Modifier {
        val surface = MaterialTheme.colorScheme.surface
        return Modifier.drawPlainBackdrop(
            backdrop = LocalGlassLayers.current.body,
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
    override fun FloatingIconButton(
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        content: @Composable () -> Unit,
    ) {
        val interactions = remember { MutableInteractionSource() }
        Box(
            modifier = modifier
                .padding(horizontal = 4.dp)
                .then(floating(MaterialTheme.colorScheme.surface, 0.3f, 2.dp, interactions))
                .clickable(interactions, ripple(), enabled, role = Role.Button, onClick = onClick)
                .size(48.dp),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(
                LocalContentColor provides MaterialTheme.colorScheme.onSurface,
                content = content,
            )
        }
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
        val tint = if (enabled) colors.primary else colors.surfaceContainerHighest
        Row(
            modifier = modifier
                .then(floating(tint, 0.85f, 10.dp, interactions))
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
    override fun dialogColor(): Color {
        val alpha = if (isWindowBlurEnabled()) 0.6f else 0.96f
        return MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = alpha)
    }

    /** A dialog is a separate window and cannot see our layers, so the system blurs behind it. */
    @Composable
    override fun DialogWindow() {
        if (!isWindowBlurEnabled()) return
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window ?: return
        val radius = with(LocalDensity.current) { 24.dp.roundToPx() }
        SideEffect {
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            window.attributes = window.attributes.apply { blurBehindRadius = radius }
        }
    }

    /** Off in battery saver and on phones where the vendor disabled it. */
    @Composable
    private fun isWindowBlurEnabled(): Boolean {
        val context = LocalContext.current
        return remember(context) {
            context.getSystemService(WindowManager::class.java).isCrossWindowBlurEnabled
        }
    }

    @Composable
    private fun floating(
        tint: Color,
        tintAlpha: Float,
        blurRadius: Dp,
        interactions: MutableInteractionSource,
    ): Modifier {
        val pressed by interactions.collectIsPressedAsState()
        val scale by animateFloatAsState(
            if (pressed) PRESSED_SCALE else 1f,
            MaterialTheme.motionScheme.fastSpatialSpec(),
            label = "press",
        )
        return Modifier.drawBackdrop(
            backdrop = LocalGlassLayers.current.body,
            shape = { CircleShape },
            effects = {
                vibrancy()
                blur(blurRadius.toPx())
                lens(12.dp.toPx(), 24.dp.toPx(), chromaticAberration = true)
            },
            highlight = { Highlight.Default },
            shadow = { Shadow(radius = 12.dp) },
            layerBlock = {
                scaleX = scale
                scaleY = scale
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
