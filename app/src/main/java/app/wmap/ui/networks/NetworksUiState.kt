package app.wmap.ui.networks

import android.net.Network
import app.wmap.data.KnownPoint
import app.wmap.shizuku.ShizukuState
import app.wmap.wifi.connect.ConnectState
import app.wmap.wifi.connect.ConnectTarget
import app.wmap.wifi.connect.WifiProfile
import app.wmap.wifi.scan.ScanConditions
import app.wmap.wifi.scan.WifiConnection

data class NetworksUiState(
    val conditions: ScanConditions = ScanConditions(
        hasLocationPermission = true, isLocationOn = true, isWifiOn = true,
    ),
    val shizuku: ShizukuState = ShizukuState.READY,
    val list: PointListUi = PointListUi(),
    val lastSeenAtElapsedMs: Long? = null,
    val connect: ConnectState = ConnectState.Idle,
    val pinned: List<WifiProfile> = emptyList(),
    val working: KnownPoint? = null,
    val connection: WifiConnection? = null,
    val local: LocalUiState = LocalUiState(),
) {
    val network: Network? get() = connection?.network
    val canConnect: Boolean get() = shizuku == ShizukuState.READY

    /** The phone left the point it had been connected to, e.g. roamed to a router of the same name. */
    val hasMovedAway: Boolean
        get() = connect is ConnectState.Connected && connection?.isOn(connect.target.bssid) == false
    val isConnecting: Boolean get() = connect is ConnectState.Connecting
}

/** The part of the state that belongs to the screen rather than to the phone. */
data class LocalUiState(
    val isScanning: Boolean = false,
    val wasScanRefused: Boolean = false,
    val passphraseRequest: PassphraseRequest? = null,
)

sealed interface PassphraseRequest {
    val profile: WifiProfile

    data class Connect(val target: ConnectTarget) : PassphraseRequest {
        override val profile get() = target.profile
    }

    data class Unpin(override val profile: WifiProfile) : PassphraseRequest
}

sealed interface NetworksEffect {
    data object OpenCheck : NetworksEffect
    data object CloseCheck : NetworksEffect
    data object ProfileReleased : NetworksEffect
    data class ReleaseFailed(val reason: ConnectState.Reason) : NetworksEffect
}
