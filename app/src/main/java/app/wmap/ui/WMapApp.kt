package app.wmap.ui

import android.Manifest
import android.app.Activity
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import app.wmap.R
import app.wmap.ui.check.CheckScreen
import app.wmap.ui.check.CheckViewModel
import app.wmap.ui.kit.IconAction
import app.wmap.ui.kit.LocalDesignKit
import app.wmap.ui.kit.Tab
import app.wmap.ui.networks.NetworksEffect
import app.wmap.ui.networks.NetworksScreen
import app.wmap.ui.networks.NetworksViewModel
import app.wmap.ui.networks.SystemActions
import app.wmap.ui.theme.AppTheme
import app.wmap.ui.theme.ThemeSheet
import app.wmap.wifi.connect.ConnectState
import app.wmap.wifi.connect.ConnectState.Reason
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** In the order of the tabs. */
private enum class Screen { NETWORKS, CHECK }

@Composable
fun WMapApp(
    theme: AppTheme,
    onSelectTheme: (AppTheme) -> Unit,
    networks: NetworksViewModel = hiltViewModel(),
    checks: CheckViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val activity = LocalActivity.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val state by networks.uiState.collectAsStateWithLifecycle()
    val check by checks.uiState.collectAsStateWithLifecycle()
    val now by produceState(SystemClock.elapsedRealtime()) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = SystemClock.elapsedRealtime()
                delay(1_000)
            }
        }
    }
    val snackbar = remember { SnackbarHostState() }
    val haptics = rememberHaptics()
    OutcomeHaptics(state.connect.outcome)
    var screen by rememberSaveable { mutableStateOf(Screen.NETWORKS) }
    var isChoosingTheme by rememberSaveable { mutableStateOf(false) }
    var isPermissionBlocked by rememberSaveable { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { granted ->
        // No rationale after a refusal means Android will not show the dialog again.
        isPermissionBlocked = granted[Manifest.permission.ACCESS_FINE_LOCATION] != true &&
            activity?.canAskForLocation() == false
        networks.onResume()
    }

    LifecycleResumeEffect(networks) {
        networks.onResume()
        onPauseOrDispose {}
    }
    LaunchedEffect(networks, haptics) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            networks.effects.collect { effect ->
                when (effect) {
                    NetworksEffect.ProfileReleased -> haptics.outcome(isSuccess = true)
                    is NetworksEffect.ReleaseFailed -> haptics.outcome(isSuccess = false)
                    else -> Unit
                }
                val message = when (effect) {
                    NetworksEffect.OpenCheck -> null.also { screen = Screen.CHECK }
                    NetworksEffect.CloseCheck -> null.also { screen = Screen.NETWORKS }
                    NetworksEffect.ProfileReleased -> resources.getString(R.string.pinned_released)
                    is NetworksEffect.ReleaseFailed -> resources.getString(
                        R.string.pinned_failed,
                        (effect.reason as? Reason.Rejected)?.message.orEmpty().take(200),
                    )
                }
                if (message != null) launch { snackbar.showSnackbar(message) }
            }
        }
    }
    if (screen == Screen.NETWORKS) {
        LaunchedEffect(networks) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { networks.autoScan() }
        }
    } else {
        // Roaming to another point keeps the Network object but still means a different router.
        LaunchedEffect(state.network, state.list.current?.point?.bssid) {
            checks.onNetworkChanged(state.network)
        }
    }

    BackHandler(screen == Screen.CHECK) { screen = Screen.NETWORKS }
    val tabs = listOf(
        Tab(R.drawable.ic_tab_wifi, stringResource(R.string.tab_networks)),
        Tab(R.drawable.ic_tab_speed, stringResource(R.string.tab_check)),
    )
    val kit = LocalDesignKit.current
    kit.Root(
        tabs = tabs,
        selected = screen.ordinal,
        onSelect = {
            haptics.select()
            screen = Screen.entries[it]
        },
        accessory = IconAction(
            R.drawable.ic_refresh,
            stringResource(R.string.networks_refresh),
            isBusy = state.local.isScanning,
            onClick = haptics.tap(networks::onRefresh),
        ),
    ) {
        AnimatedContent(screen, transitionSpec = { kit.tabTransition() }, label = "screen") { shown ->
            when (shown) {
                Screen.NETWORKS -> NetworksScreen(
                    state = state,
                    nowElapsedMs = now,
                    isPermissionBlocked = isPermissionBlocked,
                    actions = networks,
                    system = remember(context) {
                        SystemActions(
                            onRequestLocationPermission = {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                    ),
                                )
                            },
                            onOpenAppSettings = context::openAppSettings,
                            onOpenLocationSettings = context::openLocationSettings,
                            onOpenWifiPanel = context::openWifiPanel,
                            onOpenShizuku = context::openShizuku,
                            onDownloadShizuku = context::openShizukuDownload,
                        )
                    },
                    onCheck = { screen = Screen.CHECK },
                    onChooseTheme = { isChoosingTheme = true },
                    snackbar = snackbar,
                )

                Screen.CHECK -> CheckScreen(
                    state = state,
                    check = check,
                    nowElapsedMs = now,
                    actions = networks,
                    onCheckInternet = { state.network?.let(checks::checkInternet) },
                    onMeasureSpeed = { state.network?.let(checks::measureSpeed) },
                    onStopSpeed = checks::stopSpeed,
                    onOpenStarlink = { context.openApp(STARLINK_PACKAGE) }
                        .takeIf { context.canOpenApp(STARLINK_PACKAGE) },
                    onBack = { screen = Screen.NETWORKS },
                    snackbar = snackbar,
                )
            }
        }

        if (isChoosingTheme) {
            ThemeSheet(theme, onSelectTheme, onDismiss = { isChoosingTheme = false })
        }
        state.local.passphraseRequest?.let { request ->
            PassphraseDialog(
                networkName = request.profile.ssid.text,
                onConfirm = networks::onPassphrase,
                onDismiss = networks::onPassphraseDismissed,
            )
        }
    }
}

private val ConnectState.outcome: Boolean?
    get() = when (this) {
        ConnectState.Idle, is ConnectState.Connecting -> null
        is ConnectState.Connected -> true
        is ConnectState.WrongPoint, is ConnectState.TimedOut, is ConnectState.Failed -> false
    }

private fun Activity.canAskForLocation() =
    shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)
