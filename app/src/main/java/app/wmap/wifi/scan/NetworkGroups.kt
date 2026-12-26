package app.wmap.wifi.scan

import app.wmap.wifi.Bssid
import app.wmap.wifi.Ssid
import kotlin.math.abs

data class NetworkGroup(val ssid: Ssid, val points: List<AccessPoint>)

/** One group per SSID, strongest first both inside a group and between groups. */
fun List<AccessPoint>.groupBySsid(): List<NetworkGroup> =
    groupBy { it.ssid.takeUnless(Ssid::isHidden) }
        .map { (ssid, points) ->
            NetworkGroup(ssid ?: Ssid(""), points.sortedByDescending { it.rssiDbm })
        }
        .sortedWith(
            compareBy<NetworkGroup> { it.ssid.isHidden }
                .thenByDescending { it.points.first().rssiDbm },
        )

/**
 * A guess, not a fact: radios of one router usually have neighbouring addresses. The first octet is
 * skipped because its "locally administered" bit often differs between those radios.
 */
fun likelySameRouter(a: Bssid, b: Bssid): Boolean {
    if (a == b) return false
    val first = a.octets
    val second = b.octets
    return first.subList(1, 5) == second.subList(1, 5) && abs(first[5] - second[5]) <= 0x0F
}
