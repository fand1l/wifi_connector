package app.wmap.ui.networks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.wmap.R
import app.wmap.shizuku.ShizukuState
import app.wmap.ui.ConnectCard
import app.wmap.ui.Notice
import app.wmap.ui.NoticeIcon
import app.wmap.ui.ageLabel
import app.wmap.ui.label
import app.wmap.wifi.Bssid
import app.wmap.wifi.connect.ConnectState

/** Actions that leave the app for a system or a third-party screen. */
data class SystemActions(
    val onRequestLocationPermission: () -> Unit = {},
    val onOpenAppSettings: () -> Unit = {},
    val onOpenLocationSettings: () -> Unit = {},
    val onOpenWifiPanel: () -> Unit = {},
    val onOpenShizuku: () -> Unit = {},
    val onDownloadShizuku: () -> Unit = {},
)

@Composable
fun NetworksScreen(
    state: NetworksUiState,
    nowElapsedMs: Long,
    isPermissionBlocked: Boolean,
    actions: NetworksActions,
    system: SystemActions,
    onCheck: () -> Unit,
    modifier: Modifier = Modifier,
    snackbar: SnackbarHostState = SnackbarHostState(),
) {
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var detailsFor by rememberSaveable { mutableStateOf<String?>(null) }

    Scaffold(
        modifier = modifier.nestedScroll(scroll.nestedScrollConnection),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(stringResource(R.string.networks_title)) },
                subtitle = {
                    Text(
                        state.lastSeenAtElapsedMs
                            ?.let { stringResource(R.string.networks_updated, ageLabel(nowElapsedMs - it)) }
                            ?: stringResource(R.string.networks_never_scanned),
                    )
                },
                actions = {
                    IconButton(actions::onRefresh, enabled = !state.local.isScanning) {
                        if (state.local.isScanning) {
                            LoadingIndicator(Modifier.size(32.dp))
                        } else {
                            Icon(
                                painterResource(R.drawable.ic_refresh),
                                stringResource(R.string.networks_refresh),
                            )
                        }
                    }
                },
                scrollBehavior = scroll,
            )
        },
    ) { insets ->
        val onRowClick = { item: PointUi ->
            if (state.canConnect && item.canConnect) {
                actions.onConnect(item.point)
            } else {
                detailsFor = item.point.bssid.value
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = insets.calculateTopPadding(),
                bottom = insets.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            notices(state, isPermissionBlocked, actions, system, onCheck)

            state.list.current?.let { current ->
                item(key = "current-header") { Header(stringResource(R.string.networks_current)) }
                item(key = "current") {
                    PointRow(
                        item = current,
                        index = 0,
                        count = 1,
                        nowElapsedMs = nowElapsedMs,
                        onClick = { detailsFor = current.point.bssid.value },
                        onDetails = { detailsFor = current.point.bssid.value },
                        isCurrent = true,
                    )
                }
            }
            state.list.groups.forEach { group ->
                item(key = "header-${group.ssid.hex}") {
                    Header(group.ssid.label(), Modifier.animateItem())
                }
                itemsIndexed(group.points, key = { _, item -> item.point.bssid.value }) { index, item ->
                    PointRow(
                        item = item,
                        index = index,
                        count = group.points.size,
                        nowElapsedMs = nowElapsedMs,
                        onClick = { onRowClick(item) },
                        onDetails = { detailsFor = item.point.bssid.value },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
            if (state.conditions.canReadResults && state.list == PointListUi()) {
                item(key = "empty") {
                    Text(
                        stringResource(R.string.networks_empty),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(48.dp),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }

    state.list.find(detailsFor)?.let { item ->
        PointDetailsSheet(
            item = item,
            canConnect = state.canConnect,
            onConnect = {
                detailsFor = null
                actions.onConnect(item.point)
            },
            onSave = { name, isWorking ->
                detailsFor = null
                actions.onSavePoint(item.point, name, isWorking)
            },
            onDismiss = { detailsFor = null },
        )
    }
}

private fun PointListUi.find(bssid: String?): PointUi? =
    (listOfNotNull(current) + groups.flatMap { it.points })
        .find { it.point.bssid.value == bssid }

fun NetworksUiState.nameOf(bssid: Bssid): String =
    (listOfNotNull(list.current) + list.groups.flatMap { it.points })
        .find { it.point.bssid == bssid }?.name
        ?: working?.takeIf { it.bssid == bssid.value }?.name
        ?: bssid.value

@Composable
private fun Header(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier
            .padding(start = 8.dp, top = 20.dp, bottom = 8.dp)
            .semantics { heading() },
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
    )
}

private fun LazyListScope.notices(
    state: NetworksUiState,
    isPermissionBlocked: Boolean,
    actions: NetworksActions,
    system: SystemActions,
    onCheck: () -> Unit,
) {
    val spaced = Modifier.padding(bottom = 8.dp)
    val connect = state.connect
    if (connect is ConnectState.WithTarget) {
        item(key = "connect") {
            ConnectCard(
                state = connect,
                nameOf = state::nameOf,
                onRetry = actions::onRetry,
                onDismiss = actions::onDismissConnect,
                modifier = spaced.animateItem(),
                onCheck = onCheck.takeUnless { connect.target.unpinWhenConnected },
            )
        }
    }
    if (!state.isConnecting) {
        state.pinned.forEach { profile ->
            item(key = "pinned-${profile.security}-${profile.ssid.hex}") {
                Notice(
                    title = stringResource(R.string.pinned_title, profile.ssid.text),
                    text = stringResource(R.string.pinned_text),
                    modifier = spaced.animateItem(),
                    leading = { NoticeIcon(R.drawable.ic_link_off) },
                    actions = {
                        Button({ actions.onUnpin(profile) }, enabled = state.canConnect) {
                            Text(stringResource(R.string.pinned_action))
                        }
                    },
                )
            }
        }
    }
    when {
        !state.conditions.hasLocationPermission -> item(key = "permission") {
            Notice(
                title = stringResource(R.string.permission_title),
                text = stringResource(R.string.permission_text),
                modifier = spaced,
                leading = { NoticeIcon(R.drawable.ic_wifi) },
                actions = {
                    if (isPermissionBlocked) {
                        Button(system.onOpenAppSettings) {
                            Text(stringResource(R.string.permission_settings))
                        }
                    } else {
                        Button(system.onRequestLocationPermission) {
                            Text(stringResource(R.string.permission_action))
                        }
                    }
                },
            )
        }

        !state.conditions.isLocationOn -> item(key = "location") {
            Notice(
                title = stringResource(R.string.location_title),
                text = stringResource(R.string.location_text),
                modifier = spaced,
                leading = { NoticeIcon(R.drawable.ic_wifi_off) },
                actions = {
                    Button(system.onOpenLocationSettings) {
                        Text(stringResource(R.string.permission_settings))
                    }
                },
            )
        }
    }
    if (!state.conditions.isWifiOn && !state.isConnecting) {
        item(key = "wifi") {
            Notice(
                title = stringResource(R.string.wifi_title),
                text = stringResource(R.string.wifi_text),
                modifier = spaced,
                leading = { NoticeIcon(R.drawable.ic_wifi_off) },
                actions = {
                    Button(system.onOpenWifiPanel) { Text(stringResource(R.string.wifi_action)) }
                },
            )
        }
    }
    if (state.shizuku != ShizukuState.READY) {
        item(key = "shizuku") { ShizukuNotice(state.shizuku, actions, system, spaced) }
    }
    if (state.local.wasScanRefused && state.conditions.isWifiOn) {
        item(key = "scan-refused") {
            Text(
                stringResource(R.string.networks_scan_refused),
                modifier = Modifier.padding(horizontal = 8.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ShizukuNotice(
    shizuku: ShizukuState,
    actions: NetworksActions,
    system: SystemActions,
    modifier: Modifier,
) {
    val content = when (shizuku) {
        ShizukuState.NOT_INSTALLED -> NoticeContent(
            R.string.shizuku_not_installed_title,
            R.string.shizuku_not_installed_text,
            R.string.shizuku_not_installed_action,
            system.onDownloadShizuku,
        )
        ShizukuState.NOT_RUNNING -> NoticeContent(
            R.string.shizuku_not_running_title,
            R.string.shizuku_not_running_text,
            R.string.shizuku_not_running_action,
            system.onOpenShizuku,
        )
        ShizukuState.NO_PERMISSION -> NoticeContent(
            R.string.shizuku_no_permission_title,
            R.string.shizuku_no_permission_text,
            R.string.shizuku_no_permission_action,
            actions::onRequestShizukuPermission,
        )
        ShizukuState.PERMISSION_DENIED -> NoticeContent(
            R.string.shizuku_denied_title,
            R.string.shizuku_denied_text,
            R.string.shizuku_not_running_action,
            system.onOpenShizuku,
        )
        ShizukuState.READY -> return
    }
    Notice(
        title = stringResource(content.title),
        text = stringResource(content.text),
        modifier = modifier,
        leading = { NoticeIcon(R.drawable.ic_terminal) },
        actions = { Button(content.onAction) { Text(stringResource(content.action)) } },
    )
}

private class NoticeContent(
    val title: Int,
    val text: Int,
    val action: Int,
    val onAction: () -> Unit,
)
