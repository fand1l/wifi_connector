package app.wmap.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import app.wmap.wifi.Security
import app.wmap.wifi.Ssid
import app.wmap.wifi.connect.WifiProfile
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class PinnedProfilesStore @Inject constructor(
    private val preferences: DataStore<Preferences>,
) : PinnedProfiles {
    override val profiles: Flow<Set<WifiProfile>> = preferences.data
        .map { stored -> stored[KEY].orEmpty().mapNotNull(::decode).toSet() }
        .distinctUntilChanged()

    override suspend fun add(profile: WifiProfile) {
        preferences.edit { it[KEY] = it[KEY].orEmpty() + encode(profile) }
    }

    override suspend fun remove(profile: WifiProfile) {
        preferences.edit { it[KEY] = it[KEY].orEmpty() - encode(profile) }
    }

    private fun encode(profile: WifiProfile) = "${profile.security.name}:${profile.ssid.hex}"

    private fun decode(value: String): WifiProfile? {
        val security = Security.entries.find { it.name == value.substringBefore(':') }
        return security?.let { WifiProfile(Ssid(value.substringAfter(':')), it) }
    }

    private companion object {
        val KEY = stringSetPreferencesKey("pinned_profiles")
    }
}
