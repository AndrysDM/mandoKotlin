package com.mando.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mando.app.data.Colors
import com.mando.app.data.Constants
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

internal enum class Zone {
    Lstick, Rstick, LT, RT, LB, RB, DPad,
    Sel, Guide, Start, A, B, X, Y
}

private data class ZoneRect(val x: Float, val y: Float, val w: Float, val h: Float) {
    fun contains(lx: Float, ly: Float): Boolean =
        lx >= x && lx <= x + w && ly >= y && ly <= y + h
}

private val nameToApi: Map<Zone, String> = mapOf(
    Zone.Sel to "back",
    Zone.Guide to "guide",
    Zone.Start to "start",
    Zone.LB to "lb",
    Zone.RB to "rb",
    Zone.Y to "y",
    Zone.X to "x",
    Zone.B to "b",
    Zone.A to "a",
)

internal data class StickPos(val x: Float, val y: Float)

interface GamepadCallbacks {
    fun onLeftStick(x: Float, y: Float)
    fun onRightStick(x: Float, y: Float)
    fun onButton(name: String, pressed: Boolean)
    fun onDPad(up: Boolean, down: Boolean, left: Boolean, right: Boolean)
    fun onLT(value: Float)
    fun onRT(value: Float)
}

@Composable
fun GamepadLayout(
    connected: Boolean,
    ping: Int,
    packetsPerSecond: Int,
    onOpenSettings: () -> Unit,
    onShowConnection: () -> Unit,
    callbacks: GamepadCallbacks,
) {
    val stickSize = Constants.STICK_RADIUS * 2
    val dpadSize = stickSize * 0.85f
    val faceButtonSize = stickSize * 0.38f
    val shoulderWidth = stickSize * 0.75f
    val shoulderHeight = stickSize * 0.3f
    val triggerWidth = stickSize * 0.55f
    val triggerHeight = stickSize * 0.55f

    val zoneRects = remember { mutableStateMapOf<Zone, ZoneRect>() }
    val touchToZone = remember { mutableStateMapOf<Long, Zone>() }
    val activeTouches = remember { mutableStateMapOf<Long, Boolean>() }
    val pressedButtons = remember { mutableStateMapOf<String, Boolean>() }
    val leftKnob = remember { mutableStateOf(StickPos(0f, 0f)) }
    val rightKnob = remember { mutableStateOf(StickPos(0f, 0f)) }
    val ltFill = remember { mutableStateOf(0f) }
    val rtFill = remember { mutableStateOf(0f) }

    val releaseAll = {
        pressedButtons.keys.forEach { callbacks.onButton(it, false) }
        pressedButtons.clear()
        callbacks.onLeftStick(0f, 0f)
        callbacks.onRightStick(0f, 0f)
        callbacks.onLT(0f)
        callbacks.onRT(0f)
        callbacks.onDPad(false, false, false, false)
        leftKnob.value = StickPos(0f, 0f)
        rightKnob.value = StickPos(0f, 0f)
        ltFill.value = 0f
        rtFill.value = 0f
        activeTouches.clear()
        touchToZone.clear()
    }

    val getStick: (Zone, Float, Float) -> StickPos? = getStick@{ zone, lx, ly ->
        val rect = zoneRects[zone] ?: return@getStick null
        val cx = rect.x + rect.w / 2
        val cy = rect.y + rect.h / 2
        val r = min(rect.w, rect.h) / 2 * 0.9f
        val dx = lx - cx
        val dy = ly - cy
        val dist = sqrt(dx * dx + dy * dy)
        val clamped = min(dist, r)
        val angle = atan2(dy, dx)
        val x = if (clamped > 0) (cos(angle) * clamped) / r else 0f
        val y = if (clamped > 0) (sin(angle) * clamped) / r else 0f
        StickPos(x.coerceIn(-1f, 1f), y.coerceIn(-1f, 1f))
    }

    val getTrigger: (Zone, Float) -> Float? = getTrigger@{ zone, ly ->
        val rect = zoneRects[zone] ?: return@getTrigger null
        (1f - ((ly - rect.y) / rect.h)).coerceIn(0f, 1f)
    }

    val getDPadDir: (Float, Float) -> Unit = getDPadDir@{ lx, ly ->
        val rect = zoneRects[Zone.DPad] ?: return@getDPadDir
        val cx = rect.x + rect.w / 2
        val cy = rect.y + rect.h / 2
        val dx = lx - cx
        val dy = ly - cy
        val dirs = arrayOf(false, false, false, false)
        if (kotlin.math.abs(dx) > kotlin.math.abs(dy)) {
            dirs[if (dx > 0) 3 else 2] = true
        } else {
            dirs[if (dy > 0) 1 else 0] = true
        }
        callbacks.onDPad(dirs[0], dirs[1], dirs[2], dirs[3])
    }

    val findZone: (Float, Float) -> Zone? = { lx, ly ->
        zoneRects.entries.firstOrNull { (_, rect) -> rect.contains(lx, ly) }?.key
    }

    val applyZoneStart: (Zone, Float, Float) -> Unit = applyZoneStart@{ zone, lx, ly ->
        when (zone) {
            Zone.Lstick, Zone.Rstick -> {
                val pos = getStick(zone, lx, ly) ?: return@applyZoneStart
                if (zone == Zone.Lstick) {
                    leftKnob.value = pos
                    callbacks.onLeftStick(pos.x, -pos.y)
                } else {
                    rightKnob.value = pos
                    callbacks.onRightStick(pos.x, -pos.y)
                }
            }
            Zone.LT, Zone.RT -> {
                val fill = getTrigger(zone, ly) ?: return@applyZoneStart
                if (zone == Zone.LT) { ltFill.value = fill; callbacks.onLT(fill) }
                else { rtFill.value = fill; callbacks.onRT(fill) }
            }
            Zone.DPad -> getDPadDir(lx, ly)
            else -> {
                val api = nameToApi[zone] ?: return@applyZoneStart
                pressedButtons[api] = true
                callbacks.onButton(api, true)
            }
        }
    }

    val applyZoneMove: (Zone, Float, Float) -> Unit = applyZoneMove@{ zone, lx, ly ->
        when (zone) {
            Zone.Lstick, Zone.Rstick -> {
                val pos = getStick(zone, lx, ly) ?: return@applyZoneMove
                if (zone == Zone.Lstick) {
                    leftKnob.value = pos
                    callbacks.onLeftStick(pos.x, -pos.y)
                } else {
                    rightKnob.value = pos
                    callbacks.onRightStick(pos.x, -pos.y)
                }
            }
            Zone.LT, Zone.RT -> {
                val fill = getTrigger(zone, ly) ?: return@applyZoneMove
                if (zone == Zone.LT) { ltFill.value = fill; callbacks.onLT(fill) }
                else { rtFill.value = fill; callbacks.onRT(fill) }
            }
            Zone.DPad -> getDPadDir(lx, ly)
            else -> {}
        }
    }

    val releaseZone: (Zone) -> Unit = releaseZone@{ zone ->
        when (zone) {
            Zone.Lstick -> { leftKnob.value = StickPos(0f, 0f); callbacks.onLeftStick(0f, 0f) }
            Zone.Rstick -> { rightKnob.value = StickPos(0f, 0f); callbacks.onRightStick(0f, 0f) }
            Zone.LT -> { ltFill.value = 0f; callbacks.onLT(0f) }
            Zone.RT -> { rtFill.value = 0f; callbacks.onRT(0f) }
            Zone.DPad -> callbacks.onDPad(false, false, false, false)
            else -> {
                val api = nameToApi[zone] ?: return@releaseZone
                pressedButtons.remove(api)
                callbacks.onButton(api, false)
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                trackGamepadZones(
                    activeTouches,
                    touchToZone,
                    findZone,
                    applyZoneStart,
                    applyZoneMove,
                    releaseZone,
                    releaseAll,
                )
            },
    ) {
        val maxW = maxWidth.value
        val maxH = maxHeight.value
        val stickDp = stickSize.dp
        val dpadDp = dpadSize.dp

        Box(modifier = Modifier.fillMaxSize()) {
            // ---- Top row: LT / title / RT ----
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height((maxH * 0.12f).dp)
            ) {
                ZoneWrap(Zone.LT, zoneRects, Modifier.align(Alignment.TopStart)) {
                    Trigger("LT", triggerWidth.dp, triggerHeight.dp, ltFill.value)
                }
                Column(
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("MANDO", color = Color(Colors.textSecondary).copy(alpha = 0.5f), fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, letterSpacing = 4.sp)
                    Text(Constants.APP_VERSION, color = Color(Colors.textSecondary).copy(alpha = 0.3f), fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                }
                ZoneWrap(Zone.RT, zoneRects, Modifier.align(Alignment.TopEnd)) {
                    Trigger("RT", triggerWidth.dp, triggerHeight.dp, rtFill.value)
                }
            }

            // ---- Shoulder row: LB / RB ----
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height((maxH * 0.07f).dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
            ) {
                ZoneWrap(Zone.LB, zoneRects) {
                    ShoulderButton("LB", shoulderWidth.dp, shoulderHeight.dp, pressedButtons["lb"] == true)
                }
                Spacer(modifier = Modifier.width(40.dp))
                ZoneWrap(Zone.RB, zoneRects) {
                    ShoulderButton("RB", shoulderWidth.dp, shoulderHeight.dp, pressedButtons["rb"] == true)
                }
            }

            // ---- Main area ----
            Row(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp)) {
                // Left section
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ZoneWrap(Zone.Lstick, zoneRects) {
                        AnalogStick(stickDp, leftKnob.value.x, leftKnob.value.y)
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                    ZoneWrap(Zone.DPad, zoneRects) {
                        DPad(dpadDp)
                    }
                }

                // Center section
                Column(
                    modifier = Modifier.width((maxW * 0.2f).dp).fillMaxHeight(),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ZoneWrap(Zone.Sel, zoneRects) {
                            SmallCenterButton("Sel", pressedButtons["back"] == true)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        ZoneWrap(Zone.Guide, zoneRects) {
                            GuideButton(pressedButtons["guide"] == true)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        ZoneWrap(Zone.Start, zoneRects) {
                            SmallCenterButton("Sta", pressedButtons["start"] == true)
                        }
                    }
                }

                // Right section
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp),
                    ) {
                        Row {
                            Spacer(modifier = Modifier.width(faceButtonSize.dp))
                            ZoneWrap(Zone.Y, zoneRects) {
                                FaceButton("Y", faceButtonSize.dp, Color(0xFFFFD700), pressedButtons["y"] == true)
                            }
                            Spacer(modifier = Modifier.width(faceButtonSize.dp))
                        }
                        Row {
                            ZoneWrap(Zone.X, zoneRects) {
                                FaceButton("X", faceButtonSize.dp, Color(0xFF4A90D9), pressedButtons["x"] == true)
                            }
                            Spacer(modifier = Modifier.width(faceButtonSize.dp * 1.3f))
                            ZoneWrap(Zone.B, zoneRects) {
                                FaceButton("B", faceButtonSize.dp, Color(0xFFE74C3C), pressedButtons["b"] == true)
                            }
                        }
                        Row {
                            Spacer(modifier = Modifier.width(faceButtonSize.dp))
                            ZoneWrap(Zone.A, zoneRects) {
                                FaceButton("A", faceButtonSize.dp, Color(0xFF2ECC71), pressedButtons["a"] == true)
                            }
                            Spacer(modifier = Modifier.width(faceButtonSize.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                    ZoneWrap(Zone.Rstick, zoneRects) {
                        AnalogStick(stickDp, rightKnob.value.x, rightKnob.value.y)
                    }
                }
            }

            // Settings button
            androidx.compose.material3.TextButton(
                onClick = onOpenSettings,
                modifier = Modifier.align(Alignment.TopEnd).offset(x = 0.dp, y = (maxH * 0.12f).dp),
            ) {
                Text("⚙", fontSize = 16.sp, color = Color(Colors.textSecondary))
            }

            // Status overlay
            StatusOverlay(
                ping = ping,
                packetsPerSecond = packetsPerSecond,
                connected = connected,
                modifier = Modifier.align(Alignment.TopCenter),
            )

            // Reconnect banner
            if (!connected) {
                androidx.compose.material3.TextButton(
                    onClick = onShowConnection,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(20.dp),
                ) {
                    Text(
                        "● Disconnected — Tap to reconnect",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }
        }
    }
}

@Composable
private fun ZoneWrap(
    zone: Zone,
    zoneRects: androidx.compose.runtime.snapshots.SnapshotStateMap<Zone, ZoneRect>,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                val rect = ZoneRect(
                    coords.positionInRoot().x,
                    coords.positionInRoot().y,
                    coords.size.width.toFloat(),
                    coords.size.height.toFloat(),
                )
                zoneRects[zone] = rect
            }
    ) {
        content()
    }
}

@Composable
private fun SmallCenterButton(label: String, active: Boolean) {
    Box(
        modifier = Modifier
            .size(width = 36.dp, height = 24.dp)
            .background(
                color = if (active) Color(Colors.primary) else Color(Colors.buttonFace),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(6.dp),
            )
            .border(
                width = 1.dp,
                color = if (active) Color(Colors.primary) else Color(Colors.buttonBorder),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(6.dp),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Color(Colors.textSecondary), fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun GuideButton(active: Boolean) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .background(
                color = if (active) Color(Colors.primary) else Color(Colors.buttonFace),
                shape = androidx.compose.foundation.shape.CircleShape,
            )
            .border(
                width = 1.5.dp,
                color = if (active) Color(Colors.primary) else Color(Colors.textSecondary),
                shape = androidx.compose.foundation.shape.CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .background(
                    color = if (active) Color.White else Color(Colors.primary),
                    shape = androidx.compose.foundation.shape.CircleShape,
                )
        )
    }
}
