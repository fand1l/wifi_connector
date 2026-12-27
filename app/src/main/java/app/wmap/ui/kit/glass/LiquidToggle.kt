/*
 * Based on the look of LiquidToggle of the Backdrop catalog,
 * https://github.com/Kyant0/AndroidLiquidGlass, sizes from LiquidDroid,
 * https://github.com/NiladriHazra/LiquidDroid. Both under the Apache License 2.0.
 */
package app.wmap.ui.kit.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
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
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule

val ToggleTravel = 22.dp

/** The thumb grows from 37×24 to 58×38 dp when it turns into a drop. */
private const val RISEN_WIDTH = 58f / 37f
private const val RISEN_HEIGHT = 38.3f / 24f

/** Only draws [lens], from 0 for off to 1 for on: the row around it handles touches. */
@Composable
fun LiquidToggle(lens: LiquidLens) {
    val isSolid = LocalIsGlassSolid.current
    val off = Color(0xFF787880).copy(alpha = if (isDarkGlass) 0.36f else 0.26f)
    val on = if (isDarkGlass) Color(0xFF30D158) else Color(0xFF34C759)
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1f else -1f
    val shape = remember { Capsule() }
    val track = rememberLayerBackdrop()
    fun lift() = if (isSolid) 0f else lens.lift.coerceAtLeast(0f)

    Box(contentAlignment = Alignment.CenterStart) {
        Box(
            Modifier
                .layerBackdrop(track)
                .clip(shape)
                .drawBehind { drawRect(lerp(off, on, lens.value.coerceIn(0f, 1f))) }
                .size(63.dp, 28.dp),
        )
        Box(
            Modifier
                .graphicsLayer {
                    translationX = direction * (2.dp + ToggleTravel * lens.value).toPx()
                }
                .drawBackdrop(
                    backdrop = track,
                    shape = { shape },
                    effects = {
                        val lift = lift().coerceAtMost(1f)
                        lens(5.dp.toPx() * lift, 10.dp.toPx() * lift, chromaticAberration = true)
                    },
                    highlight = { Highlight.Default.copy(alpha = lift().coerceAtMost(1f)) },
                    shadow = { Shadow(radius = 5.dp, color = Color.Black.copy(alpha = 0.14f)) },
                    layerBlock = {
                        val stretch = lens.stretch(ToggleTravel.toPx(), density)
                        scaleX = (1f + (RISEN_WIDTH - 1f) * lift()) * stretch
                        scaleY = (1f + (RISEN_HEIGHT - 1f) * lift()) / stretch
                    },
                    onDrawSurface = {
                        drawRect(Color.White, alpha = 1f - 0.9f * lift().coerceAtMost(1f))
                    },
                )
                .size(37.dp, 24.dp),
        )
    }
}
