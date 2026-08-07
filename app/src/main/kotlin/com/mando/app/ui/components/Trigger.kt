package com.mando.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import com.mando.app.data.Colors

@Composable
fun Trigger(
    label: String,
    width: Dp,
    height: Dp,
    fill: Float,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.size(width, height)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val fillHeight = h * fill.coerceIn(0f, 1f)

            drawRoundRect(
                color = Color(Colors.triggerTrack),
                topLeft = Offset.Zero,
                size = Size(w, h),
                cornerRadius = CornerRadius(8f, 8f),
            )
            drawRoundRect(
                color = Color(Colors.buttonBorder),
                topLeft = Offset.Zero,
                size = Size(w, h),
                cornerRadius = CornerRadius(8f, 8f),
                style = Stroke(width = 1.5f),
            )

            if (fillHeight > 0.5f) {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(Colors.primary), Color(Colors.accent)),
                        startY = h - fillHeight,
                        endY = h,
                    ),
                    topLeft = Offset(0f, h - fillHeight),
                    size = Size(w, fillHeight),
                    cornerRadius = CornerRadius(8f, 8f),
                )
            }
        }
        Text(
            text = label,
            color = Color(Colors.text),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}
