package com.mando.server.gamepad

import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.Structure
import java.io.File

interface ViGEmClient : Library {

    fun vigem_alloc(): Pointer
    fun vigem_free(vigem: Pointer)

    fun vigem_connect(vigem: Pointer): Int
    fun vigem_disconnect(vigem: Pointer)

    fun vigem_target_x360_alloc(): Pointer
    fun vigem_target_free(target: Pointer)

    fun vigem_target_add(vigem: Pointer, target: Pointer): Int
    fun vigem_target_remove(vigem: Pointer, target: Pointer): Int

    fun vigem_target_x360_update(vigem: Pointer, target: Pointer, report: XUSBReport): Int

    open class XUSBReport : Structure() {
        @JvmField var wButtons: Short = 0
        @JvmField var bLeftTrigger: Byte = 0
        @JvmField var bRightTrigger: Byte = 0
        @JvmField var sThumbLX: Short = 0
        @JvmField var sThumbLY: Short = 0
        @JvmField var sThumbRX: Short = 0
        @JvmField var sThumbRY: Short = 0

        override fun getFieldOrder(): List<String> = listOf(
            "wButtons", "bLeftTrigger", "bRightTrigger",
            "sThumbLX", "sThumbLY", "sThumbRX", "sThumbRY"
        )

        class ByValue : XUSBReport(), Structure.ByValue
    }

    companion object {
        const val VIGEM_ERROR_NONE = 0x20000000

        private const val DLL_RESOURCE = "/win64/ViGEmClient.dll"

        fun load(): ViGEmClient {
            val dir = File(System.getProperty("java.io.tmpdir"), "mando-vigem")
            dir.mkdirs()
            val dll = File(dir, "ViGEmClient.dll")
            if (!dll.exists()) {
                val resource = ViGEmClient::class.java.getResourceAsStream(DLL_RESOURCE)
                    ?: throw IllegalStateException(
                        "ViGEmClient.dll not found in server resources. " +
                            "Copy win64/ViGEmClient.dll into server/src/main/resources/win64/"
                    )
                resource.use { input ->
                    dll.outputStream().use { output -> input.copyTo(output) }
                }
            }
            System.setProperty("jna.library.path", dll.parent)
            return Native.load("ViGEmClient", ViGEmClient::class.java)
        }
    }
}
