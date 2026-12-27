package app.wmap.ui

import android.net.Network
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import app.wmap.R
import app.wmap.check.InternetResult
import app.wmap.check.Speed
import app.wmap.data.KnownPoint
import app.wmap.shizuku.ShizukuState
import app.wmap.ui.check.CheckScreen
import app.wmap.ui.check.CheckUiState
import app.wmap.ui.kit.IconAction
import app.wmap.ui.kit.LocalDesignKit
import app.wmap.ui.kit.Tab
import app.wmap.ui.networks.NetworksActions
import app.wmap.ui.networks.NetworksScreen
import app.wmap.ui.networks.NetworksUiState
import app.wmap.ui.networks.PointDetails
import app.wmap.ui.networks.PointDetailsSheet
import app.wmap.ui.networks.PointUi
import app.wmap.ui.networks.SystemActions
import app.wmap.ui.networks.buildPointList
import app.wmap.ui.theme.AppTheme
import app.wmap.ui.theme.AppThemes
import app.wmap.ui.theme.ThemeOptions
import app.wmap.ui.theme.ThemeSheet
import app.wmap.ui.theme.WMapTheme
import app.wmap.wifi.Bssid
import app.wmap.wifi.Security
import app.wmap.wifi.Ssid
import app.wmap.wifi.connect.ConnectState
import app.wmap.wifi.connect.ConnectTarget
import app.wmap.wifi.connect.WifiProfile
import app.wmap.wifi.scan.AccessPoint
import app.wmap.wifi.scan.ScanConditions
import app.wmap.wifi.scan.WifiConnection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowNetwork

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = android.app.Application::class, qualifiers = "w400dp-h2400dp-mdpi")
class HapticsTest {
    @get:Rule val compose = createComposeRule()

    private val played = mutableListOf<HapticFeedbackType>()
    private val recorder = object : HapticFeedback {
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            played += hapticFeedbackType
        }
    }

    private val network: Network = ShadowNetwork.newInstance(1)
    private val ssid = Ssid.ofText("STARLINK")
    private val profile = WifiProfile(ssid, Security.OPEN)
    private val working = point("74:24:9f:00:00:01")
    private val fresh = point("74:24:9f:11:22:33")
    private val known = KnownPoint(working.bssid.value, ssid.hex, Security.OPEN, "Робочий", true)
    private val target = ConnectTarget(profile, fresh.bssid)
    private val connection = WifiConnection(network, working, emptySet())
    private val state = NetworksUiState(
        list = buildPointList(listOf(working, fresh), connection, listOf(known)),
        working = known,
        connection = connection,
    )

    private fun point(bssid: String) =
        AccessPoint(ssid, Bssid.parse(bssid)!!, 5180, -50, Security.OPEN, NOW)

    private fun show(theme: AppTheme = AppThemes.Glass, content: @Composable () -> Unit) =
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides recorder) {
                WMapTheme(theme, dark = false, isGlassAllowed = true) {
                    val haptics = rememberHaptics()
                    LocalDesignKit.current.Root(TABS, 0, { haptics.select() }, IconAction(REFRESH.icon, REFRESH.label, onClick = haptics.tap {}), content)
                }
            }
        }

    /** Presses every control of a freshly composed [content], one at a time. */
    private fun assertEveryTouchVibratesOnce(
        theme: AppTheme = AppThemes.Glass,
        content: @Composable () -> Unit,
    ) {
        var round by mutableIntStateOf(0)
        show(theme) { key(round) { content() } }
        // A tap on a text field only moves the cursor; the keyboard has its own vibration.
        val controls = compose.onAllNodes(hasClickAction() and isEnabled() and !hasSetTextAction())
        val count = controls.fetchSemanticsNodes().size
        assertTrue("no controls found", count > 0)
        repeat(count) { index ->
            round = index + 1
            compose.waitForIdle()
            played.clear()
            val name = controls[index].printToString(maxDepth = 0)
            controls[index].performSemanticsAction(SemanticsActions.OnClick)
            compose.waitForIdle()
            assertEquals("vibrations of $name", 1, played.size)
        }
    }

    @Composable
    private fun List(state: NetworksUiState, isPermissionBlocked: Boolean = false) = NetworksScreen(
        state, NOW, isPermissionBlocked, object : NetworksActions {}, SystemActions(),
        onCheck = {}, onChooseTheme = {},
    )

    @Composable
    private fun Check(state: NetworksUiState, check: CheckUiState) =
        CheckScreen(state, check, NOW, object : NetworksActions {}, {}, {}, {}, {}, {})

    @Test fun `every control of the list vibrates`() = assertEveryTouchVibratesOnce {
        List(state.copy(connect = ConnectState.TimedOut(target), pinned = listOf(profile)))
    }

    @Test fun `every control of the list vibrates in the Material theme`() =
        assertEveryTouchVibratesOnce(AppThemes.Dynamic) {
            List(state.copy(connect = ConnectState.Connected(target)))
        }

    @Test fun `every control of the setup cards vibrates`() = assertEveryTouchVibratesOnce {
        List(
            state.copy(
                conditions = ScanConditions(
                    hasLocationPermission = false, isLocationOn = false, isWifiOn = false,
                ),
                shizuku = ShizukuState.NOT_RUNNING,
            ),
        )
    }

    @Test fun `every control of the check screen vibrates`() = assertEveryTouchVibratesOnce {
        Check(state, CheckUiState(InternetResult.Online(38), Speed(212.4, 24.6)))
    }

    @Test fun `every control of the details vibrates`() = assertEveryTouchVibratesOnce {
        PointDetails(PointUi(fresh), canConnect = true, {}, { _, _ -> })
    }

    @Test fun `every theme option vibrates`() = assertEveryTouchVibratesOnce {
        ThemeOptions(AppThemes.Dynamic, {})
    }

    @Test fun `every control of the passphrase dialog vibrates`() = assertEveryTouchVibratesOnce {
        PassphraseDialog("STARLINK", {}, {})
    }

    @Test fun `every control of the details sheet vibrates`() = assertEveryTouchVibratesOnce {
        PointDetailsSheet(PointUi(fresh), canConnect = true, {}, { _, _ -> }, {})
    }

    @Test fun `every control of the theme sheet vibrates`() = assertEveryTouchVibratesOnce {
        ThemeSheet(AppThemes.Glass, {}, {})
    }

    @Test fun `pulling a sheet down closes it with one vibration`() {
        var isOpen by mutableStateOf(true)
        show { if (isOpen) PointDetailsSheet(PointUi(fresh), true, {}, { _, _ -> }, { isOpen = false }) }
        compose.onNodeWithText("Захист").performTouchInput { swipeDown(centerY, centerY + 900f) }
        compose.waitForIdle()
        compose.onNodeWithText("Захист").assertDoesNotExist()
        assertEquals(1, played.size)
    }

    @Test fun `dragging the drop to another tab vibrates once`() {
        show { List(state) }
        compose.onNodeWithText("Точки").performTouchInput {
            swipe(center, center + Offset(width * 1.1f, 0f))
        }
        compose.waitForIdle()
        assertEquals(listOf(HapticFeedbackType.SegmentTick), played)
    }

    @Test fun `touching a tab vibrates once`() {
        show { List(state) }
        compose.onNodeWithText("Перевірка").performTouchInput { click() }
        compose.waitForIdle()
        assertEquals(listOf(HapticFeedbackType.SegmentTick), played)
    }

    @Test fun `unfolding the tab bar vibrates once`() {
        show { LongText() }
        compose.onNodeWithText("Рядок 5").performTouchInput { swipeUp(centerY, centerY - 600f) }
        compose.waitForIdle()
        compose.onNodeWithText("Точки").assertDoesNotExist()
        played.clear()
        compose.onNodeWithContentDescription("Точки").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Точки").assertExists()
        assertEquals(1, played.size)
    }

    @Test fun `dragging a switch over vibrates once and back does not`() {
        var isOn by mutableStateOf(false)
        show {
            val haptics = rememberHaptics()
            LocalDesignKit.current.SwitchRow("Перемикач", "", isOn) {
                isOn = it
                haptics.toggle(it)
            }
        }
        val row = compose.onNodeWithText("Перемикач")
        row.performTouchInput { swipe(center, center + Offset(60f, 0f)) }
        compose.waitForIdle()
        assertTrue(isOn)
        assertEquals(1, played.size)
        row.performTouchInput {
            down(center)
            repeat(6) { moveBy(Offset(-10f, 0f)) }
            repeat(6) { moveBy(Offset(10f, 0f)) }
            up()
        }
        compose.waitForIdle()
        assertTrue(isOn)
        assertEquals(1, played.size)
    }

    @Composable
    private fun LongText() = LazyColumn(Modifier.fillMaxSize()) {
        items(100) { Text("Рядок $it", Modifier.height(80.dp)) }
    }

    @Test fun `long press vibrates once`() {
        show { List(state) }
        compose.onNodeWithText(fresh.bssid.value).performTouchInput { longClick() }
        compose.waitForIdle()
        assertEquals(listOf(HapticFeedbackType.LongPress), played)
    }

    @Test fun `results vibrate when they arrive and not when shown again`() {
        var outcome by mutableStateOf<Boolean?>(true)
        show { OutcomeHaptics(outcome) }
        compose.waitForIdle()
        assertEquals(emptyList<HapticFeedbackType>(), played)
        for (result in listOf(null, true, null, false)) {
            outcome = result
            compose.waitForIdle()
        }
        assertEquals(listOf(HapticFeedbackType.Confirm, HapticFeedbackType.Reject), played)
    }

    private companion object {
        val REFRESH = IconAction(R.drawable.ic_refresh, "Оновити") {}
        val TABS = listOf(Tab(R.drawable.ic_tab_wifi, "Точки"), Tab(R.drawable.ic_tab_speed, "Перевірка"))
        const val NOW = 1_000_000L
    }
}
