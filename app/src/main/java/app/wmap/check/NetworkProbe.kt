package app.wmap.check

import android.net.Network
import android.os.SystemClock
import java.io.IOException
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

sealed interface InternetResult {
    data class Online(val latencyMs: Long) : InternetResult
    data object Portal : InternetResult
    data object Offline : InternetResult
}

data class Speed(val downMbps: Double? = null, val upMbps: Double? = null)

/** Every request goes through the given [Network], so mobile data is never measured by mistake. */
class NetworkProbe @Inject constructor() {

    suspend fun checkInternet(network: Network): InternetResult = withContext(Dispatchers.IO) {
        try {
            val times = List(LATENCY_REQUESTS) {
                currentCoroutineContext().ensureActive()
                val started = SystemClock.elapsedRealtimeNanos()
                val code = network.request(PROBE_URL) { responseCode }
                if (code != HttpURLConnection.HTTP_NO_CONTENT) {
                    return@withContext InternetResult.Portal
                }
                (SystemClock.elapsedRealtimeNanos() - started) / 1_000_000
            }
            // The first request also pays for DNS and TLS; the rest reuse its connection.
            InternetResult.Online(times.drop(1).sorted()[(times.size - 1) / 2])
        } catch (_: IOException) {
            InternetResult.Offline
        }
    }

    /** Emits a running estimate; throws [IOException] when the connection breaks. */
    fun measureSpeed(network: Network): Flow<Speed> = flow {
        var speed = Speed()
        val buffer = ByteArray(BUFFER_BYTES)

        val download = network.open("$SPEED_URL/__down?bytes=$DOWNLOAD_BYTES")
        try {
            if (download.responseCode != HttpURLConnection.HTTP_OK) throw IOException("HTTP error")
            download.inputStream.use { input ->
                transfer(DOWNLOAD_BYTES, { input.read(buffer) }) {
                    speed = speed.copy(downMbps = it)
                    emit(speed)
                }
            }
        } finally {
            download.disconnect()
        }

        val upload = network.open("$SPEED_URL/__up")
        try {
            upload.requestMethod = "POST"
            upload.doOutput = true
            upload.setRequestProperty("Content-Type", "application/octet-stream")
            upload.setChunkedStreamingMode(BUFFER_BYTES)
            upload.outputStream.use { output ->
                transfer(UPLOAD_BYTES, { output.write(buffer); buffer.size }) {
                    speed = speed.copy(upMbps = it)
                    emit(speed)
                }
            }
            if (upload.responseCode != HttpURLConnection.HTTP_OK) throw IOException("HTTP error")
        } finally {
            upload.disconnect()
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun transfer(
        limit: Long,
        step: () -> Int,
        report: suspend (Double) -> Unit,
    ) {
        val started = SystemClock.elapsedRealtime()
        var reported = started
        var total = 0L
        while (total < limit) {
            currentCoroutineContext().ensureActive()
            val count = step()
            if (count < 0) break
            total += count
            val now = SystemClock.elapsedRealtime()
            if (now - reported >= REPORT_EVERY_MS) {
                report(mbps(total, now - started))
                reported = now
            }
            if (now - started >= MAX_DURATION_MS) break
        }
        report(mbps(total, SystemClock.elapsedRealtime() - started))
    }

    private fun mbps(bytes: Long, ms: Long) = bytes * 8 / 1000.0 / ms.coerceAtLeast(1)

    private fun <T> Network.request(url: String, block: HttpURLConnection.() -> T): T {
        val connection = open(url)
        val result = connection.block()
        // Draining instead of disconnecting keeps the socket for the next request.
        val body = connection.errorStream ?: connection.inputStream
        body.use { it.copyTo(OutputStream.nullOutputStream()) }
        return result
    }

    private fun Network.open(url: String) = (openConnection(URL(url)) as HttpURLConnection).apply {
        connectTimeout = TIMEOUT_MS
        readTimeout = TIMEOUT_MS
        useCaches = false
        instanceFollowRedirects = false
    }

    companion object {
        const val MAX_TRAFFIC_MB = 125
        private const val DOWNLOAD_BYTES = 100_000_000L
        private const val UPLOAD_BYTES = 25_000_000L
        private const val PROBE_URL = "https://connectivitycheck.gstatic.com/generate_204"
        private const val SPEED_URL = "https://speed.cloudflare.com"
        private const val LATENCY_REQUESTS = 6
        private const val TIMEOUT_MS = 6_000
        private const val BUFFER_BYTES = 64 * 1024
        private const val REPORT_EVERY_MS = 200L
        private const val MAX_DURATION_MS = 8_000L
    }
}
