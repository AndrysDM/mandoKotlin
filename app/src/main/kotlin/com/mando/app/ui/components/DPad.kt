package com.mando.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import com.mando.app.data.Colors

@Composable
fun DPad(
    size: Dp,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.size(size)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2
            val cy = h / 2
            val armWidth = w * 0.26f
            val armLength = h * 0.38f
            val centerSize = minOf(w, h) * 0.18f
            val triSize = minOf(w, h) * 0.22f

            // Vertical arm
            drawRoundRect(
                color = Color(Colors.dpadBackground),
                topLeft = Offset(cx - armWidth / 2, cy - armLength),
                size = Size(armWidth, armLength * 2),
                cornerRadius = CornerRadius(4f, 4f),
            )
            // Horizontal arm
            drawRoundRect(
                color = Color(Colors.dpadBackground),
                topLeft = Offset(cx - armLength, cy - armWidth / 2),
                size = Size(armLength * 2, armWidth),
                cornerRadius = CornerRadius(4f, 4f),
            )
            // Center
            drawRoundRect(
                color = Color(Colors.accent),
                topLeft = Offset(cx - centerSize / 2, cy - centerSize / 2),
                size = Size(centerSize, centerSize),
                cornerRadius = CornerRadius(3f, 3f),
                alpha = 0.3f,
            )

            // Arrows
            drawArrow(cx, cy - armLength + triSize * 0.45f, triSize, "up")
            drawArrow(cx, cy + armLength - triSize * 0.55f, triSize, "down")
            drawArrow(cx - armLength + triSize * 0.45f, cy, triSize, "left")
            drawArrow(cx + armLength - triSize * 0.55f, cy, triSize, "right")
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawArrow(
    cx: Float,
    cy: Float,
    size: Float,
    dir: String,
) {
    val path = Path()
    val color = Color(Colors.textSecondary)
    val alpha = 0.4f
    when (dir) {
        "up" -> {
            path.moveTo(cx + size / 2, cy + size)
            path.lineTo(cx + size / 2, cy + size * 0.55f)
            path.lineTo(cx, cy + size * 0.55f)
            path.lineTo(cx + size / 2, cy)
            path.close()
        }
        "down" -> {
            path.moveTo(cx + size / 2, cy)
            path.lineTo(cx + size / 2, cy + size * 0.45f)
            path.lineTo(cx, cy + size * 0.45f)
            path.lineTo(cx + size / 2, cy + size)
            path.close()
        }
        "left" -> {
            path.moveTo(cx + size, cy + size / 2)
            path.lineTo(cx + size * 0.55f, cy + size / 2)
            path.lineTo(cx + size * 0.55f, cy)
            path.lineTo(cx, cy + size / 2)
            path.close()
        }
        "right" -> {
            path.moveTo(cx, cy + size / 2)
            path.lineTo(cx + size * 0.45f, cy + size / 2)
            path.lineTo(cx + size * 0.45f, cy)
            path.lineTo(cx + size, cy + size / 2)
            path.close()
        }
    }
    drawPath(path = path, color = color, alpha = alpha)
}
