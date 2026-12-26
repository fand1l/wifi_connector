package app.wmap.wifi.connect

import app.wmap.wifi.Bssid
import app.wmap.wifi.Ssid

sealed interface WifiStatus {
    data object Disabled : WifiStatus
    data object Disconnected : WifiStatus
    data class Connected(
        val ssid: Ssid?,
        val bssid: Bssid?,
        val hasIp: Boolean,
        /** With Wi-Fi 7 one connection uses several radios, each with its own BSSID. */
        val linkBssids: Set<Bssid> = emptySet(),
    ) : WifiStatus {
        fun isOn(target: Bssid) = bssid == target || target in linkBssids
    }

    companion object {
        // The SSID is printed first and may itself contain ", BSSID: ...", hence the greedy match.
        private val info = Regex(
            """WifiInfo: SSID: (.*), BSSID: (\S+), MAC: \S+, IP: ([^,]*),(.*)""",
            RegexOption.DOT_MATCHES_ALL,
        )
        private val linkBssid = Regex("AP MAC Address: ([0-9a-fA-F:]{17})")

        /** Parses the output of `cmd wifi status`; null when it is not recognisable. */
        fun parse(output: String): WifiStatus? {
            if ("Wifi is disabled" in output) return Disabled
            info.find(output)?.let { match ->
                val (ssid, bssid, ip, rest) = match.destructured
                return Connected(
                    ssid = Ssid.ofWifiInfo(ssid),
                    bssid = Bssid.parse(bssid),
                    hasIp = ip.isNotBlank() && ip != "null",
                    linkBssids = linkBssid.findAll(rest)
                        .mapNotNull { Bssid.parse(it.groupValues[1]) }.toSet(),
                )
            }
            return if ("Wifi is not connected" in output || "Wifi is enabled" in output) {
                Disconnected
            } else {
                null
            }
        }
    }
}
