package app.wmap.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import android.os.RemoteException
import app.wmap.BuildConfig
import app.wmap.wifi.connect.ShellOutput
import app.wmap.wifi.connect.ShellUnavailableException
import app.wmap.wifi.connect.WifiShell
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku

@Singleton
class ShizukuGate @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : WifiShell {
    private val _state = MutableStateFlow(ShizukuState.NOT_RUNNING)
    val state: StateFlow<ShizukuState> = _state.asStateFlow()

    private val bindLock = Mutex()

    @Volatile
    private var service: IWifiShell? = null

    init {
        Shizuku.addBinderReceivedListenerSticky { refresh() }
        Shizuku.addBinderDeadListener {
            service = null
            refresh()
        }
        Shizuku.addRequestPermissionResultListener { _, _ -> refresh() }
        refresh()
    }

    /** Installing Shizuku or revoking its permission sends no event, so the UI calls this too. */
    fun refresh() {
        _state.value = readState()
    }

    fun requestPermission() {
        try {
            Shizuku.requestPermission(PERMISSION_REQUEST)
        } catch (_: RuntimeException) {
            refresh()
        }
    }

    override suspend fun run(args: List<String>): ShellOutput = call { shell ->
        val result = shell.run(args.toTypedArray())
        ShellOutput(
            exitCode = result.getInt(WifiShellService.EXIT_CODE),
            text = result.getString(WifiShellService.TEXT).orEmpty(),
        )
    }

    override suspend fun disconnect(): Boolean = call { it.disconnect() }

    private suspend fun <T> call(block: (IWifiShell) -> T): T = withContext(Dispatchers.IO) {
        val shell = connectedService()
        try {
            block(shell)
        } catch (e: RemoteException) {
            service = null
            throw ShellUnavailableException(e)
        } catch (e: RuntimeException) {
            // Whatever goes wrong in the other process is rethrown here.
            throw ShellUnavailableException(e)
        }
    }

    private suspend fun connectedService(): IWifiShell = bindLock.withLock {
        service?.takeIf { it.asBinder().pingBinder() }?.let { return it }
        refresh()
        if (_state.value != ShizukuState.READY) throw ShellUnavailableException()

        val connected = CompletableDeferred<IWifiShell>()
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName, binder: IBinder) {
                connected.complete(IWifiShell.Stub.asInterface(binder))
            }

            override fun onServiceDisconnected(name: ComponentName) {
                service = null
            }
        }
        try {
            Shizuku.bindUserService(serviceArgs, connection)
        } catch (e: RuntimeException) {
            throw ShellUnavailableException(e)
        }
        withTimeoutOrNull(BIND_TIMEOUT) { connected.await() }
            ?.also { service = it }
            ?: throw ShellUnavailableException()
    }

    private val serviceArgs
        get() = Shizuku.UserServiceArgs(ComponentName(context, WifiShellService::class.java))
            .daemon(false)
            .processNameSuffix("wifi")
            .tag("wifi")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)

    private fun readState(): ShizukuState = try {
        when {
            // Checked before the package: Sui provides the same binder without the Shizuku app.
            !Shizuku.pingBinder() ->
                if (isInstalled()) ShizukuState.NOT_RUNNING else ShizukuState.NOT_INSTALLED
            Shizuku.isPreV11() -> ShizukuState.NOT_INSTALLED
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED -> ShizukuState.READY
            Shizuku.shouldShowRequestPermissionRationale() -> ShizukuState.PERMISSION_DENIED
            else -> ShizukuState.NO_PERMISSION
        }
    } catch (_: RuntimeException) {
        // The server can die between the ping and the next call.
        ShizukuState.NOT_RUNNING
    }

    private fun isInstalled() = try {
        context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    companion object {
        const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
        private const val PERMISSION_REQUEST = 1
        private val BIND_TIMEOUT = 10.seconds
    }
}
