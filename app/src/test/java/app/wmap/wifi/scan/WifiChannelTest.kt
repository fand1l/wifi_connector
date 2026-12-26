package app.wmap.wifi.scan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WifiChannelTest {
    @Test fun `frequency gives band and channel number`() {
        mapOf(
            2412 to (WifiBand.GHZ_2_4 to 1),
            2437 to (WifiBand.GHZ_2_4 to 6),
            2472 to (WifiBand.GHZ_2_4 to 13),
            2484 to (WifiBand.GHZ_2_4 to 14),
            5180 to (WifiBand.GHZ_5 to 36),
            5745 to (WifiBand.GHZ_5 to 149),
            5885 to (WifiBand.GHZ_5 to 177),
            5935 to (WifiBand.GHZ_6 to 2),
            5955 to (WifiBand.GHZ_6 to 1),
            7115 to (WifiBand.GHZ_6 to 233),
        ).forEach { (mhz, expected) ->
            val channel = WifiChannel.fromFrequency(mhz)
            assertEquals("$mhz", expected, channel?.let { it.band to it.number })
        }
    }

    @Test fun `unknown frequency has no channel`() = assertNull(WifiChannel.fromFrequency(58320))
}
