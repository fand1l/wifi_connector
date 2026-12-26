package app.wmap.ui.networks

import app.wmap.data.KnownPoint
import app.wmap.wifi.Bssid
import app.wmap.wifi.Security
import app.wmap.wifi.Ssid
import app.wmap.wifi.scan.AccessPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PointListTest {
    private val ssid = Ssid.ofText("STARLINK")
    private fun point(bssid: String, rssi: Int) =
        AccessPoint(ssid, Bssid.parse(bssid)!!, 5180, rssi, Security.OPEN, 0)

    @Test fun `second radio of the named router refers to it by name`() {
        val known = KnownPoint("74:24:9f:00:00:01", ssid.hex, Security.OPEN, "Робочий", true)
        val list = buildPointList(
            listOf(
                point("74:24:9f:00:00:01", -40),
                point("76:24:9f:00:00:02", -45),
                point("74:24:9f:11:22:33", -50),
            ),
            connection = null,
            known = listOf(known),
        )

        val (named, twin, other) = list.groups.single().points
        assertEquals("Робочий", named.name)
        assertTrue(named.isWorking)
        assertNull(named.sameRouterAs)
        assertEquals("«Робочий»", twin.sameRouterAs)
        assertNull(other.sameRouterAs)
    }
}
