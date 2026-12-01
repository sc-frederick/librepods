package me.kavishdevar.librepods.core.bluetooth.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.SystemClock
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import me.kavishdevar.librepods.core.bluetooth.MacAddress
import me.kavishdevar.librepods.core.bluetooth.verifyRPA
import me.kavishdevar.librepods.core.data.apple.AccessoryState
import me.kavishdevar.librepods.core.data.apple.DeviceColor
import me.kavishdevar.librepods.core.devices.AppleDevice
import me.kavishdevar.librepods.core.devices.Battery
import me.kavishdevar.librepods.core.devices.BatteryComponent
import me.kavishdevar.librepods.core.devices.BatterySource
import me.kavishdevar.librepods.core.devices.BatteryStatus
import me.kavishdevar.librepods.core.devices.ComponentStatus
import me.kavishdevar.librepods.core.devices.ConnectionState
import me.kavishdevar.librepods.core.devices.Device
import me.kavishdevar.librepods.core.devices.DeviceComponent
import me.kavishdevar.librepods.core.devices.DeviceComponentState
import me.kavishdevar.librepods.core.devices.format
import me.kavishdevar.librepods.core.devices.hasSameState
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@SuppressLint("MissingPermission")
class BLEManager(
    private val context: Context,
    private val scope: CoroutineScope,

    private var scanMode: Int,
    private var reportDelay: Long,

    private val getDevices: () -> Map<MacAddress, Device<*, *, *>>,

    private var irkMap: Map<MacAddress, ByteArray>,
    private var encKeyMap: Map<MacAddress, ByteArray>,
) {
    companion object {
        private const val TAG = "BLEManager"

        private val SCREEN_OFF_GRACE = 10.seconds
        private const val SCREEN_OFF_REPORT_DELAY_MS = 10_000L
        private const val START_WINDOW_MS = 30_000L
        private const val MAX_STARTS_PER_WINDOW = 4
    }

    private val bluetoothAdapter: BluetoothAdapter? by lazy {
        context.getSystemService(BluetoothManager::class.java)?.adapter
    }

    private val rpasByPublicMac = mutableMapOf<MacAddress, MutableSet<MacAddress>>()
    private val caseAddressByPublicMac = mutableMapOf<MacAddress, MutableSet<MacAddress>>()
    private val rejectedRandomMac = mutableSetOf<MacAddress>()

    private val lastSeenMap = mutableMapOf<MacAddress, Long>()
    private var connectionTimeoutJob: Job? = null

    /**
     * The scan the radio runs. While the screen is off nothing needs adverts within half a
     * second, so the radio scans at its lowest duty cycle and holds results for seconds at a
     * time instead of waking the phone twice a second.
     */
    private data class ScanProfile(val scanMode: Int, val reportDelay: Long, val flush: Boolean)

    private val lock = Any()
    private var wanted = false
    private var screenOn = true
    private var running: ScanProfile? = null
    private var flushJob: Job? = null
    private var applyJob: Job? = null
    private val recentStarts = ArrayDeque<Long>()

    /** Long enough that a device isn't declared gone between two batches of the running scan. */
    private val timeoutDuration: Duration
        get() = maxOf(5.seconds, (running?.reportDelay ?: 0L).milliseconds * 3)

    private fun startTimeoutChecker() {
        if (connectionTimeoutJob?.isActive == true) return
        connectionTimeoutJob = scope.launch {
            while (isActive) {
                delay(timeoutDuration / 2)
                val currentTime = System.currentTimeMillis()
                val timeoutMillis = timeoutDuration.inWholeMilliseconds

                getDevices().values.forEach { device ->
                    val lastSeen = lastSeenMap[device.macAddress] ?: 0L
                    if (lastSeen > 0 && currentTime - lastSeen > timeoutMillis) {
                        when (device) {
                            is AppleDevice -> {
                                if (device.connectionState.value == ConnectionState.AVAILABLE) {
                                    Log.i(
                                        TAG,
                                        "Device ${device.macAddress.toRedactedString()} timed out (no packets received). setting to DISCONNECTED"
                                    )
                                    device.updateConnectionState(ConnectionState.DISCONNECTED)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            processScanResult(result)
        }

        override fun onBatchScanResults(results: List<ScanResult?>?) {
            results?.filterNotNull()?.forEach { processScanResult(it) }
        }

        override fun onScanFailed(errorCode: Int) {
            if (errorCode == SCAN_FAILED_ALREADY_STARTED) return
            // Includes "scanning too frequently": Android refuses scans for the rest of its
            // 30 second window, so try again once the window has passed.
            Log.e(TAG, "BLE scan failed ($errorCode), retrying in ${START_WINDOW_MS / 1000}s")
            synchronized(lock) {
                flushJob?.cancel()
                running = null
            }
            scheduleApply(START_WINDOW_MS.milliseconds)
        }
    }

    fun start() {
        synchronized(lock) { wanted = true }
        startTimeoutChecker()
        scheduleApply(Duration.ZERO)
    }

    fun stop() {
        synchronized(lock) {
            wanted = false
            applyJob?.cancel()
            stopScan()
        }
        connectionTimeoutJob?.cancel()
    }

    /**
     * Switches between the fast scan (screen on: proximity card, live battery in the app) and
     * the low-power one. Turning the screen off waits a little, so glancing at the lock screen
     * doesn't restart the scan twice.
     */
    fun setScreenOn(on: Boolean) {
        synchronized(lock) {
            if (screenOn == on) return
            screenOn = on
        }
        scheduleApply(if (on) Duration.ZERO else SCREEN_OFF_GRACE)
    }

    private fun scheduleApply(after: Duration) {
        synchronized(lock) {
            applyJob?.cancel()
            applyJob = scope.launch {
                delay(after)
                delay(startBudgetWait())
                applyProfile()
            }
        }
    }

    /** Android silently stops delivering results to an app that starts more than 5 scans in 30 s. */
    private fun startBudgetWait(): Duration = synchronized(lock) {
        val now = SystemClock.elapsedRealtime()
        while (recentStarts.isNotEmpty() && now - recentStarts.first() >= START_WINDOW_MS) {
            recentStarts.removeFirst()
        }
        if (recentStarts.size < MAX_STARTS_PER_WINDOW) Duration.ZERO
        else (recentStarts.first() + START_WINDOW_MS - now).milliseconds
    }

    private fun desiredProfile(): ScanProfile =
        if (screenOn) {
            ScanProfile(scanMode, reportDelay, flush = reportDelay > 0)
        } else {
            val batching = bluetoothAdapter?.isOffloadedScanBatchingSupported == true
            ScanProfile(
                ScanSettings.SCAN_MODE_LOW_POWER,
                if (batching) SCREEN_OFF_REPORT_DELAY_MS else 0L,
                flush = false,
            )
        }

    private fun applyProfile() {
        synchronized(lock) {
            if (!wanted) return
            val profile = desiredProfile()
            if (profile == running) return
            val previousTimeout = timeoutDuration
            stopScan()
            startScan(profile, previousTimeout)
        }
    }

    private fun startScan(profile: ScanProfile, previousTimeout: Duration) {
        val bleScanner = bluetoothAdapter?.bluetoothLeScanner
        if (bleScanner == null) {
            Log.w(TAG, "error starting BLE scanner: not available")
            return
        }

        val scanSettings = ScanSettings.Builder()
            .setScanMode(profile.scanMode)
            .setMatchMode(ScanSettings.MATCH_MODE_AGGRESSIVE)
            .setCallbackType(ScanSettings.CALLBACK_TYPE_ALL_MATCHES)
            .setNumOfMatches(ScanSettings.MATCH_NUM_MAX_ADVERTISEMENT)
            .setReportDelay(profile.reportDelay)
            .build()

        val budsFilter = ScanFilter.Builder()
            .setManufacturerData(
                0x004C,
                byteArrayOf(0x07, 0x00, 0x01),
                byteArrayOf(0xFF.toByte(), 0x00, 0xFF.toByte())
            )
            .build()

        val chargingCaseFilter = ScanFilter.Builder()
            .setManufacturerData(
                0x004C,
                byteArrayOf(0x07, 0x00, 0x06),
                byteArrayOf(0xFF.toByte(), 0x00, 0xFF.toByte())
            )
            .build()

        recentStarts.addLast(SystemClock.elapsedRealtime())
        try {
            bleScanner.startScan(listOf(budsFilter, chargingCaseFilter), scanSettings, scanCallback)
        } catch (e: Exception) {
            Log.e(TAG, "error starting BLE scan, retrying in ${START_WINDOW_MS / 1000}s", e)
            scheduleApply(START_WINDOW_MS.milliseconds)
            return
        }
        running = profile
        Log.i(TAG, "started BLE scan: mode=${profile.scanMode}, delay=${profile.reportDelay}, screenOn=$screenOn")

        // The new scan may hold its first results for a whole batch; don't time devices out
        // against the old cadence meanwhile.
        val now = System.currentTimeMillis()
        lastSeenMap.replaceAll { _, lastSeen -> lastSeenAfterRestart(lastSeen, now, previousTimeout) }

        if (profile.flush) {
            flushJob = scope.launch {
                while (isActive) {
                    delay(profile.reportDelay.milliseconds)
                    try {
                        bleScanner.flushPendingScanResults(scanCallback)
                    } catch (e: Exception) {
                        Log.e(TAG, "error flushing pending scan results", e)
                    }
                }
            }
        }
    }

    private fun stopScan() {
        flushJob?.cancel()
        flushJob = null
        if (running == null) return
        running = null
        val bleScanner = bluetoothAdapter?.bluetoothLeScanner ?: return
        try {
            bleScanner.stopScan(scanCallback)
            Log.i(TAG, "stopped BLE scan")
        } catch (e: Exception) {
            Log.e(TAG, "error stopping BLE scan", e)
        }
    }

    /**
     * Android drops every scan when Bluetooth turns off. Forget it then, or applyProfile() takes
     * the dead scan for the one it wants and never starts another; scan again once it is back on.
     */
    fun onBluetoothStateChanged(on: Boolean) {
        if (on) {
            scheduleApply(Duration.ZERO)
            return
        }
        synchronized(lock) {
            applyJob?.cancel()
            flushJob?.cancel()
            flushJob = null
            running = null
        }
    }

    fun updateIrkMap(irkMap: Map<MacAddress, ByteArray>) {
        this.irkMap = irkMap
        rejectedRandomMac.clear()
    }

    fun updateEncKeyMap(encKeyMap: Map<MacAddress, ByteArray>) {
        this.encKeyMap = encKeyMap
        rejectedRandomMac.clear()
    }

    fun updateScanMode(scanMode: Int) {
        synchronized(lock) { this.scanMode = scanMode }
        scheduleApply(Duration.ZERO)
    }

    fun updateReportDelay(reportDelay: Long) {
        synchronized(lock) { this.reportDelay = reportDelay }
        scheduleApply(Duration.ZERO)
    }

    private fun processScanResult(result: ScanResult) {
        val macAddress = MacAddress(result.device.address)

        if (rejectedRandomMac.contains(macAddress)) return

        val manufacturerData = result.scanRecord?.getManufacturerSpecificData(0x004C)?: return


        if (handleAppleCaseAdvertisement(macAddress, manufacturerData)) {
            return
        }

        val deviceMac = resolveDeviceMac(macAddress)
        if (deviceMac != null) {
            handleResolvedAppleBudsAdvertisement(deviceMac, manufacturerData)
            return
        }

        rejectedRandomMac.add(macAddress)
    }

    private fun resolveDeviceMac(bleMac: MacAddress): MacAddress? {
        val devices = getDevices()
        var deviceMac: MacAddress? = devices[bleMac]?.macAddress

        if (deviceMac == null) {
            rpasByPublicMac.forEach { (address, addresses) ->
                if (addresses.contains(bleMac)) deviceMac = address
            }
        }

        if (deviceMac == null) {
            irkMap.forEach { (macAddress, irk) ->
                if (verifyRPA(bleMac.value, irk)) {
                    Log.i(TAG, "new RPA verified for device ${macAddress.toRedactedString()}")
                    deviceMac = macAddress
                    rpasByPublicMac.getOrPut(macAddress) { mutableSetOf() }.add(bleMac)
                }
            }
        }

        if (deviceMac == null) {
            rejectedRandomMac.add(bleMac)
        }

        return devices[deviceMac]?.macAddress
    }

    @Suppress("unused", "UnusedVariable")
    private fun handleResolvedAppleBudsAdvertisement(
        publicMac: MacAddress,
        data: ByteArray
    ) {
        lastSeenMap[publicMac] = System.currentTimeMillis()
        val encrypted = data.copyOfRange(data.size - 16, data.size)

        val plaintext = try {
            @SuppressLint("GetInstance")
            val cipher = Cipher.getInstance("AES/ECB/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(encKeyMap[publicMac], "AES"))
            cipher.doFinal(encrypted)
        } catch (_: Exception) {
            Log.e(TAG, "error decrypting data for device ${publicMac.toRedactedString()}")
            return
        }

        if (plaintext == null) {
            Log.e(TAG, "decrypted data is null for device ${publicMac.toRedactedString()}")
        }

        val paired = data[2].toInt() == 1
        val modelId = ((data[3].toInt() and 0xFF) shl 8) or (data[4].toInt() and 0xFF)

        val status = data[5].toInt() and 0xFF
        val lid = data[8].toInt() and 0xFF
        val color = DeviceColor.fromProximity(data[9])
        val state = AccessoryState.fromProximity(data[10])

        val primaryLeft = ((status shr 5) and 0x01) == 1
        val thisInCase = ((status shr 6) and 0x01) == 1
        val xorFactor = primaryLeft xor thisInCase

        val isLeftInEar = if (xorFactor) (status and 0x08) != 0 else (status and 0x02) != 0
        val isRightInEar = if (xorFactor) (status and 0x02) != 0 else (status and 0x08) != 0

        val isFlipped = !primaryLeft

        val leftByteIndex = if (isFlipped) 2 else 1
        val rightByteIndex = if (isFlipped) 1 else 2

        val batteries = buildSet {
            for ((component, index) in listOf(
                BatteryComponent.CASE to 3,
                BatteryComponent.LEFT to leftByteIndex,
                BatteryComponent.RIGHT to rightByteIndex
            )) {
                advertBattery(component, plaintext[index], BatterySource.BUDS_ADVERT)?.let(::add)
            }
        }

        val caseCanBeOpen = (!isLeftInEar || !isRightInEar) && batteries.any { it.status == BatteryStatus.CHARGING || it.status == BatteryStatus.OPTIMIZED_CHARGING }
        val lidOpen = ((lid shr 3) and 0x01) == 0 && caseCanBeOpen

        val device = (getDevices()[publicMac] as? AppleDevice)

        if (device != null) {
            val previousState = device.state.value

            val updates = batteries.associateBy { it.component }
            val merged = (previousState.battery.filterNot { it.component in updates } + updates.values).toSet()

            val budInCase = batteries.find { it.component == BatteryComponent.LEFT }?.status != BatteryStatus.CHARGING ||
                    batteries.find { it.component == BatteryComponent.LEFT }?.status != BatteryStatus.OPTIMIZED_CHARGING ||
                    batteries.find { it.component == BatteryComponent.RIGHT }?.status != BatteryStatus.CHARGING ||
                    batteries.find { it.component == BatteryComponent.RIGHT }?.status != BatteryStatus.OPTIMIZED_CHARGING

            device.updateState { state ->
                state.copy(
                    battery = merged
                )
            }

            if (!previousState.battery.hasSameState(merged)) {
                Log.d(
                    TAG,
                    "battery changed for ${device.macAddress.toRedactedString()}: ${device.state.value.battery.format()}"
                )
            }

            if ((previousState.primaryComponent != if (primaryLeft) DeviceComponent.LEFT else DeviceComponent.RIGHT) && !budInCase) {
                device.updateState { state ->
                    state.copy(
                        primaryComponent = if (primaryLeft) DeviceComponent.LEFT else DeviceComponent.RIGHT
                    )
                }
                Log.d(TAG, "primary component changed for ${device.macAddress.toRedactedString()}: ${if (primaryLeft) DeviceComponent.LEFT else DeviceComponent.RIGHT}")
            }

            if (previousState.state != state) {
                device.updateState { appleState ->
                    appleState.copy(
                        state = state
                    )
                }
                Log.d(TAG, "state changed for ${device.macAddress.toRedactedString()}: $state")
            }

            if (previousState.caseLidOpen != lidOpen) {
                device.updateState {
                    it.copy(
                        caseLidOpen = lidOpen
                    )
                }
                Log.d(TAG, "case lid open changed for ${device.macAddress.toRedactedString()}: $lidOpen")
            }

            if (device.metadata.value.color != color) {
                device.updateMetadata {
                    it.copy(
                        color = color
                    )
                }
            }

            if (device.connectionState.value == ConnectionState.DISCONNECTED) {
                device.updateConnectionState(ConnectionState.AVAILABLE)
            }

            if (device.connectionState.value != ConnectionState.CONNECTED) {
                val leftCharging = batteries.any { it.component == BatteryComponent.LEFT && it.status == BatteryStatus.CHARGING }
                val rightCharging = batteries.any { it.component == BatteryComponent.RIGHT && it.status == BatteryStatus.CHARGING }

                device.updateState {
                    it.copy(
                        componentState = setOf(
                            DeviceComponentState(
                                component = DeviceComponent.LEFT,
                                status = if (isLeftInEar) ComponentStatus.IN_EAR else if (leftCharging) ComponentStatus.IN_CASE else ComponentStatus.OUT_OF_EAR
                            ),
                            DeviceComponentState(
                                component = DeviceComponent.RIGHT,
                                status = if (isRightInEar) ComponentStatus.IN_EAR else if (rightCharging) ComponentStatus.IN_CASE else ComponentStatus.OUT_OF_EAR
                            )
                        )
                    )
                }
            }
        } else {
            Log.w(
                TAG,
                "that's weird! (device is not apple but has magic keys?)"
            )
            Log.d(
                TAG,
                "received advertisement from ${publicMac.toRedactedString()}: " +
                    "lidOpen=$lidOpen, state=${if (state == AccessoryState.Unknown) data[10].toHexString() else state}, " +
                    "isLeftInEar=$isLeftInEar, isRightInEar=$isRightInEar" + ", batteries=$batteries"
            )
        }
    }

    private fun handleAppleCaseAdvertisement(caseMac: MacAddress, data: ByteArray): Boolean {
        var offset = 0
        while (offset + 2 <= data.size) {
            val kind = data[offset].toInt() and 0xFF
            val rawLength = data[offset + 1].toInt() and 0xFF
            val length = rawLength and 0x1F
            val payloadStart = offset + 2
            val payloadEnd = payloadStart + length

            if (payloadEnd > data.size) break

            if (kind == 0x07 && length >= 17 && data[payloadStart] == 0x06.toByte()) {
                val encrypted = data.copyOfRange(payloadStart + 1, payloadStart + 17)

                for ((publicMac, key) in encKeyMap.toMap()) {
                    val plaintext = try {
                        @SuppressLint("GetInstance")
                        val cipher = Cipher.getInstance("AES/ECB/NoPadding")
                        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"))
                        cipher.doFinal(encrypted)
                    } catch (_: Exception) {
                        continue
                    }

                    if (!isValidCasePlaintext(plaintext)) continue

                    val oldCaseMac = caseAddressByPublicMac[publicMac]?.firstOrNull()
                    if (oldCaseMac != caseMac) {
                        caseAddressByPublicMac[publicMac] = mutableSetOf(caseMac)
                        if (oldCaseMac != null) {
                            caseAddressByPublicMac[publicMac]?.add(oldCaseMac)
                        }
                    }

                    rejectedRandomMac.remove(caseMac)

                    val batteries = buildSet {
                        for ((component, index) in listOf(
                            BatteryComponent.CASE to 3,
                            BatteryComponent.LEFT to 4,
                            BatteryComponent.RIGHT to 5
                        )) {
                            advertBattery(component, plaintext[index], BatterySource.CASE_ADVERT)?.let(::add)
                        }
                    }

                    if (batteries.isNotEmpty()) {
                        val device = (getDevices()[publicMac] as? AppleDevice) ?: continue
                        val previousState = device.state.value

                        val updates = batteries.associateBy { it.component }
                        val merged = (previousState.battery.filterNot { it.component in updates } + updates.values).toSet()

                        device.updateState { state ->
                            state.copy(
                                battery = merged
                            )
                        }

                        if (!previousState.battery.hasSameState(merged)) {
                            Log.d(
                                TAG,
                                "battery changed for ${device.macAddress.toRedactedString()} from case: ${device.state.value.battery.format()}"
                            )
                        }
                    }

                    return true
                }
            }
            offset = payloadEnd
        }
        return false
    }

    /**
     * Decodes one advertised battery byte: bit 7 is "charging", bits 0-6 the level. 0x7F (and
     * 0xFF with the charging bit) means "unknown", e.g. for a bud the AirPods cannot see; anything
     * above 100 is not a level and must not be shown as one (it was shown as 127%).
     */
    private fun advertBattery(component: BatteryComponent, byte: Byte, source: BatterySource): Battery? {
        val raw = byte.toInt() and 0xFF
        val level = raw and 0x7F
        if (level > 100) return null
        return Battery(
            component = component,
            level = level,
            status = if (raw and 0x80 != 0) BatteryStatus.CHARGING else BatteryStatus.NOT_CHARGING,
            source = source,
            timestamp = System.currentTimeMillis()
        )
    }

    private fun isValidCasePlaintext(pt: ByteArray): Boolean {
        if (pt.size != 16) return false
        if (pt[1] != 0x20.toByte() || pt[15] != 0.toByte()) return false
        return (3..5).all { index ->
            val battery = pt[index].toInt() and 0xFF
            battery == 0xFF || (battery and 0x7F) <= 100
        }
    }

    fun getCandidateDevicesForProxConnect(): List<Pair<AppleDevice, AccessoryState>> {
        // lastSeenMap holds wall-clock times (System.currentTimeMillis()).
        val now = System.currentTimeMillis()
        return getDevices().values
            .filterIsInstance<AppleDevice>()
            .mapNotNull { device ->
                val lastSeen = lastSeenMap[device.macAddress] ?: return@mapNotNull null
                val accState = device.state.value.state

                val isFresh = (now - lastSeen) <= timeoutDuration.inWholeMilliseconds
                val isNotConnectedLocally = device.connectionState.value != ConnectionState.CONNECTED &&
                    device.connectionState.value != ConnectionState.CONNECTING
                val hasBudInEar = device.state.value.componentState.any { it.status == ComponentStatus.IN_EAR }

                if (isFresh && isNotConnectedLocally && hasBudInEar) {
                    device to accState
                } else {
                    null
                }
            }
    }
}

/**
 * A device's lastSeen once the scan restarts. One still fresh under the old scan's timeout gets
 * a full timeout under the new scan, whose first batch may take a while. One that had already
 * timed out keeps its old time: refreshing it would make AirPods that are gone look nearby, and
 * getCandidateDevicesForProxConnect() would offer them for a takeover.
 */
internal fun lastSeenAfterRestart(lastSeen: Long, now: Long, previousTimeout: Duration): Long =
    if (lastSeen > 0 && now - lastSeen <= previousTimeout.inWholeMilliseconds) now else lastSeen
