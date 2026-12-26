package app.wmap.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class ThemeSettings @Inject constructor(private val preferences: DataStore<Preferences>) {
    /** Null until the user picks a theme. */
    val themeId: Flow<String?> = preferences.data.map { it[KEY] }.distinctUntilChanged()

    suspend fun save(id: String) {
        preferences.edit { it[KEY] = id }
    }

    private companion object {
        val KEY = stringPreferencesKey("theme")
    }
}
