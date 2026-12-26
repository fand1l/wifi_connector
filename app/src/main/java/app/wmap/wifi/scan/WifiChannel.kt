package app.wmap.wifi.scan

enum class WifiBand { GHZ_2_4, GHZ_5, GHZ_6 }

data class WifiChannel(val band: WifiBand, val number: Int) {
    companion object {
        fun fromFrequency(mhz: Int): WifiChannel? = when (mhz) {
            2484 -> WifiChannel(WifiBand.GHZ_2_4, 14)
            in 2412..2472 -> WifiChannel(WifiBand.GHZ_2_4, (mhz - 2407) / 5)
            in 5160..5885 -> WifiChannel(WifiBand.GHZ_5, (mhz - 5000) / 5)
            5935 -> WifiChannel(WifiBand.GHZ_6, 2)
            in 5955..7115 -> WifiChannel(WifiBand.GHZ_6, (mhz - 5950) / 5)
            else -> null
        }
    }
}
