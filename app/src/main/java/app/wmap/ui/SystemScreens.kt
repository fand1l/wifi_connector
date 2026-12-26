package app.wmap.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import app.wmap.shizuku.ShizukuGate
import androidx.core.net.toUri

const val STARLINK_PACKAGE = "com.starlink.mobile"

fun Context.canOpenApp(packageName: String) =
    packageManager.getLaunchIntentForPackage(packageName) != null

fun Context.openApp(packageName: String) {
    packageManager.getLaunchIntentForPackage(packageName)?.let(::startActivity)
}

fun Context.openShizukuDownload() =
    open(Intent(Intent.ACTION_VIEW, "https://shizuku.rikka.app/download/".toUri()))

fun Context.openShizuku() = openApp(ShizukuGate.SHIZUKU_PACKAGE)

fun Context.openAppSettings() = open(
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)),
)

fun Context.openLocationSettings() = open(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))

fun Context.openWifiPanel() = open(Intent(Settings.Panel.ACTION_WIFI))

private fun Context.open(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // Nothing on this phone can show the page.
    }
}
