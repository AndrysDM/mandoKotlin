package com.mando.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mando.app.data.Colors

@Composable
fun FaceButton(
    label: String,
    size: Dp,
    color: Color = Color(Colors.primary),
    active: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val r = w / 2

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (active) Color(Colors.primary).copy(alpha = 0.6f) else Color(0xFF3A3A5E),
                        Color(Colors.buttonFace),
                    ),
                    center = Offset(w * 0.4f, w * 0.4f),
                    radius = w * 0.6f,
                ),
                radius = r - 2f,
                center = Offset(w / 2, w / 2),
            )
            drawCircle(
                color = color,
                radius = r - 2f,
                center = Offset(w / 2, w / 2),
                style = Stroke(width = 2f),
            )
            // glossy highlight
            drawCircle(
                color = Color.White.copy(alpha = 0.05f),
                radius = r - 4f,
                center = Offset(w / 2, w / 2 - 1f),
            )
        }
        Text(
            text = label,
            color = if (active) Color.White else color,
            fontSize = (size.value * 0.30f).sp,
            fontWeight = FontWeight.Bold,
        )
    }
}
