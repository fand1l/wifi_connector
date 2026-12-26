package app.wmap.wifi

enum class Security(val needsPassphrase: Boolean, val isSupported: Boolean = true) {
    OPEN(needsPassphrase = false),
    OWE(needsPassphrase = false),
    WPA2(needsPassphrase = true),
    WPA3(needsPassphrase = true),
    UNSUPPORTED(needsPassphrase = false, isSupported = false),
    ;

    companion object {
        /** Reads `ScanResult.capabilities`, e.g. `[RSN-PSK+SAE-CCMP][ESS]`. */
        fun fromCapabilities(capabilities: String): Security = when {
            "EAP" in capabilities || "WEP" in capabilities || "WAPI" in capabilities -> UNSUPPORTED
            // In transition mode the system stores WPA2 and adds WPA3 to the same profile itself.
            "PSK" in capabilities -> WPA2
            "SAE" in capabilities -> WPA3
            // An open network that only advertises its hidden OWE twin.
            "OWE_TRANSITION" in capabilities -> OPEN
            "OWE" in capabilities -> OWE
            "RSN" in capabilities || "WPA" in capabilities -> UNSUPPORTED
            else -> OPEN
        }
    }
}
