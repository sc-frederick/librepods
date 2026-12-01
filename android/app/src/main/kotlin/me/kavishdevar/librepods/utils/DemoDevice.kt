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

package me.kavishdevar.librepods.utils

import me.kavishdevar.librepods.core.devices.DeviceComponentState
import me.kavishdevar.librepods.core.devices.DeviceComponent
import me.kavishdevar.librepods.core.devices.ComponentStatus
import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.SharedPreferences
import me.kavishdevar.librepods.BuildConfig
import me.kavishdevar.librepods.core.bluetooth.aacp.types.ControlCommandIdentifier
import me.kavishdevar.librepods.core.data.apple.AccessoryState
import me.kavishdevar.librepods.core.data.apple.DeviceColor
import me.kavishdevar.librepods.core.devices.AirPodsModel
import me.kavishdevar.librepods.core.devices.AppleDevice
import me.kavishdevar.librepods.core.devices.AppleMetadata
import me.kavishdevar.librepods.core.devices.AppleSettings
import me.kavishdevar.librepods.core.devices.AppleState
import me.kavishdevar.librepods.core.devices.Battery
import me.kavishdevar.librepods.core.devices.BatteryComponent
import me.kavishdevar.librepods.core.devices.BatterySource
import me.kavishdevar.librepods.core.devices.BatteryStatus
import me.kavishdevar.librepods.core.devices.ConnectionState

/**
 * Debug and benchmark builds only: a fake pair of AirPods so every screen can be rendered
 * on an emulator or a phone without real hardware. Nothing is sent over
 * Bluetooth because the device is created in the CONNECTED state, which
 * skips AppleDevice.connect().
 *
 * Enable by setting the boolean "debug_demo_device" in the "settings" shared
 * preferences (see scripts/demo-device.sh), then restart the app.
 */
object DemoDevice {
    const val PREF_KEY = "debug_demo_device"

    /** Optional string preference: "low" (every part under 20%) or "missing" (right bud out of range). */
    const val SCENARIO_KEY = "debug_demo_scenario"
    private const val MAC = "02:00:00:DE:40:01"

    fun isEnabled(sharedPreferences: SharedPreferences): Boolean =
        (BuildConfig.DEBUG || BuildConfig.BUILD_TYPE == "benchmark") &&
            sharedPreferences.getBoolean(PREF_KEY, false)

    fun create(context: Context, adapter: BluetoothAdapter): AppleDevice {
        val scenario = context.getSharedPreferences("settings", Context.MODE_PRIVATE).getString(SCENARIO_KEY, null)
        val device = AppleDevice(
            context = context,
            bluetoothAdapter = adapter,
            bluetoothDevice = adapter.getRemoteDevice(MAC),
            currentState = ConnectionState.CONNECTED
        )
        val now = System.currentTimeMillis()
        device.loadInitialState(
            state = AppleState(
                isLocallyConnected = true,
                state = AccessoryState.Music,
                caseLidOpen = false,
                battery = when (scenario) {
                    "low" -> setOf(
                        Battery(BatteryComponent.LEFT, 12, BatteryStatus.NOT_CHARGING, BatterySource.AACP, now),
                        Battery(BatteryComponent.RIGHT, 9, BatteryStatus.NOT_CHARGING, BatterySource.AACP, now),
                        Battery(BatteryComponent.CASE, 17, BatteryStatus.NOT_CHARGING, BatterySource.AACP, now),
                    )
                    "missing" -> setOf(
                        Battery(BatteryComponent.LEFT, 82, BatteryStatus.NOT_CHARGING, BatterySource.AACP, now),
                        Battery(BatteryComponent.RIGHT, 0, BatteryStatus.DISCONNECTED, BatterySource.AACP, now),
                        Battery(BatteryComponent.CASE, 64, BatteryStatus.NOT_CHARGING, BatterySource.AACP, now),
                    )
                    else -> setOf(
                        Battery(BatteryComponent.LEFT, 82, BatteryStatus.NOT_CHARGING, BatterySource.AACP, now),
                        Battery(BatteryComponent.RIGHT, 79, BatteryStatus.CHARGING, BatterySource.AACP, now),
                        Battery(BatteryComponent.CASE, 64, BatteryStatus.CHARGING, BatterySource.AACP, now),
                    )
                },
                // Default: left bud in an ear, right bud charging in the case, the split
                // state the home screen has to read well.
                componentState = when (scenario) {
                    "low" -> setOf(
                        DeviceComponentState(DeviceComponent.LEFT, ComponentStatus.IN_EAR),
                        DeviceComponentState(DeviceComponent.RIGHT, ComponentStatus.IN_EAR),
                    )
                    "missing" -> setOf(
                        DeviceComponentState(DeviceComponent.LEFT, ComponentStatus.IN_EAR),
                        DeviceComponentState(DeviceComponent.RIGHT, ComponentStatus.DISCONNECTED),
                    )
                    else -> setOf(
                        DeviceComponentState(DeviceComponent.LEFT, ComponentStatus.IN_EAR),
                        DeviceComponentState(DeviceComponent.RIGHT, ComponentStatus.IN_CASE),
                    )
                },
                controlStates = mapOf(
                    // 0x02 = noise cancellation
                    ControlCommandIdentifier.LISTENING_MODE to byteArrayOf(0x02),
                ),
            ),
            settings = AppleSettings(),
            metadata = AppleMetadata(
                name = "Demo AirPods Pro",
                model = AirPodsModel.AIRPODS_PRO_2_USBC,
                modelName = "AirPods Pro 2 (USB-C)",
                modelNumber = "A3047",
                manufacturer = "Apple Inc.",
                serialNumber = "DEMO0000001",
                version1 = "8A358",
                color = DeviceColor.White,
            )
        )
        return device
    }
}
