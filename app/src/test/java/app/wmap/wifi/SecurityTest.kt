package app.wmap.wifi

import org.junit.Assert.assertEquals
import org.junit.Test

class SecurityTest {
    @Test fun `capabilities map to the type cmd wifi expects`() {
        mapOf(
            "[ESS]" to Security.OPEN,
            "[ESS][WPS]" to Security.OPEN,
            "[RSN-OWE_TRANSITION-CCMP][ESS]" to Security.OPEN,
            "[RSN-OWE-CCMP][ESS]" to Security.OWE,
            "[WPA2-PSK-CCMP][RSN-PSK-CCMP][ESS]" to Security.WPA2,
            "[WPA2-PSK-CCMP][RSN-PSK+SAE-CCMP][ESS][MFPC]" to Security.WPA2,
            "[RSN-SAE-CCMP][ESS][MFPR]" to Security.WPA3,
            "[WPA2-EAP/SHA1-CCMP][RSN-EAP/SHA1-CCMP][ESS]" to Security.UNSUPPORTED,
            "[WEP][ESS]" to Security.UNSUPPORTED,
        ).forEach { (capabilities, expected) ->
            assertEquals(capabilities, expected, Security.fromCapabilities(capabilities))
        }
    }
}
