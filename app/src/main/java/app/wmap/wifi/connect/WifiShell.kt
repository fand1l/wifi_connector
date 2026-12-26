package app.wmap.wifi.connect

data class ShellOutput(val exitCode: Int, val text: String) {
    /** Zero says nothing about success: `cmd wifi` returns it for failed connections as well. */
    val isRejected: Boolean
        get() = exitCode != 0 || "Exception" in text || "Save failed" in text ||
            "Connection failed" in text
}

class ShellUnavailableException(cause: Throwable? = null) : Exception(cause)

/** `cmd wifi` with shell rights. Every call throws [ShellUnavailableException] when they are gone. */
interface WifiShell {
    suspend fun run(args: List<String>): ShellOutput

    /** Drops the current connection. False when this Android version does not let us. */
    suspend fun disconnect(): Boolean
}
