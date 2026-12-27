/*
 * Timings and the behaviour of the lens are adapted from dynamics.rs of LiquidDroid,
 * https://github.com/NiladriHazra/LiquidDroid, Apache License 2.0.
 * Changed: rewritten in Kotlin on top of Compose animations.
 */
package app.wmap.ui.kit.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.MotionDurationScale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.tanh
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** A spring described as in iOS: by the duration of one swing and by how much of it is damped. */
fun iosSpring(
    responseSeconds: Float,
    damping: Float,
    threshold: Float = 0.001f,
): AnimationSpec<Float> {
    val frequency = 2 * PI.toFloat() / responseSeconds
    return spring(damping, frequency * frequency, threshold)
}

/** Resistance past a limit: follows the finger at first and never goes further than [limit]. */
fun rubberBand(distance: Float, limit: Float): Float =
    if (limit <= 0f) 0f else distance / (1f + abs(distance) / limit)

/** How a control moves its lens. Positions are in steps of the control, such as tabs. */
class LensMotion(
    val held: AnimationSpec<Float>,
    val released: AnimationSpec<Float>,
    val rise: AnimationSpec<Float>,
    val fall: AnimationSpec<Float>,
    /** The lens stays risen until it is this close to its place; null lets it fall on the way. */
    val fallDistance: Float?,
) {
    companion object {
        val Tabs = LensMotion(
            held = iosSpring(0.20f, 0.85f),
            released = iosSpring(0.40f, 0.85f),
            rise = iosSpring(0.25f, 1f),
            fall = iosSpring(0.25f, 1f),
            fallDistance = 0.07f,
        )
        val Switch = LensMotion(
            held = iosSpring(0.30f, 0.75f),
            released = iosSpring(0.30f, 0.75f),
            rise = iosSpring(0.27f, 0.625f),
            fall = iosSpring(0.50f, 0.70f),
            fallDistance = null,
        )
    }
}

/**
 * A lens that lies flat as a thumb or a selection, rises under a finger into a drop of glass,
 * flows to its new place and settles there.
 */
@Stable
class LiquidLens(private val scope: CoroutineScope, start: Float, private val motion: LensMotion) {
    private val position = Animatable(start, 0.0005f)
    private val height = Animatable(0f, 0.001f)
    private var settling: Job? = null
    private var isHeld = false
    private var riseStartedMs = 0L

    var target by mutableFloatStateOf(start)
        private set
    val value get() = position.value

    /** 0 is flat, 1 is risen; springs may go slightly past both. */
    val lift get() = height.value

    /** Speed squeezes the drop into a longer and lower one of the same area. */
    fun stretch(stepPx: Float, density: Float): Float =
        1f + 0.15f * tanh(abs(position.velocity) * stepPx / density / 1100f)

    fun press(at: Float = target) {
        settling?.cancel()
        if (!isHeld) rise()
        isHeld = true
        moveTo(at, motion.held)
    }

    fun follow(at: Float) = moveTo(at, motion.held)

    /** Goes to [at] and falls there. Also moves a lens that nobody touches. */
    fun release(at: Float) {
        val wasHeld = isHeld
        isHeld = false
        if (!wasHeld && at == target) return
        if (height.targetValue == 0f) rise()
        moveTo(at, motion.released)
        settling?.cancel()
        settling = scope.launch {
            // Even a quick tap has to show the drop.
            delay((MIN_RISE_MS - (nowMs() - riseStartedMs)).coerceAtLeast(0))
            motion.fallDistance?.let { near ->
                snapshotFlow { abs(position.value - target) <= near }.first { it }
            }
            height.animateTo(0f, motion.fall)
        }
    }

    private fun rise() {
        // With animations removed in the settings a thumb only changes its place.
        if (scope.coroutineContext[MotionDurationScale]?.scaleFactor == 0f) return
        riseStartedMs = nowMs()
        scope.launch { height.animateTo(1f, motion.rise) }
    }

    private fun moveTo(at: Float, spec: AnimationSpec<Float>) {
        target = at
        scope.launch { position.animateTo(at, spec) }
    }

    private fun nowMs() = System.nanoTime() / 1_000_000

    private companion object {
        const val MIN_RISE_MS = 220L
    }
}

@Composable
fun rememberLiquidLens(start: Float, motion: LensMotion): LiquidLens {
    val scope = rememberCoroutineScope()
    return remember(scope, motion) { LiquidLens(scope, start, motion) }
}
