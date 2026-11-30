/*
    LibrePods - AirPods liberated from Apple’s ecosystem
    Copyright (C) 2025 LibrePods contributors

    This program is free software: you can redistribute it and/or modify
    it under the terms of the GNU General Public License as published by
    the Free Software Foundation, either version 3 of the License, or
    any later version.

    This program is distributed in the hope that it will be useful,
    but WITHOUT ANY WARRANTY; without even the implied warranty of
    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
    GNU General Public License for more details.

    You should have received a copy of the GNU General Public License
    along with this program.  If not, see <https://www.gnu.org/licenses/>.
*/

package me.kavishdevar.librepods.core.bluetooth.aacp

/**
 * Smart Routing relay messages, forwarded by the AirPods to the other connected device.
 *
 * macOS drops a message it cannot parse as OPACK ("Unable to decode relay message") and keeps
 * the last state it did understand, so messages are encoded rather than assembled by hand, and
 * mirror what macOS itself sends, keys included.
 */
internal object RelayMessage {

    /** SMART_ROUTING payload: reversed target MAC, little-endian body length, then the body. */
    fun payload(targetMacAddress: String, message: Map<String, Any>): ByteArray {
        val body = byteArrayOf(0x01) + opack(message)
        return targetMacAddress.split(":").map { it.toInt(16).toByte() }.toByteArray().reversedArray() +
            byteArrayOf(body.size.toByte(), (body.size shr 8).toByte()) +
            body
    }

    /** The audio state the other connected device arbitrates against. */
    fun mediaInformation(
        selfMacAddress: String,
        targetMacAddress: String,
        streamingState: Boolean,
    ): ByteArray = payload(
        targetMacAddress, linkedMapOf(
            // hardcoding the package name for now, no way to get it reliably
            "playingApp" to if (streamingState) "com.google.ios.youtube" else "NA",
            "hostStreamingState" to if (streamingState) "YES" else "NO",
            "btAddress" to selfMacAddress,
            // if set to iPad, shows "Moved to iPad", but most likely we're running on a phone.
            // setting to anything else of the same length will show iPhone instead.
            "btName" to "Android",
            // macOS reports 100 when idle, 201 for system sounds and 301 for media, and will not
            // take the AirPods from a device reporting a higher category than its own
            "otherDeviceAudioCategory" to if (streamingState) 301 else 100
        )
    )

    /** The subset of Apple's OPACK encoding that relay messages use. */
    fun opack(value: Any): ByteArray = when (value) {
        is Boolean -> byteArrayOf(if (value) 0x01 else 0x02)
        is Int -> when (value) {
            in 0..39 -> byteArrayOf((0x08 + value).toByte())
            in Byte.MIN_VALUE..Byte.MAX_VALUE -> byteArrayOf(0x30, value.toByte())
            in Short.MIN_VALUE..Short.MAX_VALUE -> byteArrayOf(0x31, value.toByte(), (value shr 8).toByte())
            else -> byteArrayOf(0x32) + ByteArray(4) { (value shr (8 * it)).toByte() }
        }
        is String -> value.toByteArray().let {
            when {
                it.size <= 32 -> byteArrayOf((0x40 + it.size).toByte()) + it
                it.size <= 0xFF -> byteArrayOf(0x61, it.size.toByte()) + it
                else -> throw IllegalArgumentException("string too long for a relay message")
            }
        }
        is Map<*, *> -> {
            require(value.size < 15) { "dictionary too large for a relay message" }
            value.entries.fold(byteArrayOf((0xE0 + value.size).toByte())) { bytes, (k, v) ->
                bytes + opack(k!!) + opack(v!!)
            }
        }
        else -> throw IllegalArgumentException("cannot encode ${value::class}")
    }
}
