package app.wmap.ui.networks

import androidx.compose.runtime.Stable
import app.wmap.wifi.connect.WifiProfile
import app.wmap.wifi.scan.AccessPoint

@Stable
interface NetworksActions {
    fun onRefresh() {}
    fun onRequestShizukuPermission() {}
    fun onConnect(point: AccessPoint) {}
    fun onRetry() {}
    fun onDismissConnect() {}
    fun onReturnToWorking() {}
    fun onFinishCheck() {}
    fun onUnpin(profile: WifiProfile) {}
    fun onSavePoint(point: AccessPoint, name: String, isWorking: Boolean) {}
}
