package com.mando.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import com.mando.app.data.Colors

@Composable
fun AnalogStick(
    size: Dp,
    knobX: Float,
    knobY: Float,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.size(size)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val radius = minOf(w, h) / 2 * 0.9f
            val knobRadius = minOf(w, h) * 0.18f
            val center = Offset(w / 2, h / 2)

            // Outer track
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF2A2A4E), Color(0xFF1A1A2E)),
                    center = center,
                    radius = radius,
                ),
                radius = radius,
                center = center,
            )
            drawCircle(
                color = Color(Colors.accent),
                radius = radius + 2f,
                center = center,
                style = Stroke(width = 2f),
                alpha = 0.5f,
            )
            drawCircle(
                color = Color(Colors.accent),
                radius = radius * 0.15f,
                center = center,
                alpha = 0.3f,
            )

            // Knob
            val knobCenter = Offset(
                center.x + knobX * radius,
                center.y + knobY * radius,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFF6B7A), Color(Colors.primary)),
                    center = Offset(
                        knobCenter.x - knobRadius * 0.3f,
                        knobCenter.y - knobRadius * 0.3f,
                    ),
                    radius = knobRadius * 1.5f,
                ),
                radius = knobRadius,
                center = knobCenter,
                alpha = 0.9f,
            )
        }
    }
}

@Composable
fun StickZoneVisual(size: Dp) {
    AnalogStick(size = size, knobX = 0f, knobY = 0f)
}
