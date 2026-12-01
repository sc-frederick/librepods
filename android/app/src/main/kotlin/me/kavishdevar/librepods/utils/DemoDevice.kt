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

    /**
     * Optional string preference picking the battery state to show:
     * unset: left bud in an ear, right bud charging in the case (the split view);
     * "matched": both buds in ears at nearly the same level (the combined view);
     * "low": every part at 20% or below; "missing": right bud out of range;
     * "nocase": no case data; "max": AirPods Max.
     */
    const val SCENARIO_KEY = "debug_demo_scenario"
    private const val MAC = "02:00:00:DE:40:01"

    fun isEnabled(sharedPreferences: SharedPreferences): Boolean =
        (BuildConfig.DEBUG || BuildConfig.BUILD_TYPE == "benchmark") &&
            sharedPreferences.getBoolean(PREF_KEY, false)

    /** Boolean preference: also open the proximity card for the demo AirPods at start. */
    const val POPUP_KEY = "debug_demo_popup"

    fun showsPopup(sharedPreferences: SharedPreferences): Boolean =
        isEnabled(sharedPreferences) && sharedPreferences.getBoolean(POPUP_KEY, false)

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
                battery = demoBattery(scenario, now),
                componentState = demoPlacement(scenario),
                controlStates = mapOf(
                    // 0x02 = noise cancellation
                    ControlCommandIdentifier.LISTENING_MODE to byteArrayOf(0x02),
                ),
            ),
            settings = AppleSettings(),
            metadata = AppleMetadata(
                name = if (scenario == "max") "Demo AirPods Max" else "Demo AirPods Pro",
                model = if (scenario == "max") AirPodsModel.AIRPODS_MAX_USBC else AirPodsModel.AIRPODS_PRO_2_USBC,
                modelName = if (scenario == "max") "AirPods Max (USB-C)" else "AirPods Pro 2 (USB-C)",
                modelNumber = "A3047",
                manufacturer = "Apple Inc.",
                serialNumber = "DEMO0000001",
                version1 = "8A358",
                color = DeviceColor.White,
            )
        )
        return device
    }

    private fun demoBattery(scenario: String?, now: Long): Set<Battery> {
        fun b(part: BatteryComponent, level: Int, status: BatteryStatus = BatteryStatus.NOT_CHARGING) =
            Battery(part, level, status, BatterySource.AACP, now)
        return when (scenario) {
            "matched" -> setOf(b(BatteryComponent.LEFT, 80), b(BatteryComponent.RIGHT, 78), b(BatteryComponent.CASE, 64))
            "low" -> setOf(b(BatteryComponent.LEFT, 12), b(BatteryComponent.RIGHT, 9), b(BatteryComponent.CASE, 17))
            "missing" -> setOf(
                b(BatteryComponent.LEFT, 82),
                b(BatteryComponent.RIGHT, 0, BatteryStatus.DISCONNECTED),
                b(BatteryComponent.CASE, 64),
            )
            "nocase" -> setOf(
                b(BatteryComponent.LEFT, 70),
                b(BatteryComponent.RIGHT, 67),
                b(BatteryComponent.CASE, 0, BatteryStatus.DISCONNECTED),
            )
            "max" -> setOf(b(BatteryComponent.HEADSET, 85))
            else -> setOf(
                b(BatteryComponent.LEFT, 82),
                b(BatteryComponent.RIGHT, 79, BatteryStatus.CHARGING),
                b(BatteryComponent.CASE, 64, BatteryStatus.CHARGING),
            )
        }
    }

    private fun demoPlacement(scenario: String?): Set<DeviceComponentState> {
        fun c(part: DeviceComponent, status: ComponentStatus) = DeviceComponentState(part, status)
        return when (scenario) {
            "matched", "low", "nocase" -> setOf(c(DeviceComponent.LEFT, ComponentStatus.IN_EAR), c(DeviceComponent.RIGHT, ComponentStatus.IN_EAR))
            "missing" -> setOf(c(DeviceComponent.LEFT, ComponentStatus.IN_EAR), c(DeviceComponent.RIGHT, ComponentStatus.DISCONNECTED))
            "max" -> emptySet()
            else -> setOf(c(DeviceComponent.LEFT, ComponentStatus.IN_EAR), c(DeviceComponent.RIGHT, ComponentStatus.IN_CASE))
        }
    }
}
