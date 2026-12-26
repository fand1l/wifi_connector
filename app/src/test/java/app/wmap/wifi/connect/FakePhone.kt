package app.wmap.wifi.connect

import app.wmap.data.PinnedProfiles
import app.wmap.wifi.Ssid
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** `cmd wifi` as the AOSP sources of Android 13-17 implement it, for one saved open network. */
class FakePhone(private val sdk: Int = 37) : WifiShell {
    data class Profile(var bssid: String? = null, var autoJoin: Boolean = true)

    val profiles = mutableMapOf<String, Profile>()
    val reachable = mutableSetOf<String>()
    val log = mutableListOf<List<String>>()

    var enabled = true
    var canDisconnect = true
    var isDead = false
    var rejection: String? = null

    /** The point the radio picks no matter what was asked, as a roaming firmware might. */
    var forcedBssid: String? = null
    var current: Pair<String, String>? = null
        private set

    fun joinSaved(ssid: String, bssid: String) {
        profiles[Ssid.ofText(ssid).hex] = Profile()
        reachable += bssid
        current = Ssid.ofText(ssid).hex to bssid
    }

    override suspend fun run(args: List<String>): ShellOutput {
        if (isDead) throw ShellUnavailableException()
        log += args
        val text = when (args[0]) {
            "help" -> "  connect-network <ssid> [-x] [-b <bssid>]\n  add-network <ssid> [-x] [-b <bssid>]"
            "status" -> status()
            "set-wifi-enabled" -> {
                enabled = args[1] == "enabled"
                if (!enabled) current = null
                ""
            }
            "add-network" -> rejection ?: "".also { save(args) }
            "connect-network" -> rejection ?: "".also { connect(args) }
            else -> error("Unexpected $args")
        }
        return ShellOutput(0, text)
    }

    override suspend fun disconnect(): Boolean {
        if (isDead) throw ShellUnavailableException()
        if (canDisconnect) current = null
        return canDisconnect
    }

    private fun save(args: List<String>) {
        val profile = profiles.getOrPut(args[1]) { Profile() }
        val bssid = args.indexOf("-b").takeIf { it >= 0 }?.let { args[it + 1] }
        if (bssid != null || sdk >= 34) profile.bssid = bssid
        profile.autoJoin = "-d" !in args
    }

    private fun connect(args: List<String>) {
        save(args)
        if (!enabled || current?.first == args[1]) return
        val wanted = forcedBssid ?: profiles.getValue(args[1]).bssid
        current = wanted?.takeIf { it in reachable }?.let { args[1] to it }
    }

    private fun status(): String {
        if (!enabled) return "Wifi is disabled"
        val (ssid, bssid) = current ?: return "Wifi is enabled\nWifi is not connected"
        return "Wifi is enabled\nWifiInfo: SSID: \"${Ssid(ssid).text}\", BSSID: $bssid, " +
            "MAC: 02:15:b2:00:00:00, IP: /192.168.1.5, Security type: 0"
    }
}

class FakePinnedProfiles : PinnedProfiles {
    override val profiles = MutableStateFlow(emptySet<WifiProfile>())
    override suspend fun add(profile: WifiProfile) = profiles.update { it + profile }
    override suspend fun remove(profile: WifiProfile) = profiles.update { it - profile }
}
