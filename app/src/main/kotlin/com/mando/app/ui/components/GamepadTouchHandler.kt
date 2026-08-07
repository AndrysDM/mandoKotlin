package com.mando.app.ui.components

import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope

/**
 * Multi-touch zone tracker replicating the React Native GamepadLayout touch handling.
 * Each pointer is assigned to the zone under its down position; moves/ups are routed
 * to that zone regardless of where the finger drifts.
 */
internal suspend fun PointerInputScope.trackGamepadZones(
    activeTouches: SnapshotStateMap<Long, Boolean>,
    touchToZone: SnapshotStateMap<Long, Zone>,
    findZone: (Float, Float) -> Zone?,
    applyZoneStart: (Zone, Float, Float) -> Unit,
    applyZoneMove: (Zone, Float, Float) -> Unit,
    releaseZone: (Zone) -> Unit,
    releaseAll: () -> Unit,
) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Main)
            for (change in event.changes) {
                val id = change.id.value
                val pressed = change.pressed
                val lx = change.position.x
                val ly = change.position.y

                when {
                    pressed && id !in activeTouches -> {
                        val zone = findZone(lx, ly)
                        if (zone != null) {
                            activeTouches[id] = true
                            touchToZone[id] = zone
                            applyZoneStart(zone, lx, ly)
                        }
                    }
                    !pressed && id in activeTouches -> {
                        activeTouches.remove(id)
                        val zone = touchToZone.remove(id)
                        if (zone != null) releaseZone(zone)
                        if (activeTouches.isEmpty()) {
                            releaseAll()
                        }
                    }
                    pressed && id in activeTouches -> {
                        val zone = touchToZone[id]
                        if (zone != null) applyZoneMove(zone, lx, ly)
                    }
                }
                change.consume()
            }
        }
    }
}
