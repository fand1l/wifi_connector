package app.wmap.shizuku

import android.annotation.SuppressLint
import android.os.Bundle
import android.os.IBinder
import android.util.Log
import androidx.annotation.Keep
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlin.system.exitProcess

/**
 * Runs in its own process with shell rights, started by Shizuku. It can only call `cmd wifi`, so a
 * bug in the app cannot turn it into a general-purpose shell.
 */
@Keep
class WifiShellService : IWifiShell.Stub() {
    override fun destroy(): Unit = exitProcess(0)

    override fun run(args: Array<String>): Bundle {
        val process = ProcessBuilder(listOf("/system/bin/cmd", "wifi") + args)
            .redirectErrorStream(true)
            .start()
        process.outputStream.close()
        var text = ""
        val reader = thread { text = process.inputStream.bufferedReader().readText() }
        val finished = process.waitFor(COMMAND_TIMEOUT_S, TimeUnit.SECONDS)
        if (!finished) process.destroyForcibly()
        reader.join(READER_TIMEOUT_MS)
        return Bundle().apply {
            putInt(EXIT_CODE, if (finished) process.exitValue() else -1)
            putString(TEXT, text)
        }
    }

    /**
     * `cmd wifi` has no such command, so this calls `IWifiManager.disconnect` directly. The method
     * is hidden and may change; the caller restarts Wi-Fi when this returns false.
     */
    @SuppressLint("PrivateApi")
    override fun disconnect(): Boolean = try {
        val binder = Class.forName("android.os.ServiceManager")
            .getMethod("getService", String::class.java)
            .invoke(null, "wifi") as IBinder
        val wifi = Class.forName("android.net.wifi.IWifiManager\$Stub")
            .getMethod("asInterface", IBinder::class.java)
            .invoke(null, binder)
        Class.forName("android.net.wifi.IWifiManager")
            .getMethod("disconnect", String::class.java)
            .invoke(wifi, SHELL_PACKAGE) as Boolean
    } catch (e: ReflectiveOperationException) {
        Log.w(TAG, "IWifiManager.disconnect is not available", e)
        false
    }

    companion object {
        const val EXIT_CODE = "exitCode"
        const val TEXT = "text"
        private const val TAG = "WifiShellService"
        private const val SHELL_PACKAGE = "com.android.shell"
        private const val COMMAND_TIMEOUT_S = 10L
        private const val READER_TIMEOUT_MS = 1_000L
    }
}
