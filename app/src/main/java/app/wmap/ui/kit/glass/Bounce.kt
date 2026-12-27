package app.wmap.ui.kit.glass

import androidx.compose.animation.core.animate
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.OverscrollFactory
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Velocity
import kotlin.math.abs
import kotlin.math.sign

/** How far content is pulled past its edge, shared by the content and by the title above it. */
@Stable
class Bounce {
    private var pull by mutableFloatStateOf(0f)
    internal var viewport = 0

    val isActive get() = pull != 0f

    /** Half of the finger's way at first, less and less later. */
    val offset get() = rubberBand(pull * 0.55f, viewport.toFloat())

    /** Takes from [delta] what brings already pulled content back. */
    fun relax(delta: Float): Float {
        if (pull == 0f || sign(delta) == sign(pull)) return 0f
        val used = if (abs(delta) > abs(pull)) -pull else delta
        pull += used
        return used
    }

    fun pull(delta: Float) {
        pull += delta
    }

    suspend fun settle(velocity: Float) = animate(
        initialValue = pull,
        targetValue = 0f,
        initialVelocity = velocity.coerceIn(-MAX_VELOCITY, MAX_VELOCITY),
        animationSpec = iosSpring(0.45f, 1f, threshold = 0.5f),
    ) { value, _ -> pull = value }

    private companion object {
        const val MAX_VELOCITY = 9_000f
    }
}

/** Content that bounces off its edges as in iOS, instead of the stretch of Android. */
class BounceFactory(private val bounce: Bounce) : OverscrollFactory {
    override fun createOverscrollEffect(): OverscrollEffect = BounceEffect(bounce)
    override fun equals(other: Any?) = other is BounceFactory && other.bounce === bounce
    override fun hashCode() = System.identityHashCode(bounce)
}

private class BounceEffect(private val bounce: Bounce) : OverscrollEffect {
    override val isInProgress get() = bounce.isActive
    override val node: DelegatableNode = BounceNode(bounce)

    override fun applyToScroll(
        delta: Offset,
        source: NestedScrollSource,
        performScroll: (Offset) -> Offset,
    ): Offset {
        val relaxed = Offset(0f, bounce.relax(delta.y))
        val left = delta - relaxed
        val scrolled = performScroll(left)
        val rest = left.y - scrolled.y
        if (source != NestedScrollSource.UserInput || abs(rest) < 0.5f) return relaxed + scrolled
        bounce.pull(rest)
        return Offset(scrolled.x, delta.y)
    }

    override suspend fun applyToFling(
        velocity: Velocity,
        performFling: suspend (Velocity) -> Velocity,
    ) {
        if (bounce.isActive) {
            bounce.settle(velocity.y)
            return
        }
        val rest = velocity - performFling(velocity)
        if (abs(rest.y) > 1f) bounce.settle(rest.y)
    }
}

private class BounceNode(private val bounce: Bounce) : Modifier.Node(), LayoutModifierNode {
    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints,
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        bounce.viewport = placeable.height
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0) { translationY = bounce.offset }
        }
    }
}
