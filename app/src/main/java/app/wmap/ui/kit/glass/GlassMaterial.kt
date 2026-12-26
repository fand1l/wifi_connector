package app.wmap.ui.kit.glass

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.RoundedRectangularShape
import kotlinx.coroutines.launch

/** True when transparency does not suit the phone; every [glass] surface is then opaque. */
val LocalIsGlassSolid = staticCompositionLocalOf { false }

/** Thickness of a piece of glass: thicker glass hides more and bends the edges wider. */
enum class GlassDepth(
    val blur: Dp,
    val lensHeight: Dp,
    val lensAmount: Dp,
    val lightFill: Float,
    val darkFill: Float,
) {
    /** Buttons in a bar. */
    THIN(3.dp, 12.dp, 24.dp, lightFill = 0.35f, darkFill = 0.35f),

    /** Tab bar and floating buttons. */
    REGULAR(6.dp, 20.dp, 28.dp, lightFill = 0.45f, darkFill = 0.45f),

    /** Sheets and alerts, which hold text. */
    THICK(20.dp, 24.dp, 48.dp, lightFill = 0.72f, darkFill = 0.66f),
}

val isDarkGlass: Boolean
    @Composable @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.surface.luminance() < 0.5f

/**
 * The only way to make a glass surface.
 * @param tint colours the glass; only for the main action.
 * @param press makes the glass swell and lean towards the finger.
 */
@Composable
fun Modifier.glass(
    backdrop: Backdrop,
    shape: RoundedRectangularShape,
    depth: GlassDepth,
    tint: Color = Color.Unspecified,
    press: LiquidPress? = null,
): Modifier {
    val isDark = isDarkGlass
    val fill = when {
        depth == GlassDepth.THICK -> if (isDark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)
        else -> if (isDark) Color(0xFF3A3A3C) else Color(0xFFFCFCFD)
    }
    if (LocalIsGlassSolid.current) {
        return this
            .then(if (press != null) Modifier.graphicsLayer(press.layerBlock) else Modifier)
            .shadow(6.dp, shape)
            .clip(shape)
            .background(if (tint.isSpecified) tint else fill)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
    }
    return this
        .drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                vibrancy()
                blur(depth.blur.toPx())
                lens(
                    depth.lensHeight.toPx(),
                    depth.lensAmount.toPx(),
                    depthEffect = depth == GlassDepth.THICK,
                    chromaticAberration = depth != GlassDepth.THICK,
                )
            },
            highlight = { if (depth == GlassDepth.THICK) Highlight.Plain else Highlight.Default },
            shadow = { Shadow(radius = 20.dp, color = Color.Black.copy(alpha = 0.12f)) },
            layerBlock = press?.layerBlock,
            onDrawSurface = {
                if (tint.isSpecified) {
                    drawRect(tint, blendMode = BlendMode.Hue)
                    drawRect(tint, alpha = 0.82f)
                } else {
                    drawRect(fill, alpha = if (isDark) depth.darkFill else depth.lightFill)
                }
            },
        )
        .then(press?.highlight ?: Modifier)
}

/** Darkens a pressed row or button the way iOS does, instead of a ripple. */
object PressShade : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        PressShadeNode(interactionSource)

    override fun equals(other: Any?) = other === this
    override fun hashCode() = System.identityHashCode(this)
}

private class PressShadeNode(private val interactions: InteractionSource) :
    Modifier.Node(), DrawModifierNode {
    private var isPressed = false

    override fun onAttach() {
        coroutineScope.launch {
            interactions.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> isPressed = true
                    is PressInteraction.Release, is PressInteraction.Cancel -> isPressed = false
                }
                invalidateDraw()
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        // Mid grey is visible on both light and dark surfaces.
        if (isPressed) drawRect(Color(0xFF787880), alpha = 0.22f)
    }
}
