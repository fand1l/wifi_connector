package app.wmap.data

import app.wmap.wifi.connect.WifiProfile
import kotlinx.coroutines.flow.Flow

/** Saved networks this app has tied to a single BSSID and has not released yet. */
interface PinnedProfiles {
    val profiles: Flow<Set<WifiProfile>>
    suspend fun add(profile: WifiProfile)
    suspend fun remove(profile: WifiProfile)
}
