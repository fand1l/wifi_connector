package app.wmap

import android.Manifest
import android.app.Application
import android.location.LocationManager
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** The real graph on a phone without Shizuku. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w400dp-h880dp")
class MainActivityTest {
    @get:Rule val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Test fun `asks for the location permission first`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.waitUntilExactlyOneExists(hasText("Потрібна точна геолокація"), 10_000)
            compose.waitUntilExactlyOneExists(hasText("Shizuku не встановлено"), 10_000)
        }
    }

    @Test fun `glass theme is picked from the bar and remembered`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.waitUntilExactlyOneExists(hasContentDescription("Тема"), 10_000)
            compose.onNodeWithContentDescription("Тема").performClick()
            compose.waitUntilExactlyOneExists(hasText("Рідке скло"), 10_000)
            compose.onNodeWithText("Рідке скло").performClick()
            compose.waitUntilExactlyOneExists(hasText("Рідке скло") and isSelected(), 10_000)
        }
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.waitUntilExactlyOneExists(hasContentDescription("Тема"), 10_000)
            compose.onNodeWithContentDescription("Тема").performClick()
            compose.waitUntilExactlyOneExists(hasText("Рідке скло") and isSelected(), 10_000)
        }
    }

    @Test fun `lists scan results once access is granted`() {
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
        shadowOf(app.getSystemService(LocationManager::class.java)).setLocationEnabled(true)
        @Suppress("DEPRECATION")
        val result = ScanResult().apply {
            BSSID = "74:24:9f:11:22:33"
            SSID = "STARLINK"
            capabilities = "[ESS]"
            frequency = 5180
            level = -50
        }
        shadowOf(app.getSystemService(WifiManager::class.java)).setScanResults(listOf(result))

        ActivityScenario.launch(MainActivity::class.java).use {
            compose.waitUntilExactlyOneExists(hasText("74:24:9f:11:22:33"), 10_000)
        }
    }
}
