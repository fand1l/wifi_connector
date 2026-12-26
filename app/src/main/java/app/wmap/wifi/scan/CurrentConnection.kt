package app.wmap.wifi.scan

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiInfo
import android.os.SystemClock
import app.wmap.wifi.Bssid
import app.wmap.wifi.Security
import app.wmap.wifi.Ssid
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged

data class WifiConnection(
    val network: Network,
    val point: AccessPoint,
    val linkBssids: Set<Bssid>,
) {
    fun isOn(bssid: Bssid) = point.bssid == bssid || bssid in linkBssids
}

class CurrentConnection @Inject constructor(@ApplicationContext context: Context) {
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)

    /** Null while disconnected, and also while location access is missing. */
    val connection: Flow<WifiConnection?> = callbackFlow {
        val callback = object : ConnectivityManager.NetworkCallback(FLAG_INCLUDE_LOCATION_INFO) {
            private var current: Network? = null

            override fun onCapabilitiesChanged(
                network: Network,
                capabilities: NetworkCapabilities,
            ) {
                val info = capabilities.transportInfo as? WifiInfo ?: return
                current = network
                trySend(info.toConnection(network))
            }

            override fun onLost(network: Network) {
                // While switching, the new network can appear before the old one is gone.
                if (network == current) trySend(null)
            }
        }
        trySend(null)
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .build()
        connectivity.registerNetworkCallback(request, callback)
        awaitClose { connectivity.unregisterNetworkCallback(callback) }
    }.conflate().distinctUntilChanged()

    private fun WifiInfo.toConnection(network: Network): WifiConnection? {
        @Suppress("DEPRECATION")
        val name = Ssid.ofWifiInfo(ssid) ?: return null
        return WifiConnection(
            network = network,
            point = AccessPoint(
                ssid = name,
                bssid = Bssid.parse(bssid) ?: return null,
                frequencyMhz = frequency,
                rssiDbm = rssi,
                security = when (currentSecurityType) {
                    WifiInfo.SECURITY_TYPE_OPEN -> Security.OPEN
                    WifiInfo.SECURITY_TYPE_OWE -> Security.OWE
                    WifiInfo.SECURITY_TYPE_PSK -> Security.WPA2
                    WifiInfo.SECURITY_TYPE_SAE -> Security.WPA3
                    else -> Security.UNSUPPORTED
                },
                seenAtElapsedMs = SystemClock.elapsedRealtime(),
            ),
            linkBssids = affiliatedMloLinks
                .mapNotNull { Bssid.parse(it.apMacAddress?.toString()) }.toSet(),
        )
    }
}
