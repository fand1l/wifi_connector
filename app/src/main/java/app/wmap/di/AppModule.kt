package app.wmap.di

import android.content.Context
import android.os.Build
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import app.wmap.data.KnownPointDao
import app.wmap.data.PinnedProfiles
import app.wmap.data.PinnedProfilesStore
import app.wmap.data.WMapDatabase
import app.wmap.shizuku.ShizukuGate
import app.wmap.wifi.connect.WifiShell
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

@Module
@InstallIn(SingletonComponent::class)
interface AppModule {
    @Binds
    fun wifiShell(gate: ShizukuGate): WifiShell

    @Binds
    fun pinnedProfiles(store: PinnedProfilesStore): PinnedProfiles

    companion object {
        @Provides
        @SdkInt
        fun sdkInt(): Int = Build.VERSION.SDK_INT

        @Provides
        @Singleton
        @ApplicationScope
        fun applicationScope(): CoroutineScope =
            CoroutineScope(SupervisorJob() + Dispatchers.Default)

        @Provides
        @Singleton
        fun preferences(@ApplicationContext context: Context): DataStore<Preferences> =
            PreferenceDataStoreFactory.create(
                corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
                produceFile = { context.preferencesDataStoreFile("settings") },
            )

        @Provides
        @Singleton
        fun database(@ApplicationContext context: Context): WMapDatabase =
            Room.databaseBuilder<WMapDatabase>(context, "wmap.db")
                .setDriver(AndroidSQLiteDriver())
                .build()

        @Provides
        fun knownPoints(database: WMapDatabase): KnownPointDao = database.knownPoints()
    }
}
