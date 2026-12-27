package app.wmap.ui.kit.glass

import android.app.Application
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import app.wmap.R
import app.wmap.ui.kit.IconAction
import app.wmap.ui.kit.LocalDesignKit
import app.wmap.ui.kit.Tab
import app.wmap.ui.theme.AppThemes
import app.wmap.ui.theme.WMapTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = Application::class, qualifiers = "w400dp-h560dp-xhdpi")
class LiquidMotionTest {
    @get:Rule val compose = createComposeRule()

    private fun showLens(motion: LensMotion): LiquidLens {
        lateinit var lens: LiquidLens
        compose.setContent { lens = rememberLiquidLens(0f, motion) }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        return lens
    }

    private fun advance(ms: Long) = compose.mainClock.advanceTimeBy(ms)

    @Test fun `a quick tap still raises the drop`() {
        val lens = showLens(LensMotion.Switch)
        compose.runOnUiThread { lens.press() }
        advance(16)
        compose.runOnUiThread { lens.release(1f) }
        advance(170)
        assertTrue("lift ${lens.lift}", lens.lift > 0.9f)
        assertTrue("value ${lens.value}", lens.value > 0.7f)
        advance(1_500)
        assertEquals(0f, lens.lift, 0f)
        assertEquals(1f, lens.value, 0f)
    }

    @Test fun `the drop of tabs stays risen until it arrives`() {
        val lens = showLens(LensMotion.Tabs)
        compose.runOnUiThread { lens.release(3f) }
        var highestAway = 0f
        repeat(120) {
            advance(16)
            if (3f - lens.value > 0.5f) highestAway = maxOf(highestAway, lens.lift)
        }
        assertTrue("lift $highestAway", highestAway > 0.5f)
        assertEquals(0f, lens.lift, 0f)
        assertEquals(3f, lens.value, 0f)
    }

    @Test fun `resistance never passes its limit`() {
        assertEquals(0f, rubberBand(0f, 50f), 0f)
        assertEquals(-5f, rubberBand(-10f, 10f), 0f)
        assertTrue(rubberBand(100_000f, 50f) < 50f)
    }

    @Test fun `content pulled past its edge comes back`() {
        val bounce = Bounce()
        compose.setContent {
            CompositionLocalProvider(LocalOverscrollFactory provides BounceFactory(bounce)) { Rows() }
        }
        compose.onRoot().performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(0f, 30f)) }
        }
        assertTrue("offset ${bounce.offset}", bounce.offset in 60f..200f)
        compose.onRoot().performTouchInput { up() }
        compose.waitForIdle()
        assertEquals(0f, bounce.offset, 0f)
    }

    @Test fun `frames of a tap on another tab`() {
        showRoot()
        compose.onNodeWithText("Перевірка").performTouchInput { down(center); up() }
        frames("motion_tab", 48, 6)
    }

    @Test fun `frames of folding`() {
        showRoot()
        compose.onRoot().performTouchInput {
            down(center)
            repeat(8) { moveBy(Offset(0f, -20f)) }
        }
        frames("motion_fold", 48, 6)
    }

    @Test fun `frames of a switch`() {
        compose.setContent {
            WMapTheme(AppThemes.Glass, dark = false, isGlassAllowed = true) {
                LocalDesignKit.current.Root(TABS, 0, {}, REFRESH) {
                    LocalDesignKit.current.SwitchRow("Перемикач", "", true, {})
                }
            }
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Перемикач").performTouchInput {
            down(center)
            repeat(4) { moveBy(Offset(-10f, 0f)) }
        }
        frames("motion_switch", 48, 6)
    }

    private fun showRoot() {
        compose.setContent {
            WMapTheme(AppThemes.Glass, dark = false, isGlassAllowed = true) {
                LocalDesignKit.current.Root(TABS, 0, {}, REFRESH) { Rows() }
            }
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
    }

    @Composable
    private fun Rows() = LazyColumn(Modifier.fillMaxSize()) {
        items(40) { Text("Рядок $it", Modifier.height(48.dp)) }
    }

    private fun frames(name: String, everyMs: Long, count: Int) = repeat(count) { index ->
        advance(everyMs)
        compose.onRoot().captureRoboImage("build/screenshots/${name}_$index.png")
    }

    private companion object {
        val TABS = listOf(Tab(R.drawable.ic_tab_wifi, "Точки"), Tab(R.drawable.ic_tab_speed, "Перевірка"))
        val REFRESH = IconAction(R.drawable.ic_refresh, "Сканувати") {}
    }
}
