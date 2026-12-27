package app.wmap.ui.kit

import androidx.annotation.DrawableRes
import androidx.compose.animation.ContentTransform
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp

enum class ButtonRole { MAIN, SECONDARY, PLAIN }

enum class Tone { NEUTRAL, INFO, SUCCESS, ERROR }

class Action(
    val label: String,
    val role: ButtonRole = ButtonRole.MAIN,
    val isEnabled: Boolean = true,
    val onClick: () -> Unit,
)

class IconAction(
    @param:DrawableRes val icon: Int,
    val label: String,
    val isBusy: Boolean = false,
    val onClick: () -> Unit,
)

class Tab(@param:DrawableRes val icon: Int, val label: String)

/**
 * Every visible component of the app. A theme is complete only when it draws all of them itself:
 * screens take components from here and never from Material directly, apart from Text and Icon,
 * which have no look of their own.
 *
 * Components do not vibrate. Callbacks arrive already wrapped by [app.wmap.ui.Haptics].
 */
interface DesignKit {
    /** For BSSIDs only: the font may contain nothing but hexadecimal digits and a colon. */
    val bssidFont: FontFamily

    /** Gap between neighbouring [ListRow]s. */
    val rowGap: Dp

    /** Whether [Root] shows its accessory, so that screens do not repeat it among their actions. */
    val hasAccessory: Boolean

    fun tabTransition(): ContentTransform

    /**
     * Wraps the whole app. [tabs] are shown only by kits that navigate with a tab bar.
     * @param accessory an action needed on every tab, next to the tab bar.
     */
    @Composable
    fun Root(
        tabs: List<Tab>,
        selected: Int,
        onSelect: (Int) -> Unit,
        accessory: IconAction,
        content: @Composable () -> Unit,
    )

    /**
     * @param onBack ignored by kits that show tabs.
     * @param bottomBar floats above the content.
     * @param content fills the whole screen and keeps the given padding clear of the bars.
     */
    @Composable
    fun Screen(
        title: String,
        snackbar: SnackbarHostState,
        modifier: Modifier,
        subtitle: String?,
        onBack: (() -> Unit)?,
        actions: List<IconAction>,
        bottomBar: (@Composable ColumnScope.() -> Unit)?,
        content: @Composable (PaddingValues) -> Unit,
    )

    @Composable
    fun Header(text: String, modifier: Modifier)

    /**
     * One row of a list section.
     * @param onLongClick not wrapped by Haptics: long presses vibrate by themselves.
     */
    @Composable
    fun ListRow(
        index: Int,
        count: Int,
        modifier: Modifier,
        isCurrent: Boolean,
        onClick: (() -> Unit)?,
        onLongClick: (() -> Unit)?,
        details: IconAction?,
        leading: @Composable () -> Unit,
        supporting: @Composable () -> Unit,
        title: @Composable () -> Unit,
    )

    /** Purely visual: the caller shows the value as text. */
    @Composable
    fun Signal(rssiDbm: Int)

    /** @param icon null shows progress instead. */
    @Composable
    fun Card(
        title: String,
        modifier: Modifier,
        tone: Tone,
        text: String?,
        @DrawableRes icon: Int?,
        actions: List<Action>,
        content: (@Composable ColumnScope.() -> Unit)?,
    )

    @Composable
    fun Button(action: Action, modifier: Modifier, @DrawableRes icon: Int?)

    /** The one prominent action of a screen, for its bottomBar. */
    @Composable
    fun FloatingButton(action: Action)

    @Composable
    fun Sheet(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit)

    @Composable
    fun Dialog(
        title: String,
        text: String,
        confirm: Action,
        dismiss: Action,
        content: @Composable () -> Unit,
    )

    /** Rows that belong together, in a sheet. */
    @Composable
    fun Group(rows: List<@Composable () -> Unit>)

    @Composable
    fun PropertyRow(label: String, value: String)

    @Composable
    fun BssidRow(bssid: String, copy: IconAction)

    @Composable
    fun FieldRow(label: String, state: TextFieldState)

    @Composable
    fun SwitchRow(title: String, text: String, isOn: Boolean, onChange: (Boolean) -> Unit)

    @Composable
    fun OptionRow(title: String, text: String, isSelected: Boolean, onSelect: () -> Unit)

    @Composable
    fun PasswordField(state: TextFieldState, label: String)
}

val LocalDesignKit = staticCompositionLocalOf<DesignKit> { MaterialKit }
