package me.kavishdevar.librepods.presentation.screens

import me.kavishdevar.librepods.presentation.icons.airPodsGlyphSet
import me.kavishdevar.librepods.presentation.icons.AirPodsGlyphs
import me.kavishdevar.librepods.presentation.design.LocalSurfaces
import me.kavishdevar.librepods.presentation.components.common.ListeningModeOption
import me.kavishdevar.librepods.presentation.components.common.ListeningModeChips
import me.kavishdevar.librepods.presentation.components.common.BatteryOverview
import me.kavishdevar.librepods.presentation.components.common.batteryReadings
import me.kavishdevar.librepods.presentation.components.common.batteryStatusLine
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.Button
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.background
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.layout
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import me.kavishdevar.librepods.R
import me.kavishdevar.librepods.billing.BillingManager
import me.kavishdevar.librepods.core.bluetooth.MacAddress
import me.kavishdevar.librepods.core.bluetooth.aacp.types.ControlCommandIdentifier
import me.kavishdevar.librepods.core.devices.AirPodsSpecs
import me.kavishdevar.librepods.core.devices.AppleDevice
import me.kavishdevar.librepods.core.devices.AppleMetadata
import me.kavishdevar.librepods.core.devices.AppleState
import me.kavishdevar.librepods.core.devices.BaseCapability
import me.kavishdevar.librepods.core.devices.ConnectionState
import me.kavishdevar.librepods.core.devices.Device
import me.kavishdevar.librepods.data.app.DesignSystem
import me.kavishdevar.librepods.presentation.components.apple.NoiseControlSettings
import me.kavishdevar.librepods.presentation.components.primitives.StyledIconButton
import me.kavishdevar.librepods.presentation.components.primitives.StyledList
import me.kavishdevar.librepods.presentation.components.primitives.StyledListItem
import me.kavishdevar.librepods.presentation.components.primitives.StyledListItemOrientation
import me.kavishdevar.librepods.presentation.components.primitives.StyledScaffold
import me.kavishdevar.librepods.presentation.components.primitives.styledListItem
import me.kavishdevar.librepods.presentation.components.primitives.styledToggle
import me.kavishdevar.librepods.presentation.design.LocalDesign
import me.kavishdevar.librepods.presentation.icons.LocalIcons
import me.kavishdevar.librepods.presentation.utils.createAirPodsBatteryRichText
import kotlin.math.min
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun DeviceListScreen(
    devices: Map<MacAddress, Device<*, *, *>>,
    navigateToAppSettings: () -> Unit,
    navigateToDevice: (MacAddress) -> Unit,
    navigateToHeartRateScreen: (MacAddress) -> Unit
) {
    val design = LocalDesign.current
    val scrollState = rememberScrollState()

    val isPremium by BillingManager.provider.isPremium.collectAsState()

    val density = LocalDensity.current

    val squircleBorderRadiusPx = with(density) { 12.dp.toPx() }
    val squircleSizePx = with(density) { 72.dp.toPx() }

    val squirclePolygon = remember(squircleSizePx, squircleBorderRadiusPx) {
        RoundedPolygon(
            numVertices = 4,
            radius = squircleSizePx / 2f,
            rounding = CornerRounding(
                radius = squircleBorderRadiusPx,
                smoothing = 0.8f
            ),
        )
    }

    val singleName = devices.values.singleOrNull()?.metadata?.collectAsState()?.value?.name
    StyledScaffold(
        title = singleName?.takeIf { it.isNotBlank() } ?: stringResource(R.string.app_name),
        navigateBack = null,
        // Battery and listening mode lead; no large One UI title above them.
        largeTitle = false,
        actionButtons = listOf(
            { hazeInput ->
                if (design.system == DesignSystem.Material) {
                    // Standard top app bar size; the medium (56dp) button dwarfed the title.
                    FilledTonalIconButton(onClick = navigateToAppSettings) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.settings),
                        )
                    }
                } else {
                    StyledIconButton(
                        onClick = navigateToAppSettings,
                        hazeInput = hazeInput
                    ) {
                        Icon(
                            imageVector = LocalIcons.current.Settings,
                            contentDescription = stringResource(R.string.settings),
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(IconButtonDefaults.mediumIconSize)
                        )
                    }
                }
            }
        )
    ) { topPadding, bottomPadding ->
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(32.dp)
        ) {
            // The column puts 32dp between items; the rings sit closer to the title than that.
            Spacer(modifier = Modifier.height((topPadding - 24.dp).coerceAtLeast(0.dp)))

            devices.forEach { (macAddress, device) ->
                val connectionState by device.connectionState.collectAsState()
                val deviceState by device.state.collectAsState()
                val deviceMetadata by device.metadata.collectAsState()

                val appleState = deviceState as? AppleState ?: return@forEach
                val appleMetadata = deviceMetadata as AppleMetadata
                val spec = AirPodsSpecs.getSpec(appleMetadata.model)
                val connected = connectionState == ConnectionState.CONNECTED

                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (devices.size > 1) {
                        Text(
                            text = appleMetadata.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }

                    // Line the status up with the device name above it: the top bar title
                    // when there is one device, the name row when there are several.
                    val statusInset = when {
                        devices.size > 1 -> 4.dp
                        design.system == DesignSystem.OneUI -> 4.dp
                        else -> 12.dp
                    }
                    // With one device the name is the top bar title, and the gap below the
                    // bar is sized for the battery. Draw the status up into that gap, and
                    // give back the same height so the battery stays where it was. Material's
                    // bar is short and draws over the content, so the status moves less there.
                    val statusLift = when {
                        devices.size > 1 -> 0.dp
                        design.system == DesignSystem.OneUI -> 32.dp
                        else -> 8.dp
                    }
                    val glyphSet = airPodsGlyphSet(appleMetadata.model)
                    val readings = batteryReadings(spec.components.map { it.type }, appleState.battery, appleState.componentState, glyphSet, connected)
                    // One line under the device name: where the buds are.
                    batteryStatusLine(readings)?.let { status ->
                        Text(
                            text = stringResource(status),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(horizontal = statusInset)
                                .layout { measurable, constraints ->
                                    val placeable = measurable.measure(constraints)
                                    val lift = statusLift.roundToPx()
                                    layout(placeable.width, (placeable.height - lift).coerceAtLeast(0)) {
                                        placeable.place(0, -lift)
                                    }
                                }
                        )
                    }
                    val pairGlyph = glyphSet.pair?.let { AirPodsGlyphs[it] }
                    if (design.system == DesignSystem.OneUI) {
                        BatteryOverview(
                            readings,
                            pairGlyph = pairGlyph,
                            caseContainer = null,
                            modifier = Modifier
                                .background(LocalSurfaces.current.card, RoundedCornerShape(26.dp))
                                .padding(horizontal = 20.dp, vertical = 16.dp)
                        )
                    } else {
                        BatteryOverview(
                            readings,
                            pairGlyph = pairGlyph,
                            caseContainer = LocalSurfaces.current.card,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    if (!connected) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    if (connectionState == ConnectionState.CONNECTING) R.string.connecting else R.string.not_connected
                                ),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            if (connectionState == ConnectionState.AVAILABLE || connectionState == ConnectionState.DISCONNECTED) {
                                Button(onClick = { CoroutineScope(Dispatchers.IO).launch { device.connect() } }) {
                                    Icon(LocalIcons.current.Bluetooth, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.connect))
                                }
                            }
                        }
                    }

                    if (connected && spec.baseCapabilities.contains(BaseCapability.LISTENING_MODE)) {
                        ListeningModeChips(
                            options = listeningModes(
                                showOff = appleState.controlStates[ControlCommandIdentifier.ALLOW_OFF_OPTION]?.getOrNull(0)?.toInt() == 1,
                                adaptive = spec.baseCapabilities.contains(BaseCapability.ADAPTIVE_AUDIO)
                            ),
                            selected = appleState.controlStates[ControlCommandIdentifier.LISTENING_MODE]?.getOrNull(0)?.toInt() ?: 2,
                            onSelect = { mode ->
                                CoroutineScope(Dispatchers.IO).launch {
                                    (device as AppleDevice).setControlCommand(ControlCommandIdentifier.LISTENING_MODE, mode.toByte())
                                }
                            }
                        )
                    }

                    val conversationAwareness = spec.baseCapabilities.contains(BaseCapability.CONVERSATION_AWARENESS)
                    val hrm = spec.baseCapabilities.contains(BaseCapability.HRM)
                    StyledList {
                        if (connected && conversationAwareness) {
                            styledToggle(
                                label = stringResource(R.string.conversation_awareness),
                                checked = appleState.controlStates[ControlCommandIdentifier.CONVERSATION_DETECT_CONFIG]?.getOrNull(0) == 1.toByte(),
                                onCheckedChange = { enabled: Boolean ->
                                    CoroutineScope(Dispatchers.IO).launch {
                                        (device as AppleDevice).setControlCommand(ControlCommandIdentifier.CONVERSATION_DETECT_CONFIG, enabled)
                                    }
                                },
                                enabled = isPremium
                            )
                        }
                        if (connected && hrm) {
                            styledListItem(
                                contentText = stringResource(R.string.heart_rate),
                                supportingText = appleState.currentHeartRate?.let { "${it.bpm} bpm" },
                                onClick = { navigateToHeartRateScreen(macAddress) },
                            )
                        }
                        if (connected) {
                            styledListItem(
                                contentText = stringResource(R.string.airpods_settings),
                                onClick = { navigateToDevice(macAddress) },
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.padding(top = bottomPadding))
        }
    }
}


// Listening mode values as the AirPods report them (NoiseControlMode.ordinal + 1).
private fun listeningModes(showOff: Boolean, adaptive: Boolean) = buildList {
    if (showOff) add(ListeningModeOption(1, R.string.off, R.drawable.ic_listening_off))
    add(ListeningModeOption(3, R.string.transparency, R.drawable.ic_transparency))
    if (adaptive) add(ListeningModeOption(4, R.string.adaptive, R.drawable.ic_adaptive))
    add(ListeningModeOption(2, R.string.noise_cancellation, R.drawable.ic_noise_cancellation))
}
