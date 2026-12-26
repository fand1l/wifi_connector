/*
 * Adapted from LiquidBottomTabs and DampedDragAnimation of the Backdrop catalog,
 * https://github.com/Kyant0/AndroidLiquidGlass, Apache License 2.0.
 * Changed: the lens follows the selected tab given by the caller, fixed tab width, opaque variant.
 */
package app.wmap.ui.kit.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import app.wmap.ui.kit.Tab
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

val TabBarHeight = 64.dp
private val LensHeight = 56.dp
private val TabWidth = 116.dp
private val Inset = 4.dp

/** A glass tab bar whose selection is a drop of glass: it can be tapped or dragged between tabs. */
@Composable
fun LiquidTabs(
    tabs: List<Tab>,
    selected: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val drop = remember(scope) { LiquidDrop(scope, selected.toFloat(), (tabs.size - 1).toFloat()) }
    val select by rememberUpdatedState(onSelect)
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1f else -1f
    val tabPx = with(LocalDensity.current) { TabWidth.toPx() }
    val tintedTabs = rememberLayerBackdrop()
    val isSolid = LocalIsGlassSolid.current
    val shade = if (isDarkGlass) Color.White else Color.Black
    val restAlpha = if (isDarkGlass) 0.14f else 0.08f
    val shape = remember { Capsule() }
    LaunchedEffect(selected) { drop.moveTo(selected.toFloat()) }

    Box(modifier.width(TabWidth * tabs.size + Inset * 2), contentAlignment = Alignment.CenterStart) {
        Row(
            Modifier
                .glass(backdrop, shape, GlassDepth.REGULAR)
                .height(TabBarHeight)
                .fillMaxWidth()
                .padding(Inset)
                .selectableGroup(),
        ) {
            tabs.forEachIndexed { index, tab ->
                TabItem(
                    tab,
                    Modifier
                        .semantics { this.selected = index == selected }
                        .clickable(null, null, role = Role.Tab) { select(index) },
                )
            }
        }
        // A copy of the bar with accent coloured tabs, visible only through the drop.
        Row(
            Modifier
                .clearAndSetSemantics {}
                .alpha(0f)
                .layerBackdrop(tintedTabs)
                .glass(backdrop, shape, GlassDepth.REGULAR)
                .height(TabBarHeight)
                .fillMaxWidth()
                .padding(Inset)
                .graphicsLayer(colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.secondary)),
        ) {
            tabs.forEach { tab ->
                TabItem(
                    tab,
                    Modifier.graphicsLayer {
                        val scale = lerp(1f, 1.15f, drop.press)
                        scaleX = scale
                        scaleY = scale
                    },
                )
            }
        }
        Box(
            Modifier
                .padding(horizontal = Inset)
                .graphicsLayer { translationX = direction * drop.value * tabPx }
                .pointerInput(drop, tabPx, direction) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        drop.grab()
                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change != null) {
                                drop.drag(
                                    change.positionChange().x / tabPx * direction,
                                    change.uptimeMillis,
                                )
                            }
                        } while (event.changes.any { it.pressed })
                        val index = drop.target.roundToInt()
                        drop.moveTo(index.toFloat())
                        select(index)
                    }
                }
                .drawBackdrop(
                    backdrop = rememberCombinedBackdrop(backdrop, tintedTabs),
                    shape = { shape },
                    effects = {
                        if (!isSolid) {
                            lens(
                                10.dp.toPx() * drop.press,
                                14.dp.toPx() * drop.press,
                                chromaticAberration = true,
                            )
                        }
                    },
                    highlight = { Highlight.Default.copy(alpha = drop.press) },
                    shadow = { Shadow(alpha = drop.press) },
                    innerShadow = { InnerShadow(radius = 8.dp * drop.press, alpha = drop.press) },
                    layerBlock = {
                        val squash = (drop.velocity / 10f).coerceIn(-0.25f, 0.25f)
                        scaleX = drop.scaleX / (1f - abs(squash) * 0.75f)
                        scaleY = drop.scaleY * (1f - abs(squash) * 0.25f)
                    },
                    onDrawSurface = {
                        drawRect(shade, alpha = restAlpha * (1f - drop.press))
                        drawRect(Color.Black, alpha = 0.03f * drop.press)
                    },
                )
                .size(TabWidth, LensHeight),
        )
    }
}

@Composable
private fun TabItem(tab: Tab, modifier: Modifier) = Column(
    modifier
        .fillMaxHeight()
        .width(TabWidth),
    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    horizontalAlignment = Alignment.CenterHorizontally,
) {
    Icon(painterResource(tab.icon), null, Modifier.size(26.dp))
    Text(tab.label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
}

/** Position and deformation of the drop, in tabs. */
@Stable
private class LiquidDrop(private val scope: CoroutineScope, start: Float, private val last: Float) {
    private val valueAnimation = Animatable(start, 0.001f)
    private val pressAnimation = Animatable(0f, 0.001f)
    private val scaleXAnimation = Animatable(1f, 0.001f)
    private val scaleYAnimation = Animatable(1f, 0.001f)
    private val velocityAnimation = Animatable(0f, 0.01f)
    private val tracker = VelocityTracker()

    val value get() = valueAnimation.value
    val press get() = pressAnimation.value
    val scaleX get() = scaleXAnimation.value
    val scaleY get() = scaleYAnimation.value
    val velocity get() = velocityAnimation.value
    var target = start
        private set

    fun grab() {
        tracker.resetTracking()
        target = value
        // Ends a running moveTo, which would otherwise shrink the drop under the finger.
        scope.launch { valueAnimation.stop() }
        swell(PRESSED_SCALE, 1f)
    }

    fun drag(tabs: Float, uptimeMs: Long) {
        target = (target + tabs).coerceIn(0f, last)
        tracker.addPosition(uptimeMs, Offset(target, 0f))
        val velocity = tracker.calculateVelocity().x
        scope.launch { valueAnimation.animateTo(target, spring(1f, 1000f, 0.001f)) }
        scope.launch { velocityAnimation.animateTo(velocity, spring(0.5f, 300f)) }
    }

    fun moveTo(tab: Float) {
        target = tab
        scope.launch {
            launch { velocityAnimation.animateTo(0f, spring(0.5f, 300f)) }
            if (abs(value - tab) > 0.05f) swell(PRESSED_SCALE, 1f)
            valueAnimation.animateTo(tab, spring(0.85f, 420f, 0.001f))
            swell(1f, 0f)
        }
    }

    private fun swell(scale: Float, press: Float) {
        scope.launch { pressAnimation.animateTo(press, spring(1f, 1000f, 0.001f)) }
        scope.launch { scaleXAnimation.animateTo(scale, spring(0.6f, 250f, 0.001f)) }
        scope.launch { scaleYAnimation.animateTo(scale, spring(0.7f, 250f, 0.001f)) }
    }

    private companion object {
        const val PRESSED_SCALE = 76f / 56f
    }
}
