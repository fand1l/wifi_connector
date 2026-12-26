package app.wmap.wifi.scan

import app.wmap.wifi.Bssid
import app.wmap.wifi.Security
import app.wmap.wifi.Ssid

data class AccessPoint(
    val ssid: Ssid,
    val bssid: Bssid,
    val frequencyMhz: Int,
    val rssiDbm: Int,
    val security: Security,
    /** `SystemClock.elapsedRealtime()` at which the radio last heard this point. */
    val seenAtElapsedMs: Long,
) {
    val channel: WifiChannel? get() = WifiChannel.fromFrequency(frequencyMhz)
}
