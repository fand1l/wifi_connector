package app.wmap.ui.kit.glass

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.wmap.ui.signalBars

private const val SPOKES = 8

/** Eight fading spokes, like the activity indicator of iOS. */
@Composable
fun Spinner(size: Dp = 24.dp) {
    val color = LocalContentColor.current
    val turn by rememberInfiniteTransition("spinner").animateFloat(
        0f, SPOKES.toFloat(), infiniteRepeatable(tween(800, easing = LinearEasing)), "turn",
    )
    Canvas(Modifier.size(size)) {
        val width = this.size.width * 0.1f
        repeat(SPOKES) { spoke ->
            val age = (turn.toInt() - spoke + SPOKES) % SPOKES
            rotate(360f / SPOKES * spoke) {
                drawLine(
                    color,
                    start = Offset(center.x, this.size.height * 0.08f),
                    end = Offset(center.x, this.size.height * 0.3f),
                    strokeWidth = width,
                    cap = StrokeCap.Round,
                    alpha = 1f - 0.8f * age / SPOKES,
                )
            }
        }
    }
}

/** A Wi-Fi fan with as many lit waves as the four levels of [signalBars] have. */
@Composable
fun WifiFan(rssiDbm: Int) {
    val lit = MaterialTheme.colorScheme.onSurface
    val level = signalBars(rssiDbm)
    Canvas(Modifier.size(28.dp, 21.dp)) {
        val bottom = Offset(center.x, size.height * 0.94f)
        val stroke = size.height * 0.135f
        drawCircle(lit, stroke * 0.85f, bottom - Offset(0f, stroke * 0.4f))
        repeat(3) { wave ->
            val radius = size.height * (0.33f + 0.27f * wave)
            drawArc(
                color = lit,
                startAngle = 225f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = bottom - Offset(radius, radius),
                size = Size(radius * 2, radius * 2),
                alpha = if (wave < level - 1) 1f else 0.22f,
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
    }
}
