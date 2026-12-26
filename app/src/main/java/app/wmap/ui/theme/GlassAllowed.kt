package app.wmap.ui.theme

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import android.view.WindowManager
import android.view.accessibility.AccessibilityManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.util.function.Consumer

/** Medium contrast, the first step above the default in the system settings. */
private const val RAISED_CONTRAST = 0.5f

/**
 * Whether translucent surfaces suit the phone right now. Android turns blur off in battery saver,
 * when overheating and on phones that cannot draw it; raised contrast asks for solid surfaces.
 */
@Composable
fun rememberGlassAllowed(): Boolean {
    val context = LocalContext.current
    var isAllowed by remember(context) { mutableStateOf(context.isGlassAllowed()) }
    DisposableEffect(context) {
        val update = { isAllowed = context.isGlassAllowed() }
        val executor = context.mainExecutor
        val windows = context.getSystemService(WindowManager::class.java)
        val onBlur = Consumer<Boolean> { update() }
        windows.addCrossWindowBlurEnabledListener(executor, onBlur)

        val modes = context.getSystemService(UiModeManager::class.java)
        val onContrast = if (Build.VERSION.SDK_INT >= 34) {
            UiModeManager.ContrastChangeListener { update() }
                .also { modes.addContrastChangeListener(executor, it) }
        } else null

        val accessibility = context.getSystemService(AccessibilityManager::class.java)
        val onContrastText = if (Build.VERSION.SDK_INT >= 36) {
            AccessibilityManager.HighContrastTextStateChangeListener { update() }
                .also { accessibility.addHighContrastTextStateChangeListener(executor, it) }
        } else null

        onDispose {
            windows.removeCrossWindowBlurEnabledListener(onBlur)
            if (Build.VERSION.SDK_INT >= 34 && onContrast != null) {
                modes.removeContrastChangeListener(onContrast)
            }
            if (Build.VERSION.SDK_INT >= 36 && onContrastText != null) {
                accessibility.removeHighContrastTextStateChangeListener(onContrastText)
            }
        }
    }
    return isAllowed
}

private fun Context.isGlassAllowed(): Boolean {
    val hasRaisedContrast = Build.VERSION.SDK_INT >= 34 &&
        getSystemService(UiModeManager::class.java).contrast >= RAISED_CONTRAST
    val hasContrastText = Build.VERSION.SDK_INT >= 36 &&
        getSystemService(AccessibilityManager::class.java).isHighContrastTextEnabled
    return getSystemService(WindowManager::class.java).isCrossWindowBlurEnabled &&
        !hasRaisedContrast && !hasContrastText
}
