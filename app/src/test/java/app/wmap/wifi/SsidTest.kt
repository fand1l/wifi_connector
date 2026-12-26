package app.wmap.wifi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SsidTest {
    @Test fun `text round-trips through hex`() {
        val ssid = Ssid.ofText("-Кафе 🛰")
        assertEquals("-Кафе 🛰", ssid.text)
        assertEquals(ssid, Ssid.ofWifiInfo("\"-Кафе 🛰\""))
    }

    @Test fun `bytes that are not UTF-8 are shown as hex`() {
        assertEquals("0xcff0", Ssid("cff0").text)
        assertEquals(Ssid("cff0"), Ssid.ofWifiInfo("CFF0"))
    }

    @Test fun `empty and zero-filled names are hidden`() {
        assertTrue(Ssid("").isHidden)
        assertTrue(Ssid("0000").isHidden)
    }

    @Test fun `unknown ssid is not a name`() = assertNull(Ssid.ofWifiInfo("<unknown ssid>"))

    @Test fun `redacted BSSID is rejected`() {
        assertNull(Bssid.parse("02:00:00:00:00:00"))
        assertEquals("aa:bb:cc:dd:ee:ff", Bssid.parse("AA:BB:CC:DD:EE:FF")?.value)
    }
}
