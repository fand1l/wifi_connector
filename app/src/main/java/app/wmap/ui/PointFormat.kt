package app.wmap.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.wmap.R
import app.wmap.wifi.Security
import app.wmap.wifi.Ssid
import app.wmap.wifi.scan.AccessPoint
import app.wmap.wifi.scan.WifiBand

@Composable
fun Ssid.label(): String = if (isHidden) stringResource(R.string.networks_hidden) else text

@Composable
fun AccessPoint.channelLabel(): String {
    val channel = channel ?: return stringResource(R.string.point_frequency, frequencyMhz)
    val band = when (channel.band) {
        WifiBand.GHZ_2_4 -> R.string.band_2_4
        WifiBand.GHZ_5 -> R.string.band_5
        WifiBand.GHZ_6 -> R.string.band_6
    }
    return stringResource(R.string.point_channel, stringResource(band), channel.number)
}

@Composable
fun Security.label(): String = stringResource(
    when (this) {
        Security.OPEN -> R.string.security_open
        Security.OWE -> R.string.security_owe
        Security.WPA2 -> R.string.security_wpa2
        Security.WPA3 -> R.string.security_wpa3
        Security.UNSUPPORTED -> R.string.security_unsupported
    },
)

@Composable
fun ageLabel(ageMs: Long): String {
    val seconds = (ageMs / 1000).toInt()
    return when {
        seconds < 5 -> stringResource(R.string.age_now)
        seconds < 60 -> stringResource(R.string.age_seconds, seconds)
        else -> stringResource(R.string.age_minutes, seconds / 60)
    }
}
