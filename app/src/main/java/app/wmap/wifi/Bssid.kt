package app.wmap.wifi

@JvmInline
value class Bssid private constructor(val value: String) {
    val octets: List<Int> get() = value.split(':').map { it.toInt(16) }

    override fun toString() = value

    companion object {
        private val format = Regex("[0-9a-f]{2}(:[0-9a-f]{2}){5}")

        /** Reported by Android in place of the real address when the caller may not see it. */
        private const val REDACTED = "02:00:00:00:00:00"

        fun parse(raw: String?): Bssid? = raw?.lowercase()
            ?.takeIf { format.matches(it) && it != REDACTED && it != "00:00:00:00:00:00" }
            ?.let(::Bssid)
    }
}
