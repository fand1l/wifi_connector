package app.wmap.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * Every touch answers with one of these; HapticsTest fails for a silent control.
 * Long presses are absent on purpose: combinedClickable already vibrates for them.
 */
@Immutable
class Haptics(private val feedback: HapticFeedback) {
    /** Most taps. */
    fun tap(action: () -> Unit) = { play(HapticFeedbackType.ContextClick); action() }

    /** The main action of a screen or a sheet. */
    fun mainTap(action: () -> Unit) = { play(HapticFeedbackType.VirtualKey); action() }

    /** Another option of the same list. */
    fun select() = play(HapticFeedbackType.SegmentTick)

    fun toggle(isOn: Boolean) =
        play(if (isOn) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)

    /** The result of an operation, not of a touch. */
    fun outcome(isSuccess: Boolean) =
        play(if (isSuccess) HapticFeedbackType.Confirm else HapticFeedbackType.Reject)

    private fun play(type: HapticFeedbackType) = feedback.performHapticFeedback(type)
}

@Composable
fun rememberHaptics(): Haptics {
    val feedback = LocalHapticFeedback.current
    return remember(feedback) { Haptics(feedback) }
}

/**
 * Vibrates when an operation ends while the screen is open.
 * @param isSuccess null while there is no result.
 */
@Composable
fun OutcomeHaptics(isSuccess: Boolean?) {
    val haptics = rememberHaptics()
    // Starts with the current value: a result shown again after rotation is not news.
    var known by remember { mutableStateOf(isSuccess) }
    LaunchedEffect(isSuccess) {
        if (isSuccess != null && known == null) haptics.outcome(isSuccess)
        known = isSuccess
    }
}
