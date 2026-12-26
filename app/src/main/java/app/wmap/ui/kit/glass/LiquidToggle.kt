/*
 * Based on the look of LiquidToggle of the Backdrop catalog,
 * https://github.com/Kyant0/AndroidLiquidGlass, Apache License 2.0.
 */
package app.wmap.ui.kit.glass

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import kotlin.math.abs

private val Travel = 20.dp

/** Only draws: the row around it handles touches. The thumb turns into glass while it moves. */
@Composable
fun LiquidToggle(isOn: Boolean, isPressed: Boolean) {
    val target = if (isOn) 1f else 0f
    val position by animateFloatAsState(target, spring(0.8f, 500f), label = "thumb")
    val isLiquid = !LocalIsGlassSolid.current && (isPressed || abs(position - target) > 0.1f)
    val liquid by animateFloatAsState(
        if (isLiquid) 1f else 0f, spring(0.7f, 500f), label = "liquid",
    )
    val off = Color(0xFF787880).copy(alpha = if (isDarkGlass) 0.36f else 0.22f)
    val on = if (isDarkGlass) Color(0xFF30D158) else Color(0xFF34C759)
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1f else -1f
    val shape = remember { Capsule() }
    val track = rememberLayerBackdrop()

    Box(contentAlignment = Alignment.CenterStart) {
        Box(
            Modifier
                .layerBackdrop(track)
                .clip(shape)
                .drawBehind { drawRect(lerp(off, on, position.coerceIn(0f, 1f))) }
                .size(64.dp, 28.dp),
        )
        Box(
            Modifier
                .graphicsLayer {
                    translationX = direction * (2.dp + Travel * position).toPx()
                }
                .drawBackdrop(
                    backdrop = track,
                    shape = { shape },
                    effects = {
                        val amount = liquid.coerceIn(0f, 1f)
                        lens(5.dp.toPx() * amount, 10.dp.toPx() * amount, chromaticAberration = true)
                    },
                    highlight = { Highlight.Ambient.copy(alpha = liquid.coerceIn(0f, 1f)) },
                    shadow = { Shadow(radius = 4.dp, color = Color.Black.copy(alpha = 0.12f)) },
                    layerBlock = {
                        val scale = lerp(1f, 1.4f, liquid)
                        scaleX = scale
                        scaleY = scale
                    },
                    onDrawSurface = {
                        drawRect(Color.White, alpha = (1f - 0.8f * liquid).coerceIn(0f, 1f))
                    },
                )
                .size(40.dp, 24.dp),
        )
    }
}
