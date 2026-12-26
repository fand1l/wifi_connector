package app.wmap.wifi.connect

import app.wmap.wifi.Bssid
import app.wmap.wifi.Security
import app.wmap.wifi.Ssid
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WifiConnectorTest {
    private val working = "74:24:9f:00:00:01"
    private val fresh = "74:24:9f:11:22:33"
    private val profile = WifiProfile(Ssid.ofText("STARLINK"), Security.OPEN)
    private val saved get() = phone.profiles.getValue(profile.ssid.hex)

    private var phone = FakePhone()
    private val pinned = FakePinnedProfiles()

    private fun target(bssid: String, unpin: Boolean = false) =
        ConnectTarget(profile, Bssid.parse(bssid)!!, unpinWhenConnected = unpin)

    private fun TestScope.connector(sdk: Int = 37) = WifiConnector(phone, pinned, this, sdk)

    private fun TestScope.connect(connector: WifiConnector, target: ConnectTarget): ConnectState {
        connector.connect(target)
        advanceUntilIdle()
        return connector.state.value
    }

    @Test fun `switches between two routers that share one saved profile`() = runTest {
        phone.joinSaved("STARLINK", working)
        phone.reachable += fresh

        assertEquals(ConnectState.Connected(target(fresh)), connect(connector(), target(fresh)))
        assertEquals(fresh, phone.current?.second)
        assertFalse("Wi-Fi was restarted", phone.log.any { it[0] == "set-wifi-enabled" })
        assertEquals(setOf(profile), pinned.profiles.value)
    }

    @Test fun `returning to the working router releases the profile`() = runTest {
        phone.joinSaved("STARLINK", working)
        phone.reachable += fresh
        val connector = connector()
        connect(connector, target(fresh))
        assertEquals(fresh, saved.bssid)

        connect(connector, target(working, unpin = true))

        assertEquals(working, phone.current?.second)
        assertNull(saved.bssid)
        assertTrue(saved.autoJoin)
        assertEquals(emptySet<WifiProfile>(), pinned.profiles.value)
    }

    @Test fun `restarts Wi-Fi when the connection cannot be dropped`() = runTest {
        phone.joinSaved("STARLINK", working)
        phone.reachable += fresh
        phone.canDisconnect = false

        connect(connector(), target(fresh))

        assertEquals(fresh, phone.current?.second)
        assertTrue(phone.enabled)
    }

    @Test fun `reports the wrong point instead of success`() = runTest {
        phone.reachable += listOf(working, fresh)
        phone.forcedBssid = working

        val state = connect(connector(), target(fresh))

        assertEquals(ConnectState.WrongPoint(target(fresh), Bssid.parse(working)), state)
        assertEquals("still has to be released", setOf(profile), pinned.profiles.value)
    }

    @Test fun `unreachable point times out`() = runTest {
        assertEquals(ConnectState.TimedOut(target(fresh)), connect(connector(), target(fresh)))
    }

    @Test fun `turns Wi-Fi on first`() = runTest {
        phone.enabled = false
        phone.reachable += fresh
        assertEquals(ConnectState.Connected(target(fresh)), connect(connector(), target(fresh)))
    }

    @Test fun `does not touch the profile when already on the point`() = runTest {
        phone.joinSaved("STARLINK", working)
        assertEquals(
            ConnectState.Connected(target(working, unpin = true)),
            connect(connector(), target(working, unpin = true)),
        )
        assertEquals(setOf("help", "status"), phone.log.map { it[0] }.toSet())
    }

    @Test fun `exception text counts as failure despite exit code zero`() = runTest {
        phone.rejection = "java.lang.SecurityException: Uid 2000 does not have access"
        val state = connect(connector(), target(fresh))
        assertTrue((state as ConnectState.Failed).reason is ConnectState.Reason.Rejected)
        assertTrue(connector().unpin(profile, null) is ConnectState.Reason.Rejected)
        assertEquals("a failed release must stay recorded", setOf(profile), pinned.profiles.value)
    }

    @Test fun `lost shell is reported`() = runTest {
        phone.isDead = true
        assertEquals(
            ConnectState.Failed(target(fresh), ConnectState.Reason.ShellUnavailable),
            connect(connector(), target(fresh)),
        )
    }

    @Test fun `dismissing while Wi-Fi restarts leaves it on`() = runTest {
        phone.joinSaved("STARLINK", working)
        phone.canDisconnect = false
        val connector = connector()
        connector.connect(target(fresh))
        advanceTimeBy(1)
        connector.dismiss()
        advanceUntilIdle()

        assertEquals(ConnectState.Idle, connector.state.value)
        assertTrue(phone.enabled)
    }

    @Test fun `profile is released on Android 13 too`() = runTest {
        phone = FakePhone(sdk = 33)
        phone.joinSaved("STARLINK", working)
        phone.reachable += fresh
        val connector = connector(sdk = 33)
        connect(connector, target(fresh))
        assertNull(connector.unpin(profile, null))
        assertEquals("any", saved.bssid)
    }
}
