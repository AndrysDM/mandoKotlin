package com.mando.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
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
fun ShoulderButton(
    label: String,
    width: Dp,
    height: Dp,
    active: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.size(width, height), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height

            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF3A3A5E),
                        if (active) Color(Colors.shoulderActive) else Color(Colors.shoulderBackground),
                    ),
                ),
                topLeft = Offset.Zero,
                size = Size(w, h),
                cornerRadius = CornerRadius(8f, 8f),
            )
            drawRoundRect(
                color = Color(Colors.accent),
                topLeft = Offset.Zero,
                size = Size(w, h),
                cornerRadius = CornerRadius(8f, 8f),
                style = Stroke(width = 1.5f),
            )
        }
        Text(
            text = label,
            color = if (active) Color.White else Color(Colors.text),
            fontSize = (height.value * 0.4f).sp,
            fontWeight = FontWeight.Bold,
        )
    }
}
