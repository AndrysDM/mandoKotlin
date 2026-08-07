package com.mando.app.data

import java.nio.ByteBuffer
import java.nio.ByteOrder

object BinaryProtocol {
    fun serializePacket(packet: Packet): ByteArray {
        val buffer = ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN)

        var buttonByte = 0
        if (packet.buttons.a) buttonByte = buttonByte or 0x01
        if (packet.buttons.b) buttonByte = buttonByte or 0x02
        if (packet.buttons.x) buttonByte = buttonByte or 0x04
        if (packet.buttons.y) buttonByte = buttonByte or 0x08
        if (packet.buttons.lb) buttonByte = buttonByte or 0x10
        if (packet.buttons.rb) buttonByte = buttonByte or 0x20
        if (packet.buttons.back) buttonByte = buttonByte or 0x40
        if (packet.buttons.start) buttonByte = buttonByte or 0x80

        var buttonByte2 = 0
        if (packet.buttons.guide) buttonByte2 = buttonByte2 or 0x01
        if (packet.buttons.dpad_up) buttonByte2 = buttonByte2 or 0x02
        if (packet.buttons.dpad_down) buttonByte2 = buttonByte2 or 0x04
        if (packet.buttons.dpad_left) buttonByte2 = buttonByte2 or 0x08
        if (packet.buttons.dpad_right) buttonByte2 = buttonByte2 or 0x10

        buffer.put(buttonByte.toByte())
        buffer.put(buttonByte2.toByte())
        buffer.putShort(Math.round(packet.leftStick.x * 32767).toShort())
        buffer.putShort(Math.round(packet.leftStick.y * 32767).toShort())
        buffer.putShort(Math.round(packet.rightStick.x * 32767).toShort())
        buffer.putShort(Math.round(packet.rightStick.y * 32767).toShort())
        buffer.put(Math.round(packet.lt * 255).toByte())
        buffer.put(Math.round(packet.rt * 255).toByte())

        return buffer.array()
    }

    fun deserializePacket(data: ByteArray): Packet {
        val buffer = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
        val buttonByte = buffer.get().toInt() and 0xFF
        val buttonByte2 = buffer.get().toInt() and 0xFF

        return Packet(
            buttons = GamepadButtons(
                a = buttonByte and 0x01 != 0,
                b = buttonByte and 0x02 != 0,
                x = buttonByte and 0x04 != 0,
                y = buttonByte and 0x08 != 0,
                lb = buttonByte and 0x10 != 0,
                rb = buttonByte and 0x20 != 0,
                back = buttonByte and 0x40 != 0,
                start = buttonByte and 0x80 != 0,
                guide = buttonByte2 and 0x01 != 0,
                dpad_up = buttonByte2 and 0x02 != 0,
                dpad_down = buttonByte2 and 0x04 != 0,
                dpad_left = buttonByte2 and 0x08 != 0,
                dpad_right = buttonByte2 and 0x10 != 0,
            ),
            leftStick = StickState(
                buffer.short / 32767f,
                buffer.short / 32767f,
            ),
            rightStick = StickState(
                buffer.short / 32767f,
                buffer.short / 32767f,
            ),
            lt = (buffer.get().toInt() and 0xFF) / 255f,
            rt = (buffer.get().toInt() and 0xFF) / 255f,
        )
    }
}
