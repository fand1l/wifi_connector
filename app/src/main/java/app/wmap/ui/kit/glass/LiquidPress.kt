/*
 * Adapted from InteractiveHighlight and LiquidButton of the Backdrop catalog,
 * https://github.com/Kyant0/AndroidLiquidGlass, Apache License 2.0. The glow that spreads after a
 * release is timed as in LiquidDroid, https://github.com/NiladriHazra/LiquidDroid, same license.
 * Changed: a gradient instead of a runtime shader, one class for the glow and the deformation.
 */
package app.wmap.ui.kit.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Glass under a finger: it swells, glows at the touch and leans after the finger. */
@Stable
class LiquidPress(private val scope: CoroutineScope) {
    private val progress = Animatable(0f, 0.001f)
    private val position = Animatable(Offset.Zero, Offset.VectorConverter)
    private val light = Animatable(0f, 0.001f)
    private val spread = Animatable(0f, 0.001f)
    private var start = Offset.Zero

    val layerBlock: GraphicsLayerScope.() -> Unit = {
        val growth = 4.dp.toPx()
        val drag = position.value - start
        val reach = size.minDimension
        translationX = reach * tanh(0.05f * drag.x / reach)
        translationY = reach * tanh(0.05f * drag.y / reach)
        val angle = atan2(drag.y, drag.x)
        val stretchX = abs(cos(angle) * drag.x / size.maxDimension) *
            (size.width / size.height).coerceAtMost(1f)
        val stretchY = abs(sin(angle) * drag.y / size.maxDimension) *
            (size.height / size.width).coerceAtMost(1f)
        // The same growth for a small and for a screen-wide button.
        scaleX = 1f + growth * progress.value / size.width + growth / size.height * stretchX
        scaleY = 1f + growth * progress.value / size.height + growth / size.height * stretchY
    }

    val highlight: Modifier = Modifier.drawWithContent {
        val strength = light.value.coerceIn(0f, 1f)
        if (strength > 0f) {
            drawRect(Color.White, alpha = 0.08f * strength, blendMode = BlendMode.Plus)
            drawRect(
                Brush.radialGradient(
                    listOf(Color.White, Color.White.copy(alpha = 0f)),
                    center = position.value,
                    radius = (size.minDimension * 0.75f).coerceAtMost(80.dp.toPx()) *
                        (1f + 3f * spread.value),
                ),
                alpha = 0.28f * strength,
                blendMode = BlendMode.Plus,
            )
        }
        drawContent()
    }

    /** Only watches the touches; the buttons inside still receive them. */
    val gesture: Modifier = Modifier.pointerInput(this) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            press(down.position)
            do {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id }
                if (change != null) scope.launch { position.snapTo(change.position) }
            } while (event.changes.any { it.pressed })
            release()
        }
    }

    /** For a control that reports its presses itself, such as a row of a scrolling list. */
    suspend fun follow(interactions: InteractionSource) =
        interactions.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> press(interaction.pressPosition)
                is PressInteraction.Release, is PressInteraction.Cancel -> release()
            }
        }

    private fun press(at: Offset) {
        start = at
        scope.launch { position.snapTo(at) }
        scope.launch { progress.animateTo(1f, iosSpring(0.36f, 0.5f)) }
        scope.launch { light.animateTo(1f, iosSpring(0.1f, 1f)) }
        scope.launch { spread.snapTo(0f) }
    }

    private fun release() {
        scope.launch { progress.animateTo(0f, iosSpring(0.36f, 0.5f)) }
        scope.launch { position.animateTo(start, spring(0.5f, 300f)) }
        scope.launch { light.animateTo(0f, iosSpring(0.5f, 1f)) }
        scope.launch { spread.animateTo(1f, iosSpring(0.5f, 1f)) }
    }
}

@Composable
fun rememberLiquidPress(): LiquidPress {
    val scope = rememberCoroutineScope()
    return remember(scope) { LiquidPress(scope) }
}
