package com.mando.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mando.app.data.Colors

@Composable
fun StatusOverlay(
    ping: Int,
    packetsPerSecond: Int,
    connected: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(8.dp)
                .background(
                    color = if (connected) Color(Colors.success) else Color(Colors.error),
                    shape = CircleShape,
                )
        )
        Text(
            text = "$packetsPerSecond pps | ${ping}ms",
            color = Color(Colors.textSecondary),
            fontSize = 10.sp,
            modifier = Modifier.align(Alignment.CenterEnd),
        )
    }
}
