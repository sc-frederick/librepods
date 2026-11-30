package me.kavishdevar.librepods.core.bluetooth.aacp

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import java.nio.ByteBuffer

class RelayMessageTest {
    private val self = "AA:BB:CC:DD:EE:FF"
    private val target = "11:22:33:44:55:66"

    /** The hand-built "new device" message, which was already valid OPACK. */
    private fun legacyNewDevicePayload(): ByteArray {
        val buffer = ByteBuffer.allocate(116)
        buffer.put(target.split(":").map { it.toInt(16).toByte() }.toByteArray().reversedArray())
        buffer.put(byteArrayOf(0x6C, 0x00))
        buffer.put(byteArrayOf(0x01, 0xE5.toByte(), 0x4A))
        buffer.put("playingApp".toByteArray())
        buffer.put(0x42)
        buffer.put("NA".toByteArray())
        buffer.put(0x52)
        buffer.put("hostStreamingState".toByteArray())
        buffer.put(0x42)
        buffer.put("NO".toByteArray())
        buffer.put(0x49)
        buffer.put("btAddress".toByteArray())
        buffer.put(0x51)
        buffer.put(self.toByteArray())
        buffer.put(0x46)
        buffer.put("btName".toByteArray())
        buffer.put(0x47)
        buffer.put("Android".toByteArray())
        buffer.put(0x58)
        buffer.put("otherDevice".toByteArray())
        buffer.put("AudioCategory".toByteArray())
        buffer.put(byteArrayOf(0x30, 0x64))
        return buffer.array()
    }

    @Test
    fun idleMessageMatchesKnownGoodEncoding() {
        assertArrayEquals(
            legacyNewDevicePayload(),
            RelayMessage.mediaInformation(self, target, streamingState = false)
        )
    }

    @Test
    fun streamingMessageEncodesYesWithItsOwnLength() {
        val payload = RelayMessage.mediaInformation(self, target, streamingState = true)
        val yes = byteArrayOf(0x43) + "YES".toByteArray()
        val index = payload.toList().windowed(yes.size).indexOf(yes.toList())
        assert(index > 0) { "\"YES\" must be prefixed with a 3-byte string tag" }
        // btName must carry a string tag too
        val btName = byteArrayOf(0x46) + "btName".toByteArray() + byteArrayOf(0x47) + "Android".toByteArray()
        assert(payload.toList().windowed(btName.size).contains(btName.toList()))
        // 301 is a little-endian int16
        assertArrayEquals(byteArrayOf(0x31, 0x2D, 0x01), payload.copyOfRange(payload.size - 3, payload.size))
    }

    @Test
    fun lengthFieldMatchesBody() {
        val payload = RelayMessage.mediaInformation(self, target, streamingState = true)
        val length = (payload[6].toInt() and 0xFF) or ((payload[7].toInt() and 0xFF) shl 8)
        assertEquals(payload.size - 8, length)
    }

    @Test
    fun opackIntegers() {
        assertArrayEquals(byteArrayOf(0x08), RelayMessage.opack(0))
        assertArrayEquals(byteArrayOf(0x2F), RelayMessage.opack(39))
        assertArrayEquals(byteArrayOf(0x30, 0x64), RelayMessage.opack(100))
        assertArrayEquals(byteArrayOf(0x31, 0x2D, 0x01), RelayMessage.opack(301))
    }
}
