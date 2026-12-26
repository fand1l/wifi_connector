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
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.RoundedRectangularShape
import kotlinx.coroutines.launch

/** True when transparency does not suit the phone; every [glass] surface is then opaque. */
val LocalIsGlassSolid = staticCompositionLocalOf { false }

/**
 * Thickness of a piece of glass. The fill stays low: what is under the glass has to show through,
 * and the rim has to bend it visibly.
 */
enum class GlassDepth(
    val blur: Dp,
    val lensHeight: Dp,
    val lensAmount: Dp,
    val lightFill: Float,
    val darkFill: Float,
) {
    /** Buttons in a bar. */
    THIN(1.5.dp, 14.dp, 32.dp, lightFill = 0.22f, darkFill = 0.22f),

    /** Tab bar and floating buttons. */
    REGULAR(5.dp, 22.dp, 52.dp, lightFill = 0.36f, darkFill = 0.34f),

    /** Rows and cards, which lie on the wallpaper. */
    PLATE(5.dp, 18.dp, 44.dp, lightFill = 0.5f, darkFill = 0.42f),

    /** Sheets and alerts, which cover other text. */
    THICK(14.dp, 28.dp, 64.dp, lightFill = 0.6f, darkFill = 0.56f),
}

val isDarkGlass: Boolean
    @Composable @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.surface.luminance() < 0.5f

/**
 * The only way to make a glass surface.
 * @param tint colours the glass; only for the main action.
 * @param fill how much the glass hides, when it differs from the usual for its [depth].
 * @param press makes the glass swell and lean towards the finger.
 */
@Composable
fun Modifier.glass(
    backdrop: Backdrop,
    shape: RoundedRectangularShape,
    depth: GlassDepth,
    tint: Color = Color.Unspecified,
    fill: Float = Float.NaN,
    press: LiquidPress? = null,
): Modifier {
    val isDark = isDarkGlass
    if (LocalIsGlassSolid.current) {
        val scheme = MaterialTheme.colorScheme
        val solid = if (depth == GlassDepth.THICK) scheme.surface else scheme.surfaceContainer
        return this
            .then(if (press != null) Modifier.graphicsLayer(press.layerBlock) else Modifier)
            .clip(shape)
            .background(if (tint.isSpecified) tint else solid)
            .border(1.dp, scheme.outline, shape)
    }
    val color = if (isDark) Color(0xFF14141C) else Color.White
    val strength = when {
        !fill.isNaN() -> fill
        isDark -> depth.darkFill
        else -> depth.lightFill
    }
    val light = LocalGlassLight.current
    val isPlate = depth == GlassDepth.PLATE
    return this
        .drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                colorControls(saturation = 1.2f)
                blur(depth.blur.toPx())
                lens(
                    depth.lensHeight.toPx(),
                    depth.lensAmount.toPx(),
                    depthEffect = true,
                    chromaticAberration = !isPlate,
                )
            },
            highlight = {
                Highlight(
                    width = 1.dp,
                    blurRadius = 0.5.dp,
                    style = HighlightStyle.Default(
                        color = Color.White.copy(alpha = if (isDark) 0.55f else 0.9f),
                        angle = light.floatValue,
                    ),
                )
            },
            shadow = {
                Shadow(
                    radius = if (isPlate) 10.dp else 22.dp,
                    color = Color.Black.copy(alpha = if (isPlate) 0.08f else 0.16f),
                )
            },
            // Light caught inside the edge gives the glass its thickness.
            innerShadow = {
                InnerShadow(
                    radius = 7.dp,
                    offset = DpOffset(0.dp, 2.dp),
                    color = Color.White.copy(alpha = if (isDark) 0.16f else 0.55f),
                )
            },
            layerBlock = press?.layerBlock,
            onDrawSurface = {
                if (tint.isSpecified) {
                    drawRect(tint, blendMode = BlendMode.Hue)
                    drawRect(tint, alpha = 0.72f)
                } else {
                    drawRect(color, alpha = strength)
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
