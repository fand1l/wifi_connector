package app.wmap.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp

private const val BARS = 4

fun signalBars(rssiDbm: Int): Int = when {
    rssiDbm >= -55 -> 4
    rssiDbm >= -67 -> 3
    rssiDbm >= -78 -> 2
    else -> 1
}

/** Always shown next to the dBm value, which is what screen readers get. */
@Composable
fun SignalBars(rssiDbm: Int, modifier: Modifier = Modifier) {
    val active = MaterialTheme.colorScheme.primary
    val inactive = MaterialTheme.colorScheme.outlineVariant
    val level = signalBars(rssiDbm)
    Canvas(modifier.size(24.dp)) {
        val barWidth = size.width / (BARS * 1.5f - 0.5f)
        repeat(BARS) { index ->
            val height = size.height * (index + 1) / BARS
            drawRoundRect(
                color = if (index < level) active else inactive,
                topLeft = Offset(index * barWidth * 1.5f, size.height - height),
                size = Size(barWidth, height),
                cornerRadius = CornerRadius(barWidth / 2),
            )
        }
    }
}
