package com.mando.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mando.app.data.Colors

@Composable
fun SliderControl(
    label: String,
    value: Float,
    min: Float,
    max: Float,
    step: Float,
    onChange: (Float) -> Unit,
) {
    val percentage = ((value - min) / (max - min)) * 100f

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                color = Color(Colors.text),
                fontSize = 13.sp,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = String.format("%.2f", value),
                color = Color(Colors.primary),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Track
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .background(Color(Colors.background), RoundedCornerShape(3.dp))
        ) {
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .fillMaxWidth(percentage.coerceIn(0f, 100f) / 100f)
                    .fillMaxHeight()
                    .background(Color(Colors.accent), RoundedCornerShape(3.dp))
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End,
        ) {
            SmallStepButton("-") {
                onChange((value - step).coerceAtLeast(min))
            }
            Spacer(modifier = Modifier.width(8.dp))
            SmallStepButton("+") {
                onChange((value + step).coerceAtMost(max))
            }
        }
    }
}

@Composable
private fun SmallStepButton(text: String, onClick: () -> Unit) {
    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .size(width = 28.dp, height = 24.dp)
            .background(Color(Colors.accent), RoundedCornerShape(4.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, color = Color(Colors.text), fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}
