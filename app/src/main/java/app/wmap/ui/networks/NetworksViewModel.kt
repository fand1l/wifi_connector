package app.wmap.ui.networks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.wmap.data.KnownPoint
import app.wmap.data.KnownPointDao
import app.wmap.data.PinnedProfiles
import app.wmap.shizuku.ShizukuGate
import app.wmap.shizuku.ShizukuState
import app.wmap.wifi.connect.ConnectState
import app.wmap.wifi.connect.ConnectTarget
import app.wmap.wifi.connect.WifiConnector
import app.wmap.wifi.connect.WifiProfile
import app.wmap.wifi.scan.AccessPoint
import app.wmap.wifi.scan.CurrentConnection
import app.wmap.wifi.scan.ScanConditionsSource
import app.wmap.wifi.scan.WifiConnection
import app.wmap.wifi.scan.WifiScanner
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class NetworksViewModel @Inject constructor(
    private val scanner: WifiScanner,
    private val currentConnection: CurrentConnection,
    private val conditionsSource: ScanConditionsSource,
    private val shizuku: ShizukuGate,
    private val connector: WifiConnector,
    private val knownPoints: KnownPointDao,
    pinned: PinnedProfiles,
) : ViewModel(), NetworksActions {
    private val local = MutableStateFlow(LocalUiState())
    private val resumed = MutableStateFlow(0)

    private val _effects = Channel<NetworksEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private val conditions = merge(
        conditionsSource.changes,
        resumed.drop(1).map { conditionsSource.read() },
    ).distinctUntilChanged()

    // Both sources return nothing without location access and do not recover by themselves.
    private val scanned = conditions.map { it.canReadResults }.distinctUntilChanged()
        .flatMapLatest { if (it) scanner.results else flowOf(emptyList()) }
    private val connection = conditions.map { it.canReadResults }.distinctUntilChanged()
        .flatMapLatest { currentConnection.connection }

    private val points = combine(scanned, connection, knownPoints.all()) { found, active, known ->
        Points(found, buildPointList(found, active, known), known.find { it.isWorking }, active)
    }

    val uiState: StateFlow<NetworksUiState> = combine(
        points,
        combine(conditions, shizuku.state, ::Pair),
        connector.state,
        pinned.profiles,
        local,
    ) { points, (conditions, shizukuState), connect, pinnedProfiles, local ->
        NetworksUiState(
            conditions = conditions,
            shizuku = shizukuState,
            list = points.list,
            lastSeenAtElapsedMs = points.scanned.maxOfOrNull { it.seenAtElapsedMs },
            connect = connect,
            pinned = pinnedProfiles.toList(),
            working = points.working,
            connection = points.connection,
            local = local,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NetworksUiState())

    init {
        viewModelScope.launch {
            var previous = connector.state.value
            connector.state.collect { state ->
                if (state is ConnectState.Connected && previous is ConnectState.Connecting) {
                    onConnected(state)
                }
                previous = state
            }
        }
    }

    fun onResume() {
        resumed.update { it + 1 }
        shizuku.refresh()
    }

    /** Scans until cancelled. Runs only while the list is on screen. */
    suspend fun autoScan() {
        while (true) {
            if (connector.state.value !is ConnectState.Connecting) scan()
            delay(if (shizuku.state.value == ShizukuState.READY) FAST_SCAN else SLOW_SCAN)
        }
    }

    override fun onRefresh() {
        viewModelScope.launch { scan() }
    }

    override fun onRequestShizukuPermission() = shizuku.requestPermission()

    override fun onConnect(point: AccessPoint) =
        connect(ConnectTarget(WifiProfile(point.ssid, point.security), point.bssid))

    override fun onRetry() {
        val state = connector.state.value as? ConnectState.WithTarget ?: return
        // A wrong passphrase looks like a timeout, so ask for it again.
        connect(state.target.copy(passphrase = null))
    }

    override fun onDismissConnect() = connector.dismiss()

    override fun onReturnToWorking() {
        val working = uiState.value.working ?: return
        val bssid = working.parseBssid() ?: return
        connect(ConnectTarget(working.profile, bssid, unpinWhenConnected = true))
    }

    /** Releases every pinned profile; the ones with a passphrase are asked about one at a time. */
    override fun onFinishCheck() {
        viewModelScope.launch {
            val (withPassphrase, open) = uiState.value.pinned
                .partition { it.security.needsPassphrase }
            if (open.all { unpin(it, null) } && withPassphrase.isEmpty()) {
                _effects.send(NetworksEffect.CloseCheck)
            }
            withPassphrase.firstOrNull()?.let(::onUnpin)
        }
    }

    override fun onUnpin(profile: WifiProfile) {
        if (profile.security.needsPassphrase) {
            local.update { it.copy(passphraseRequest = PassphraseRequest.Unpin(profile)) }
        } else {
            viewModelScope.launch { unpin(profile, null) }
        }
    }

    fun onPassphrase(passphrase: String) {
        val request = local.value.passphraseRequest ?: return
        onPassphraseDismissed()
        when (request) {
            is PassphraseRequest.Connect ->
                connector.connect(request.target.copy(passphrase = passphrase))
            is PassphraseRequest.Unpin ->
                viewModelScope.launch { unpin(request.profile, passphrase) }
        }
    }

    fun onPassphraseDismissed() = local.update { it.copy(passphraseRequest = null) }

    /** A blank name on an ordinary point means "forget it". */
    override fun onSavePoint(point: AccessPoint, name: String, isWorking: Boolean) {
        viewModelScope.launch {
            if (name.isBlank() && !isWorking) {
                knownPoints.delete(point.bssid.value)
            } else {
                knownPoints.save(
                    KnownPoint(
                        bssid = point.bssid.value,
                        ssidHex = point.ssid.hex,
                        security = point.security,
                        name = name.trim(),
                        isWorking = isWorking,
                    ),
                )
            }
        }
    }

    private fun connect(target: ConnectTarget) {
        if (target.profile.security.needsPassphrase && target.passphrase == null) {
            local.update { it.copy(passphraseRequest = PassphraseRequest.Connect(target)) }
        } else {
            connector.connect(target)
        }
    }

    private suspend fun onConnected(state: ConnectState.Connected) {
        _effects.send(
            if (state.target.unpinWhenConnected) {
                NetworksEffect.CloseCheck
            } else {
                NetworksEffect.OpenCheck
            },
        )
    }

    private suspend fun unpin(profile: WifiProfile, passphrase: String?): Boolean {
        val failure = connector.unpin(profile, passphrase)
        _effects.send(
            if (failure == null) {
                NetworksEffect.ProfileReleased
            } else {
                NetworksEffect.ReleaseFailed(failure)
            },
        )
        return failure == null
    }

    private suspend fun scan() {
        if (!conditionsSource.read().canReadResults || local.value.isScanning) return
        local.update { it.copy(isScanning = true) }
        try {
            // Subscribed before the request, or a quick answer would be missed.
            withTimeoutOrNull(SCAN_TIMEOUT) {
                val answer = launch(start = CoroutineStart.UNDISPATCHED) { scanner.results.drop(1).first() }
                val accepted = scanner.requestScan(shizuku.state.value == ShizukuState.READY)
                local.update { it.copy(wasScanRefused = !accepted) }
                if (accepted) answer.join() else answer.cancel()
            }
        } finally {
            local.update { it.copy(isScanning = false) }
        }
    }

    private data class Points(
        val scanned: List<AccessPoint>,
        val list: PointListUi,
        val working: KnownPoint?,
        val connection: WifiConnection?,
    )

    private companion object {
        val FAST_SCAN = 10.seconds
        // Four scans in two minutes is all an ordinary app gets.
        val SLOW_SCAN = 35.seconds
        val SCAN_TIMEOUT = 8.seconds
    }
}
