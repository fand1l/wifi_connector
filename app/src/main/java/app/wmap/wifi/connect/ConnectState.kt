package app.wmap.wifi.connect

import app.wmap.wifi.Bssid

data class ConnectTarget(
    val profile: WifiProfile,
    val bssid: Bssid,
    val passphrase: String? = null,
    /** Ends the check: release pinned profiles once connected. Set for the user's own router. */
    val unpinWhenConnected: Boolean = false,
) {
    // Keeps the passphrase out of logs and crash reports.
    override fun toString() = "ConnectTarget($profile, $bssid)"
}

sealed interface ConnectState {
    data object Idle : ConnectState

    sealed interface WithTarget : ConnectState {
        val target: ConnectTarget
    }

    data class Connecting(override val target: ConnectTarget, val step: Step) : WithTarget
    data class Connected(override val target: ConnectTarget) : WithTarget

    /** Wi-Fi is up, but on [actual] rather than on the chosen point. */
    data class WrongPoint(override val target: ConnectTarget, val actual: Bssid?) : WithTarget
    data class TimedOut(override val target: ConnectTarget) : WithTarget
    data class Failed(override val target: ConnectTarget, val reason: Reason) : WithTarget

    enum class Step { LEAVING_CURRENT, CONNECTING, RESTARTING_WIFI }

    sealed interface Reason {
        data object ShellUnavailable : Reason
        data object NotSupportedByPhone : Reason
        data class Rejected(val message: String) : Reason
    }
}
