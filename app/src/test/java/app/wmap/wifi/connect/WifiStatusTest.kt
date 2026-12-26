package app.wmap.wifi.connect

import app.wmap.wifi.Bssid
import app.wmap.wifi.Ssid
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WifiStatusTest {
    private fun output(ssid: String, bssid: String, tail: String = "") =
        "Wifi is enabled\nWifi scanning is always available\n" +
            "==== Primary ClientModeManager instance ====\nWifi is connected to $ssid\n" +
            "WifiInfo: SSID: $ssid, BSSID: $bssid, MAC: 02:15:b2:00:00:00, IP: /192.168.1.5, " +
            "Security type: 0, Supplicant state: COMPLETED, Wi-Fi standard: 11ax, RSSI: -50$tail\n" +
            "successfulTxPackets: 12\n"

    private val real = Bssid.parse("74:24:9f:11:22:33")!!

    @Test fun `connected point is read`() = assertEquals(
        WifiStatus.Connected(Ssid.ofText("STARLINK"), real, hasIp = true),
        WifiStatus.parse(output("\"STARLINK\"", real.value)),
    )

    @Test fun `SSID cannot fake the BSSID`() {
        val status = WifiStatus.parse(output("\"a\", BSSID: 11:11:11:11:11:11\"", real.value))
        assertEquals(real, (status as WifiStatus.Connected).bssid)
    }

    @Test fun `any link of a Wi-Fi 7 connection counts`() {
        val link = Bssid.parse("74:24:9f:11:22:34")!!
        val status = WifiStatus.parse(
            output("\"a\"", real.value, ", AP MLO Affiliated links: [MloLink{5GHz, AP MAC Address: $link}]"),
        ) as WifiStatus.Connected
        assertTrue(status.isOn(real) && status.isOn(link))
    }

    @Test fun `missing address means no IP yet`() {
        val status = WifiStatus.parse(output("\"a\"", real.value).replace("/192.168.1.5", "null"))
        assertEquals(false, (status as WifiStatus.Connected).hasIp)
    }

    @Test fun `other states`() {
        assertEquals(WifiStatus.Disabled, WifiStatus.parse("Wifi is disabled\n"))
        assertEquals(
            WifiStatus.Disconnected,
            WifiStatus.parse("Wifi is enabled\n==== x ====\nWifi is not connected\n"),
        )
        assertNull(WifiStatus.parse("cmd: Can't find service: wifi"))
    }
}
