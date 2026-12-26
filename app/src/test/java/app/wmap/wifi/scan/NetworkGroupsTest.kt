package app.wmap.wifi.scan

import app.wmap.wifi.Bssid
import app.wmap.wifi.Security
import app.wmap.wifi.Ssid
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkGroupsTest {
    private fun mac(value: String) = Bssid.parse(value)!!
    private fun point(ssid: String, bssid: String, rssi: Int) =
        AccessPoint(Ssid.ofText(ssid), mac(bssid), 2412, rssi, Security.OPEN, 0)

    @Test fun `same SSID stays as separate points, strongest first`() {
        val groups = listOf(
            point("Home", "00:00:00:00:01:01", -70),
            point("STARLINK", "74:24:9f:00:00:01", -80),
            point("STARLINK", "74:24:9f:11:22:33", -40),
            point("", "00:00:00:00:02:01", -20),
        ).groupBySsid()

        assertEquals(listOf("STARLINK", "Home", ""), groups.map { it.ssid.text })
        assertEquals(listOf(-40, -80), groups.first().points.map { it.rssiDbm })
    }

    @Test fun `neighbouring addresses look like one router`() {
        assertTrue(likelySameRouter(mac("74:24:9f:11:22:33"), mac("74:24:9f:11:22:34")))
        assertTrue(likelySameRouter(mac("74:24:9f:11:22:33"), mac("76:24:9f:11:22:35")))
    }

    @Test fun `different routers and the point itself do not`() {
        assertFalse(likelySameRouter(mac("74:24:9f:11:22:33"), mac("74:24:9f:11:99:33")))
        assertFalse(likelySameRouter(mac("74:24:9f:11:22:33"), mac("74:24:9f:11:22:f3")))
        assertFalse(likelySameRouter(mac("74:24:9f:11:22:33"), mac("74:24:9f:11:22:33")))
    }
}
