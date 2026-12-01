package me.kavishdevar.librepods.core.bluetooth.ble

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.seconds

class LastSeenAfterRestartTest {
    private val now = 1_000_000L

    @Test
    fun freshDeviceGetsAFullTimeoutUnderTheNewScan() {
        // Seen 8 s ago under the screen-off scan (30 s timeout); the screen-on scan times out
        // after 5 s, so without the refresh the device would be dropped before its first batch.
        assertEquals(now, lastSeenAfterRestart(now - 8_000, now, previousTimeout = 30.seconds))
    }

    @Test
    fun timedOutDeviceStaysTimedOut() {
        // Gone for a minute: the checker already set it DISCONNECTED. Turning the screen on
        // restarts the scan; the device must not become a takeover candidate again.
        val lastSeen = now - 60_000
        assertEquals(lastSeen, lastSeenAfterRestart(lastSeen, now, previousTimeout = 5.seconds))
    }

    @Test
    fun deviceJustPastTheOldTimeoutIsNotRevived() {
        val lastSeen = now - 5_001
        assertEquals(lastSeen, lastSeenAfterRestart(lastSeen, now, previousTimeout = 5.seconds))
    }

    @Test
    fun neverSeenStaysNeverSeen() {
        assertEquals(0L, lastSeenAfterRestart(0L, now, previousTimeout = 30.seconds))
    }
}
