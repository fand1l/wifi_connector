/*
 * Drawing of the drop is adapted from LiquidBottomTabs of the Backdrop catalog,
 * https://github.com/Kyant0/AndroidLiquidGlass, its size and motion and the scroll distances that
 * fold the bar from LiquidDroid, https://github.com/NiladriHazra/LiquidDroid.
 * Both under the Apache License 2.0.
 * Changed: rewritten around LiquidLens, with a bar that folds into a circle.
 */
package app.wmap.ui.kit.glass

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import app.wmap.ui.kit.Tab
import app.wmap.ui.rememberHaptics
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
import kotlin.math.sign

val TabBarHeight = 64.dp
private val FoldedSize = 52.dp
private val LensHeight = 56.dp
private val LensGrowth = 16.dp
private val TabWidth = 116.dp
private val Inset = 4.dp
private val AccessoryGap = 10.dp
private val FoldedMargin = 20.dp

/** Folds the tab bar on a deliberate scroll down and unfolds it on a scroll up or at the top. */
@Stable
class TabBarFold(density: Density) : NestedScrollConnection {
    private val foldAfter = with(density) { 36.dp.toPx() }
    private val unfoldAfter = with(density) { 20.dp.toPx() }
    private var travel = 0f
    var isFolded by mutableStateOf(false)
        private set

    fun unfold() {
        travel = 0f
        isFolded = false
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        if (available.y > 0.5f) unfold()
        if (source != NestedScrollSource.UserInput || consumed.y == 0f) return Offset.Zero
        if (sign(travel) != sign(consumed.y)) travel = 0f
        travel += consumed.y
        if (travel <= -foldAfter) isFolded = true else if (travel >= unfoldAfter) isFolded = false
        return Offset.Zero
    }
}

/**
 * Glass tabs with a round [accessory] beside them. While content scrolls down, the bar flows into
 * a circle with the icon of the selected tab and both move apart to the edges of the screen.
 */
@Composable
fun GlassTabBar(
    tabs: List<Tab>,
    selected: Int,
    onSelect: (Int) -> Unit,
    fold: TabBarFold,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    accessory: @Composable (Modifier) -> Unit,
) {
    val folded = animateFloatAsState(
        if (fold.isFolded) 1f else 0f, iosSpring(0.34f, 0.8f), label = "fold",
    )
    Layout(
        content = {
            LiquidTabs(
                tabs, selected, onSelect, backdrop,
                folded = { folded.value.coerceIn(0f, 1f) },
                onUnfold = fold::unfold.takeIf { fold.isFolded },
            )
            accessory(Modifier.fillMaxSize())
        },
        modifier = modifier
            .fillMaxWidth()
            .height(TabBarHeight),
    ) { (bar, button), constraints ->
        val f = folded.value
        val full = (TabWidth * tabs.size + Inset * 2).toPx()
        val small = FoldedSize.toPx()
        val round = lerp(TabBarHeight.toPx(), small, f).roundToInt()
        val width = lerp(full, small, f).roundToInt()
        val start = (constraints.maxWidth - full - AccessoryGap.toPx() - TabBarHeight.toPx()) / 2
        val barX = lerp(start, FoldedMargin.toPx(), f)
        val buttonX = lerp(
            start + full + AccessoryGap.toPx(),
            constraints.maxWidth - FoldedMargin.toPx() - small,
            f,
        )
        val tabBar = bar.measure(Constraints.fixed(width, round))
        val action = button.measure(Constraints.fixed(round, round))
        layout(constraints.maxWidth, constraints.maxHeight) {
            val y = (constraints.maxHeight - round) / 2
            tabBar.placeRelative(barX.roundToInt(), y)
            action.placeRelative(buttonX.roundToInt(), y)
        }
    }
}

/**
 * The selection is a drop of glass: it runs to a touched tab and can be dragged between tabs.
 * @param onUnfold not null while the bar is folded; then it is one button.
 */
@Composable
private fun LiquidTabs(
    tabs: List<Tab>,
    selected: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop,
    folded: () -> Float,
    onUnfold: (() -> Unit)?,
) {
    val lens = rememberLiquidLens(selected.toFloat(), LensMotion.Tabs)
    val select by rememberUpdatedState(onSelect)
    val current by rememberUpdatedState(selected)
    val haptics = rememberHaptics()
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1f else -1f
    val density = LocalDensity.current
    val tabPx = with(density) { TabWidth.toPx() }
    val fullSize = DpSize(TabWidth * tabs.size + Inset * 2, TabBarHeight)
    val tintedTabs = rememberLayerBackdrop()
    val isSolid = LocalIsGlassSolid.current
    val shade = if (isDarkGlass) Color.White else Color.Black
    val restAlpha = if (isDarkGlass) 0.14f else 0.08f
    val accent = MaterialTheme.colorScheme.secondary
    val shape = remember { Capsule() }
    val middle = (tabs.size - 1) / 2f

    // Folding keeps the selected icon and pushes the others out of the circle.
    fun foldShift() = direction * folded() * (middle - selected) * tabPx
    LaunchedEffect(selected) { lens.release(selected.toFloat()) }

    Box(contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxSize()
                .glass(backdrop, shape, GlassDepth.REGULAR)
                .clip(shape)
                .then(
                    if (onUnfold != null) {
                        Modifier
                            .semantics { contentDescription = tabs[selected].label }
                            .clickable(null, null, role = Role.Tab, onClick = haptics.tap(onUnfold))
                    } else {
                        Modifier.lensGesture(
                            lens, tabs.size, tabPx, direction < 0f, { current },
                        ) { select(it) }
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                Modifier
                    .then(if (onUnfold != null) Modifier.clearAndSetSemantics {} else Modifier)
                    .requiredSize(fullSize)
                    .graphicsLayer { translationX = foldShift() }
                    .padding(Inset)
                    .selectableGroup(),
            ) {
                tabs.forEachIndexed { index, tab ->
                    TabItem(
                        tab, folded,
                        // For keyboards and TalkBack; fingers are handled by lensGesture.
                        Modifier
                            .semantics { this.selected = index == selected }
                            .then(
                                // Even a disabled clickable would keep the touch from the circle.
                                if (onUnfold == null) {
                                    Modifier.clickable(null, null, role = Role.Tab) { select(index) }
                                } else {
                                    Modifier
                                },
                            ),
                        foldedTint = if (index == selected) accent else Color.Unspecified,
                    )
                }
            }
        }
        // A copy of the bar with accent coloured tabs, visible only through the drop.
        Row(
            Modifier
                .clearAndSetSemantics {}
                .alpha(0f)
                .requiredSize(fullSize)
                .graphicsLayer { translationX = foldShift() }
                .layerBackdrop(tintedTabs)
                .glass(backdrop, shape, GlassDepth.REGULAR)
                .padding(Inset)
                .graphicsLayer(colorFilter = ColorFilter.tint(accent)),
        ) {
            tabs.forEach { tab ->
                TabItem(
                    tab, { 0f },
                    Modifier.graphicsLayer {
                        val scale = lerp(1f, 1.15f, lens.lift)
                        scaleX = scale
                        scaleY = scale
                    },
                )
            }
        }
        Box(
            Modifier
                .requiredSize(TabWidth, LensHeight)
                .graphicsLayer {
                    translationX = direction * (lens.value - middle) * tabPx + foldShift()
                    alpha = (1f - 4f * folded()).coerceIn(0f, 1f)
                }
                .drawBackdrop(
                    backdrop = rememberCombinedBackdrop(backdrop, tintedTabs),
                    shape = { shape },
                    effects = {
                        if (!isSolid) {
                            val lift = lens.lift.coerceIn(0f, 1f)
                            lens(10.dp.toPx() * lift, 11.dp.toPx() * lift, chromaticAberration = true)
                        }
                    },
                    highlight = { Highlight.Default.copy(alpha = lens.lift.coerceIn(0f, 1f)) },
                    shadow = { Shadow(alpha = lens.lift.coerceIn(0f, 1f)) },
                    innerShadow = {
                        val lift = lens.lift.coerceIn(0f, 1f)
                        InnerShadow(radius = 8.dp * lift, alpha = lift)
                    },
                    layerBlock = {
                        val stretch = lens.stretch(tabPx, density.density)
                        val growth = LensGrowth.toPx() * lens.lift
                        scaleX = (1f + growth / size.width) * stretch
                        scaleY = (1f + growth / size.height) / stretch
                    },
                    onDrawSurface = {
                        val lift = lens.lift.coerceIn(0f, 1f)
                        drawRect(shade, alpha = restAlpha * (1f - lift))
                        drawRect(Color.Black, alpha = 0.03f * lift)
                    },
                ),
        )
    }
}

/** Touches anywhere on the bar: the drop runs to the finger at once, the tab changes on release. */
private fun Modifier.lensGesture(
    lens: LiquidLens,
    count: Int,
    tabPx: Float,
    isRtl: Boolean,
    selected: () -> Int,
    onSelect: (Int) -> Unit,
) = pointerInput(lens, count, tabPx, isRtl) {
    val last = count - 1f
    val inset = Inset.toPx()
    val slop = 3.dp.toPx()
    val reach = 48.dp.toPx()
    fun tabsAt(x: Float): Float {
        val fromStart = if (isRtl) size.width - x else x
        return (fromStart - inset) / tabPx - 0.5f
    }
    awaitEachGesture {
        // Taken before the tabs see it, which would report the same tap once more.
        val down = awaitFirstDown(pass = PointerEventPass.Initial)
        down.consume()
        val touched = tabsAt(down.position.x).coerceIn(0f, last).roundToInt()
        lens.press(touched.toFloat())
        var isDragged = false
        var position = down.position
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            event.changes.firstOrNull { it.id == down.id }?.let { change ->
                position = change.position
                change.consume()
                if (abs(position.x - down.position.x) > slop) isDragged = true
                if (isDragged) {
                    val at = tabsAt(position.x)
                    val inside = at.coerceIn(0f, last)
                    lens.follow(inside + rubberBand(at - inside, 0.08f))
                }
            }
        } while (event.changes.any { it.pressed })
        val isInside = position.y in -reach..size.height + reach
        val index = when {
            !isInside -> selected()
            isDragged -> tabsAt(position.x).coerceIn(0f, last).roundToInt()
            else -> touched
        }
        lens.release(index.toFloat())
        if (isInside) onSelect(index)
    }
}

@Composable
private fun TabItem(
    tab: Tab,
    folded: () -> Float,
    modifier: Modifier,
    foldedTint: Color = Color.Unspecified,
) {
    val ink = LocalContentColor.current
    val icon = painterResource(tab.icon)
    Column(
        modifier
            .fillMaxHeight()
            .width(TabWidth),
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                // To the middle of the circle, where the label was.
                .graphicsLayer { translationY = folded() * 7.5.dp.toPx() }
                .size(26.dp)
                .drawBehind {
                    val tint = if (foldedTint.isSpecified) lerp(ink, foldedTint, (4f * folded()).coerceAtMost(1f)) else ink
                    with(icon) { draw(size, colorFilter = ColorFilter.tint(tint)) }
                },
        )
        Text(
            tab.label,
            Modifier.graphicsLayer { alpha = (1f - 2.5f * folded()).coerceIn(0f, 1f) },
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
        )
    }
}
