package app.wmap.wifi.scan

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.wifi.WifiManager
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/** What Android demands before it hands out scan results. */
data class ScanConditions(
    val hasLocationPermission: Boolean,
    val isLocationOn: Boolean,
    val isWifiOn: Boolean,
) {
    val canReadResults: Boolean get() = hasLocationPermission && isLocationOn
}

class ScanConditionsSource @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val wifi = context.getSystemService(WifiManager::class.java)
    private val location = context.getSystemService(LocationManager::class.java)

    /** Follows the system toggles; a permission change has no broadcast, so re-[read] on resume. */
    val changes: Flow<ScanConditions> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                trySend(read())
            }
        }
        val filter = IntentFilter(LocationManager.MODE_CHANGED_ACTION).apply {
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
        }
        ContextCompat.registerReceiver(
            context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        trySend(read())
        awaitClose { context.unregisterReceiver(receiver) }
    }

    fun read() = ScanConditions(
        hasLocationPermission = context.checkSelfPermission(
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED,
        isLocationOn = location.isLocationEnabled,
        isWifiOn = wifi.isWifiEnabled,
    )
}
