package app.wmap.data

import android.app.Application
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import app.wmap.wifi.Security
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class KnownPointDaoTest {
    @Test fun `only one router is the working one`() = runTest {
        val database = Room.inMemoryDatabaseBuilder<WMapDatabase>(
            ApplicationProvider.getApplicationContext<Application>(),
        ).setDriver(AndroidSQLiteDriver()).build()
        val dao = database.knownPoints()
        val old = KnownPoint("74:24:9f:00:00:01", "61", Security.OPEN, "Старий", true)
        val new = KnownPoint("74:24:9f:00:00:02", "61", Security.OPEN, "Новий", true)

        dao.save(old)
        dao.save(new)

        assertEquals(setOf(old.copy(isWorking = false), new), dao.all().first().toSet())
        database.close()
    }
}
