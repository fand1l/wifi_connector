package app.wmap.ui.kit.glass

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.wmap.R

/** System colours of iOS 26. Secondary text is darker than there, to stay readable. */
fun glassColors(isDark: Boolean): ColorScheme = if (isDark) {
    darkColorScheme(
        primary = Color(0xFF0091FF),
        onPrimary = Color.White,
        surface = Color.Black,
        background = Color.Black,
        onSurface = Color.White,
        onBackground = Color.White,
        onSurfaceVariant = Color(0xFFA0A0A8),
        tertiary = Color(0xFFA0A0A8),
        surfaceContainer = Color(0xFF1C1C1E),
        error = Color(0xFFFF4245),
        outline = Color(0xFF636366),
        outlineVariant = Color(0xFF3A3A3D),
    )
} else {
    lightColorScheme(
        primary = Color(0xFF0088FF),
        onPrimary = Color.White,
        surface = Color(0xFFF2F2F7),
        background = Color(0xFFF2F2F7),
        onSurface = Color.Black,
        onBackground = Color.Black,
        onSurfaceVariant = Color(0xFF6C6C72),
        tertiary = Color(0xFF6C6C72),
        surfaceContainer = Color.White,
        error = Color(0xFFFF383C),
        outline = Color(0xFFAEAEB2),
        outlineVariant = Color(0xFFDCDCE0),
    )
}

fun successColor(isDark: Boolean) = if (isDark) Color(0xFF30D158) else Color(0xFF34C759)

/** Inter stands in for San Francisco, which may be used only on Apple platforms. */
private val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

internal val BssidFont = FontFamily(Font(R.font.geist_mono_bssid))

private fun style(size: Int, line: Int, weight: FontWeight, tracking: Double) = TextStyle(
    fontFamily = Inter,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.sp,
    fontFeatureSettings = "tnum",
)

/** The iOS text styles under the closest Material names. */
val GlassTypography = Typography(
    displaySmall = style(34, 41, FontWeight.Bold, -0.8), // Large Title
    headlineMedium = style(28, 34, FontWeight.Bold, -0.6), // Title 1
    headlineSmall = style(22, 28, FontWeight.SemiBold, -0.4), // Title 2
    titleLarge = style(20, 25, FontWeight.SemiBold, -0.4), // Title 3
    titleMedium = style(17, 22, FontWeight.SemiBold, -0.4), // Headline
    titleSmall = style(15, 20, FontWeight.SemiBold, -0.25),
    bodyLarge = style(17, 22, FontWeight.Normal, -0.4), // Body
    bodyMedium = style(15, 20, FontWeight.Normal, -0.25), // Subheadline
    bodySmall = style(13, 18, FontWeight.Normal, -0.1), // Footnote
    labelLarge = style(16, 21, FontWeight.SemiBold, -0.3),
    labelMedium = style(12, 16, FontWeight.Normal, 0.0), // Caption 1
    labelSmall = style(11, 13, FontWeight.SemiBold, 0.0), // Caption 2
)
