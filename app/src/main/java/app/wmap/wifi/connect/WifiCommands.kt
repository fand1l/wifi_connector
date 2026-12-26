package app.wmap.wifi.connect

import app.wmap.wifi.Bssid
import app.wmap.wifi.Security
import app.wmap.wifi.Ssid

/** A saved network as Android tells them apart: by name and security, never by BSSID. */
data class WifiProfile(val ssid: Ssid, val security: Security)

/**
 * Arguments of `cmd wifi`, one list element per argument. They are never joined into a shell line:
 * the SSID belongs to someone else's router and must not be interpreted.
 */
object WifiCommands {
    val STATUS = listOf("status")
    val START_SCAN = listOf("start-scan")
    val HELP = listOf("help")

    fun setWifiEnabled(enabled: Boolean) =
        listOf("set-wifi-enabled", if (enabled) "enabled" else "disabled")

    fun connect(profile: WifiProfile, passphrase: String?, bssid: Bssid) =
        listOf("connect-network") + network(profile, passphrase) + listOf("-b", bssid.value)

    /** Saves the profile pinned to [bssid] without starting a connection. */
    fun pin(profile: WifiProfile, passphrase: String?, bssid: Bssid) =
        listOf("add-network") + network(profile, passphrase) + listOf("-b", bssid.value)

    /**
     * Saves the profile with no BSSID and with auto-join back on. Android 13 ignores a missing `-b`
     * and keeps the old BSSID, so there it has to be reset explicitly.
     */
    fun unpin(profile: WifiProfile, passphrase: String?, sdk: Int) =
        listOf("add-network") + network(profile, passphrase) +
            if (sdk < 34) listOf("-b", "any") else emptyList()

    private fun network(profile: WifiProfile, passphrase: String?): List<String> = buildList {
        add(profile.ssid.hex)
        add(
            when (profile.security) {
                Security.OPEN -> "open"
                Security.OWE -> "owe"
                Security.WPA2 -> "wpa2"
                Security.WPA3 -> "wpa3"
                Security.UNSUPPORTED -> error("Unsupported security")
            },
        )
        if (profile.security.needsPassphrase) add(requireNotNull(passphrase))
        add("-x")
    }
}

/** Whether `cmd wifi help` on this phone still lists the options [WifiCommands] relies on. */
fun supportsPinnedConnect(help: String): Boolean =
    listOf("connect-network", "add-network").all { command ->
        val usage = help.lineSequence().find { it.trimStart().startsWith("$command ") }
        usage != null && "[-x]" in usage && "[-b " in usage
    }
