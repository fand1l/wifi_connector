package app.wmap.wifi.connect

import app.wmap.wifi.Bssid
import app.wmap.wifi.Security
import app.wmap.wifi.Ssid
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WifiCommandsTest {
    private val bssid = Bssid.parse("74:24:9f:11:22:33")!!
    private val open = WifiProfile(Ssid.ofText("STARLINK"), Security.OPEN)

    @Test fun `open network is connected by hex name and BSSID`() = assertEquals(
        listOf("connect-network", "535441524c494e4b", "open", "-x", "-b", "74:24:9f:11:22:33"),
        WifiCommands.connect(open, null, bssid),
    )

    @Test fun `passphrase stays one argument`() = assertEquals(
        listOf("connect-network", "61", "wpa3", "-b $(reboot) \"x", "-x", "-b", bssid.value),
        WifiCommands.connect(
            WifiProfile(Ssid.ofText("a"), Security.WPA3), "-b $(reboot) \"x", bssid,
        ),
    )

    @Test fun `hostile SSID never reaches the arguments as text`() {
        val args = WifiCommands.connect(open.copy(ssid = Ssid.ofText("-d; reboot")), null, bssid)
        assertTrue(args[1].all { it in "0123456789abcdef" })
    }

    @Test fun `unpin omits the BSSID, or resets it on Android 13`() {
        val base = listOf("add-network", "535441524c494e4b", "open", "-x")
        assertEquals(base, WifiCommands.unpin(open, null, sdk = 34))
        assertEquals(base + listOf("-b", "any"), WifiCommands.unpin(open, null, sdk = 33))
    }

    @Test fun `help of Android 17 is recognised`() {
        val options = "[<passphrase>] [-x] [-m] [-d] [-b <bssid>] [-r auto|none]"
        val help = "Wi-Fi (wifi) commands:\n  help\n" +
            "  connect-network <ssid> open|owe|wpa2|wpa3|wep $options\n    Connect to a network\n" +
            "  add-network <ssid> open|owe|wpa2|wpa3|wep $options\n    Add/update saved network\n"
        assertTrue(supportsPinnedConnect(help))
        assertFalse(supportsPinnedConnect(help.replace("[-b <bssid>] ", "")))
        assertFalse(supportsPinnedConnect("cmd: Can't find service: wifi"))
    }
}
