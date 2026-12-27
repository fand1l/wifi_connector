package app.wmap.ui

import android.net.Network
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeUp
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
import app.wmap.ui.networks.PointUi
import app.wmap.ui.networks.SystemActions
import app.wmap.ui.networks.buildPointList
import app.wmap.ui.theme.AppTheme
import app.wmap.ui.theme.AppThemes
import app.wmap.ui.theme.ThemeOptions
import app.wmap.ui.theme.WMapTheme
import app.wmap.wifi.Bssid
import app.wmap.wifi.Security
import app.wmap.wifi.Ssid
import app.wmap.wifi.connect.ConnectState
import app.wmap.wifi.connect.ConnectTarget
import app.wmap.wifi.connect.WifiProfile
import app.wmap.wifi.scan.AccessPoint
import app.wmap.wifi.scan.WifiConnection
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowNetwork

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = android.app.Application::class, qualifiers = "w400dp-h880dp-xhdpi")
class ScreensTest {
    @get:Rule val compose = createComposeRule()

    private val network: Network = ShadowNetwork.newInstance(1)
    private val ssid = Ssid.ofText("STARLINK")
    private val profile = WifiProfile(ssid, Security.OPEN)

    private fun point(
        bssid: String, mhz: Int, rssi: Int,
        name: Ssid = ssid, security: Security = Security.OPEN, seen: Long = NOW - 2_000,
    ) = AccessPoint(name, Bssid.parse(bssid)!!, mhz, rssi, security, seen)

    private val working = point("74:24:9f:00:00:01", 5180, -48)
    private val fresh = point("74:24:9f:11:22:33", 5745, -52)
    private val scanned = listOf(
        working,
        point("76:24:9f:00:00:02", 2412, -60),
        fresh,
        point("76:24:9f:11:22:34", 2437, -71, seen = NOW - 95_000),
        point("a0:b1:c2:00:11:22", 5955, -81, Ssid.ofText("Сусід 🛰"), Security.WPA3),
        point("a0:b1:c2:55:11:22", 2462, -86, Ssid("")),
    )
    private val known =
        listOf(KnownPoint(working.bssid.value, ssid.hex, Security.OPEN, "Робочий", true))

    private fun state(on: AccessPoint = working) = NetworksUiState(
        list = buildPointList(scanned, WifiConnection(network, on, emptySet()), known),
        lastSeenAtElapsedMs = NOW - 2_000,
        working = known.single(),
        connection = WifiConnection(network, on, emptySet()),
    )

    private fun show(
        dark: Boolean = false,
        theme: AppTheme = AppThemes.Dynamic,
        isGlassAllowed: Boolean = true,
        tab: Int = 0,
        content: @Composable () -> Unit,
    ) = compose.setContent {
        WMapTheme(theme, dark, isGlassAllowed) {
            LocalDesignKit.current.Root(TABS, tab, {}, REFRESH, content)
        }
    }

    private fun shot(name: String) =
        compose.onRoot().captureRoboImage("build/screenshots/$name.png")

    private fun showList(
        state: NetworksUiState,
        actions: NetworksActions = object : NetworksActions {},
        dark: Boolean = false,
        theme: AppTheme = AppThemes.Dynamic,
        isGlassAllowed: Boolean = true,
    ) = show(dark, theme, isGlassAllowed) {
        NetworksScreen(state, NOW, false, actions, SystemActions(), onCheck = {}, onChooseTheme = {})
    }

    private fun showCheck(
        state: NetworksUiState,
        check: CheckUiState,
        theme: AppTheme = AppThemes.Dynamic,
        dark: Boolean = false,
    ) = show(dark, theme, tab = 1) {
        CheckScreen(state, check, NOW, object : NetworksActions {}, {}, {}, {}, {}, {})
    }

    @Test fun `tapping a point connects to exactly that BSSID`() {
        var tapped: AccessPoint? = null
        showList(state(), object : NetworksActions {
            override fun onConnect(point: AccessPoint) { tapped = point }
        })
        compose.onNodeWithText("74:24:9f:11:22:33").performClick()
        assertEquals(fresh, tapped)
        shot("list")
    }

    @Test fun `list in dark theme`() {
        showList(state(), dark = true)
        shot("list_dark")
    }

    @Test fun `without Shizuku a tap opens details instead of connecting`() {
        var tapped: AccessPoint? = null
        showList(state().copy(shizuku = ShizukuState.NOT_RUNNING), object : NetworksActions {
            override fun onConnect(point: AccessPoint) { tapped = point }
        })
        shot("list_no_shizuku")
        compose.onNodeWithText("74:24:9f:11:22:33").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Підключитися").assertIsNotEnabled()
        assertEquals(null, tapped)
    }

    @Test fun `wrong point is an error with the actual BSSID`() {
        showList(
            state().copy(
                connect = ConnectState.WrongPoint(
                    ConnectTarget(profile, fresh.bssid), working.bssid,
                ),
                pinned = listOf(profile),
            ),
        )
        compose.onNodeWithText("Замість 74:24:9f:11:22:33 зараз Робочий.").assertExists()
        shot("list_wrong_point")
    }

    @Test fun `point details`() {
        show { PointDetails(PointUi(fresh), canConnect = true, {}, { _, _ -> }) }
        shot("details")
    }

    @Test fun `check of a new router`() {
        val connected = ConnectState.Connected(ConnectTarget(profile, fresh.bssid))
        showCheck(
            state(on = fresh).copy(connect = connected, pinned = listOf(profile)),
            CheckUiState(InternetResult.Online(38), Speed(212.4, 24.6)),
        )
        compose.onNodeWithText("Телефон обрав іншу точку").assertDoesNotExist()
        shot("check")
    }

    @Test fun `check warns when the phone has moved to another router`() {
        val connected = ConnectState.Connected(ConnectTarget(profile, fresh.bssid))
        showCheck(state(on = working).copy(connect = connected), CheckUiState(InternetResult.Offline))
        compose.mainClock.advanceTimeBy(4_000)
        compose.onNodeWithText("Телефон обрав іншу точку").assertExists()
        shot("check_moved")
    }

    @Test fun `glass list still connects by tap`() {
        var tapped: AccessPoint? = null
        showList(state(), object : NetworksActions {
            override fun onConnect(point: AccessPoint) { tapped = point }
        }, theme = AppThemes.Glass)
        shot("glass_list")
        compose.onNodeWithText("74:24:9f:11:22:33").performClick()
        assertEquals(fresh, tapped)
    }

    @Test
    @Config(qualifiers = "w400dp-h560dp-xhdpi")
    fun `glass bar and buttons refract the list under them`() {
        showList(state(), theme = AppThemes.Glass)
        compose.onRoot().performTouchInput { swipeUp(startY = bottom * 0.8f, endY = bottom * 0.3f) }
        shot("glass_list_scrolled")
    }

    @Test
    @Config(qualifiers = "w400dp-h560dp-xhdpi")
    fun `glass finish button floats over the cards`() {
        showCheck(
            state(on = fresh).copy(pinned = listOf(profile)),
            CheckUiState(InternetResult.Online(38)),
            AppThemes.Glass,
        )
        shot("glass_check_small")
    }

    @Test fun `glass list in dark theme`() {
        showList(state(), dark = true, theme = AppThemes.Glass)
        shot("glass_list_dark")
    }

    @Test fun `glass check`() {
        showCheck(
            state(on = fresh).copy(pinned = listOf(profile)),
            CheckUiState(InternetResult.Offline, Speed(212.4, 24.6)),
            AppThemes.Glass,
        )
        shot("glass_check")
    }

    @Test fun `glass is opaque when Android forbids transparency`() {
        showList(state(), theme = AppThemes.Glass, isGlassAllowed = false)
        shot("glass_solid")
    }

    @Test fun `theme sheet explains why glass is opaque`() {
        show(theme = AppThemes.Glass) { ThemeOptions(AppThemes.Glass, {}, isGlassAllowed = false) }
        compose.onNodeWithText("Зараз скло непрозоре", substring = true).assertExists()
    }

    @Test fun `glass sheet with details closes by its button`() {
        showList(state(), theme = AppThemes.Glass)
        compose.onNodeWithContentDescription("Деталі точки Робочий").performClick()
        shot("glass_sheet")
        compose.onNodeWithText("Захист").assertExists()
        compose.onAllNodesWithContentDescription("Закрити").onLast().performClick()
        compose.onNodeWithText("Захист").assertDoesNotExist()
    }

    @Test fun `glass sheet in dark theme`() {
        showList(state(), dark = true, theme = AppThemes.Glass)
        compose.onNodeWithContentDescription("Деталі точки Робочий").performClick()
        shot("glass_sheet_dark")
    }

    @Test fun `glass check in dark theme`() {
        val connected = ConnectState.Connected(ConnectTarget(profile, fresh.bssid))
        showCheck(
            state(on = fresh).copy(connect = connected, pinned = listOf(profile)),
            CheckUiState(InternetResult.Online(38), Speed(212.4, 24.6)),
            AppThemes.Glass,
            dark = true,
        )
        shot("glass_check_dark")
    }

    @Test fun `glass alert asks for a password`() {
        var entered: String? = null
        show(theme = AppThemes.Glass) {
            NetworksScreen(state(), NOW, false, object : NetworksActions {}, SystemActions(), {}, {})
            PassphraseDialog("Сусід", { entered = it }, {})
        }
        compose.onNodeWithText("Продовжити").assertIsNotEnabled()
        compose.onNode(hasSetTextAction()).performTextInput("12345678")
        shot("glass_alert")
        compose.onNodeWithText("Продовжити").performClick()
        assertEquals("12345678", entered)
    }

    @Test fun `drop of glass follows the finger`() {
        showList(state(), theme = AppThemes.Glass)
        compose.onNodeWithText("Точки").performTouchInput {
            down(center)
            repeat(5) { moveBy(Offset(width * 0.1f, 0f)) }
        }
        shot("glass_drop")
        compose.onNodeWithText("Точки").performTouchInput { up() }
    }

    @Test
    @Config(qualifiers = "w400dp-h560dp-xhdpi")
    fun `glass tab bar folds while the list scrolls down`() {
        showList(state(), theme = AppThemes.Glass)
        compose.onRoot().performTouchInput { swipeUp(startY = bottom * 0.6f, endY = bottom * 0.2f) }
        compose.waitForIdle()
        compose.onNodeWithText("Перевірка").assertDoesNotExist()
        shot("glass_folded")
    }

    @Test fun `glass list bounces with its title`() {
        showList(state(), theme = AppThemes.Glass)
        compose.onRoot().performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(0f, 40f)) }
        }
        shot("glass_bounce")
        compose.onRoot().performTouchInput { up() }
    }

    @Test fun `glass tabs switch screens`() {
        var tab by mutableIntStateOf(0)
        compose.setContent {
            WMapTheme(AppThemes.Glass, dark = false, isGlassAllowed = true) {
                LocalDesignKit.current.Root(TABS, tab, { tab = it }, REFRESH) {
                    NetworksScreen(state(), NOW, false, object : NetworksActions {}, SystemActions(), {}, {})
                }
            }
        }
        compose.onNodeWithText("Перевірка").performClick()
        compose.waitForIdle()
        assertEquals(1, tab)
        // The drop itself can be dragged back to the first tab.
        compose.onNodeWithText("Перевірка").performTouchInput {
            swipe(center, center - Offset(width * 1.1f, 0f))
        }
        compose.waitForIdle()
        assertEquals(0, tab)
    }

    @Test fun `picking a theme reports it`() {
        var picked: AppTheme? = null
        show { ThemeOptions(AppThemes.Dynamic, { picked = it }) }
        compose.onNodeWithText("Рідке скло").performClick()
        assertEquals(AppThemes.Glass, picked)
        shot("themes")
    }

    private companion object {
        val REFRESH = IconAction(R.drawable.ic_refresh, "Оновити") {}
        val TABS = listOf(Tab(R.drawable.ic_tab_wifi, "Точки"), Tab(R.drawable.ic_tab_speed, "Перевірка"))
        const val NOW = 1_000_000L
    }
}
