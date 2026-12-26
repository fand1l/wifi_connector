package app.wmap.wifi.connect

import app.wmap.data.PinnedProfiles
import app.wmap.di.ApplicationScope
import app.wmap.di.SdkInt
import app.wmap.wifi.connect.ConnectState.Reason
import app.wmap.wifi.connect.ConnectState.Step
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Connects to one exact BSSID and releases the saved profile afterwards.
 *
 * Android keeps one profile per name and security, so all open `STARLINK` routers share it. That has
 * two consequences checked against the Wi-Fi module sources of Android 13-17:
 *  - `connect-network -b` stores the BSSID in the profile, which has to be undone with [unpin];
 *  - while the phone is on that profile already, `connect-network` with another BSSID does nothing
 *    ("already connecting/connected"), so the current connection must be dropped first.
 */
@Singleton
class WifiConnector @Inject constructor(
    private val shell: WifiShell,
    private val pinned: PinnedProfiles,
    @param:ApplicationScope private val scope: CoroutineScope,
    @param:SdkInt private val sdk: Int,
) {
    private val _state = MutableStateFlow<ConnectState>(ConnectState.Idle)
    val state: StateFlow<ConnectState> = _state.asStateFlow()

    private var job: Job? = null
    private var isSupported: Boolean? = null

    fun connect(target: ConnectTarget) = replaceJob {
        _state.value = ConnectState.Connecting(target, Step.CONNECTING)
        _state.value = try {
            attempt(target)
        } catch (_: ShellUnavailableException) {
            ConnectState.Failed(target, Reason.ShellUnavailable)
        }
    }

    /** Stops waiting for the current attempt, if any, and forgets its result. */
    fun dismiss() = replaceJob { _state.value = ConnectState.Idle }

    private fun replaceJob(block: suspend () -> Unit) {
        val previous = job
        job = scope.launch {
            previous?.cancelAndJoin()
            block()
        }
    }

    /**
     * Clears the BSSID from the saved profile and turns auto-join back on.
     * @return null on success.
     */
    suspend fun unpin(profile: WifiProfile, passphrase: String?): Reason? = try {
        val output = shell.run(WifiCommands.unpin(profile, passphrase, sdk))
        if (output.isRejected) {
            Reason.Rejected(output.text)
        } else {
            pinned.remove(profile)
            null
        }
    } catch (_: ShellUnavailableException) {
        Reason.ShellUnavailable
    }

    private suspend fun attempt(target: ConnectTarget): ConnectState {
        if (!isSupported()) return ConnectState.Failed(target, Reason.NotSupportedByPhone)

        val before = status()
        if (before is WifiStatus.Connected && before.isOn(target.bssid)) return onConnected(target)

        // Recorded before the first command, so that a crash in between cannot lose it.
        pinned.add(target.profile)

        var restarted = false
        when (before) {
            WifiStatus.Disabled -> setWifiEnabled(true)
            is WifiStatus.Connected -> if (before.ssid == target.profile.ssid) {
                _state.value = ConnectState.Connecting(target, Step.LEAVING_CURRENT)
                if (!leaveCurrent(target)) {
                    restartWifi(target)
                    restarted = true
                }
            }
            else -> Unit
        }

        var result = requestAndWait(target, if (restarted) FULL_WAIT else FIRST_WAIT)
        if (result is ConnectState.WrongPoint && !restarted) {
            restartWifi(target)
            result = requestAndWait(target, FULL_WAIT)
        } else if (result is ConnectState.TimedOut && !restarted) {
            result = awaitTarget(target, FULL_WAIT - FIRST_WAIT)
        }
        return if (result is ConnectState.Connected) onConnected(target) else result
    }

    private suspend fun requestAndWait(
        target: ConnectTarget,
        timeout: Duration,
    ): ConnectState {
        _state.value = ConnectState.Connecting(target, Step.CONNECTING)
        val output = shell.run(
            WifiCommands.connect(target.profile, target.passphrase, target.bssid),
        )
        if (output.isRejected) return ConnectState.Failed(target, Reason.Rejected(output.text))
        return awaitTarget(target, timeout)
    }

    private suspend fun awaitTarget(
        target: ConnectTarget,
        timeout: Duration,
    ): ConnectState {
        var last: WifiStatus? = null
        val arrived = withTimeoutOrNull(timeout) {
            while (true) {
                last = status()
                val now = last
                if (now is WifiStatus.Connected && now.isOn(target.bssid) && now.hasIp) break
                delay(POLL)
            }
            true
        }
        val now = last
        return when {
            arrived == true -> ConnectState.Connected(target)
            now is WifiStatus.Connected && !now.isOn(target.bssid) ->
                ConnectState.WrongPoint(target, now.bssid)
            else -> ConnectState.TimedOut(target)
        }
    }

    /** Pins first: if the phone auto-joins right after the disconnect, it lands on the target too. */
    private suspend fun leaveCurrent(target: ConnectTarget): Boolean {
        shell.run(WifiCommands.pin(target.profile, target.passphrase, target.bssid))
        if (!shell.disconnect()) return false
        return waitForStatus(LEAVE_WAIT) {
            it !is WifiStatus.Connected || it.ssid != target.profile.ssid ||
                it.isOn(target.bssid)
        }
    }

    private suspend fun restartWifi(target: ConnectTarget) {
        _state.value = ConnectState.Connecting(target, Step.RESTARTING_WIFI)
        // Cancelling half-way must not leave the phone with Wi-Fi switched off.
        withContext(NonCancellable) {
            setWifiEnabled(false)
            setWifiEnabled(true)
        }
    }

    private suspend fun setWifiEnabled(enabled: Boolean) {
        shell.run(WifiCommands.setWifiEnabled(enabled))
        waitForStatus(TOGGLE_WAIT) { (it != WifiStatus.Disabled) == enabled }
    }

    private suspend fun waitForStatus(
        timeout: Duration,
        condition: (WifiStatus) -> Boolean,
    ): Boolean = withTimeoutOrNull(timeout) {
        while (status()?.let(condition) != true) delay(POLL)
        true
    } ?: false

    private suspend fun onConnected(target: ConnectTarget): ConnectState {
        if (target.unpinWhenConnected) {
            // Whatever cannot be released here stays in [pinned], where the user can retry.
            pinned.profiles.first().forEach { profile ->
                when {
                    profile == target.profile -> unpin(profile, target.passphrase)
                    !profile.security.needsPassphrase -> unpin(profile, null)
                }
            }
        }
        return ConnectState.Connected(target)
    }

    private suspend fun status(): WifiStatus? = WifiStatus.parse(shell.run(WifiCommands.STATUS).text)

    private suspend fun isSupported(): Boolean = isSupported
        ?: supportsPinnedConnect(shell.run(WifiCommands.HELP).text).also { isSupported = it }

    private companion object {
        val POLL = 500.milliseconds
        val LEAVE_WAIT = 5.seconds
        val TOGGLE_WAIT = 8.seconds
        val FIRST_WAIT = 12.seconds
        val FULL_WAIT = 30.seconds
    }
}
