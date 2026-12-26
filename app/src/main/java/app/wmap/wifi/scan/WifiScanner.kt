package app.wmap.wifi.scan

import android.annotation.SuppressLint
import android.content.Context
import android.net.wifi.WifiManager
import app.wmap.wifi.Bssid
import app.wmap.wifi.Security
import app.wmap.wifi.Ssid
import app.wmap.wifi.connect.ShellUnavailableException
import app.wmap.wifi.connect.WifiCommands
import app.wmap.wifi.connect.WifiShell
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

class WifiScanner @Inject constructor(
    @ApplicationContext context: Context,
    private val shell: WifiShell,
) {
    private val wifi = context.getSystemService(WifiManager::class.java)

    /** Emits the cached results at once and then after every scan, whoever requested it. */
    val results: Flow<List<AccessPoint>> = callbackFlow {
        val callback = object : WifiManager.ScanResultsCallback() {
            override fun onScanResultsAvailable() {
                trySend(readResults())
            }
        }
        trySend(readResults())
        wifi.registerScanResultsCallback(Runnable::run, callback)
        awaitClose { wifi.unregisterScanResultsCallback(callback) }
    }.conflate()

    /**
     * Prefers the shell, which Android exempts from the limit of four scans in two minutes.
     * @return false when the request was refused, most likely by that limit.
     */
    suspend fun requestScan(useShell: Boolean): Boolean {
        if (useShell) {
            try {
                if (!shell.run(WifiCommands.START_SCAN).isRejected) return true
            } catch (_: ShellUnavailableException) {
                // Fall through to the ordinary request.
            }
        }
        @Suppress("DEPRECATION")
        return wifi.startScan()
    }

    @SuppressLint("MissingPermission")
    private fun readResults(): List<AccessPoint> = try {
        wifi.scanResults.mapNotNull { result ->
            AccessPoint(
                ssid = Ssid.ofBytes(result.wifiSsid?.bytes ?: ByteArray(0)),
                bssid = Bssid.parse(result.BSSID) ?: return@mapNotNull null,
                frequencyMhz = result.frequency,
                rssiDbm = result.level,
                security = Security.fromCapabilities(result.capabilities.orEmpty()),
                seenAtElapsedMs = result.timestamp / 1000,
            )
        }
    } catch (_: SecurityException) {
        emptyList()
    }
}
