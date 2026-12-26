package app.wmap.wifi

import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction

/**
 * A network name as raw bytes, kept in lowercase hex. An SSID is up to 32 arbitrary bytes chosen by
 * whoever owns the router, so text is only ever a way to display it.
 */
@JvmInline
value class Ssid(val hex: String) {
    val isHidden: Boolean get() = hex.chunked(2).all { it == "00" }

    val text: String get() = decodeUtf8() ?: "0x$hex"

    private fun decodeUtf8(): String? = try {
        Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(hex.hexToByteArray()))
            .toString()
    } catch (_: CharacterCodingException) {
        null
    }

    companion object {
        fun ofBytes(bytes: ByteArray) = Ssid(bytes.toHexString())

        fun ofText(text: String) = ofBytes(text.toByteArray())

        /** `WifiInfo.getSSID()` format: UTF-8 names come in double quotes, others as bare hex. */
        fun ofWifiInfo(value: String): Ssid? = when {
            value.length >= 2 && value.startsWith('"') && value.endsWith('"') ->
                ofText(value.substring(1, value.length - 1))
            value.isNotEmpty() && value.length % 2 == 0 && value.all { it.isHexDigit() } ->
                Ssid(value.lowercase())
            else -> null
        }

        private fun Char.isHexDigit() = this in '0'..'9' || this in 'a'..'f' || this in 'A'..'F'
    }
}
