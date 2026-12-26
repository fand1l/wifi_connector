package app.wmap.data

import androidx.room3.Dao
import androidx.room3.Database
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.RoomDatabase
import androidx.room3.Transaction
import androidx.room3.Upsert
import app.wmap.wifi.Bssid
import app.wmap.wifi.Security
import app.wmap.wifi.Ssid
import app.wmap.wifi.connect.WifiProfile
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "known_points")
data class KnownPoint(
    @PrimaryKey val bssid: String,
    val ssidHex: String,
    val security: Security,
    val name: String,
    val isWorking: Boolean,
) {
    val profile: WifiProfile get() = WifiProfile(Ssid(ssidHex), security)
    fun parseBssid(): Bssid? = Bssid.parse(bssid)
}

@Dao
abstract class KnownPointDao {
    @Query("SELECT * FROM known_points")
    abstract fun all(): Flow<List<KnownPoint>>

    /** There is one working router at a time: saving a new one takes the mark off the old. */
    @Transaction
    open suspend fun save(point: KnownPoint) {
        if (point.isWorking) clearWorking()
        upsert(point)
    }

    @Query("DELETE FROM known_points WHERE bssid = :bssid")
    abstract suspend fun delete(bssid: String)

    @Upsert
    protected abstract suspend fun upsert(point: KnownPoint)

    @Query("UPDATE known_points SET isWorking = 0")
    protected abstract suspend fun clearWorking()
}

@Database(entities = [KnownPoint::class], version = 1)
abstract class WMapDatabase : RoomDatabase() {
    abstract fun knownPoints(): KnownPointDao
}
