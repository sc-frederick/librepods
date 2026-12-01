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

package me.kavishdevar.librepods.presentation.components.common

import androidx.annotation.StringRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.activity.compose.ReportDrawn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.kavishdevar.librepods.R
import me.kavishdevar.librepods.core.devices.Battery
import me.kavishdevar.librepods.core.devices.BatteryComponent
import me.kavishdevar.librepods.core.devices.BatteryStatus
import me.kavishdevar.librepods.core.devices.ComponentStatus
import me.kavishdevar.librepods.core.devices.DeviceComponent
import me.kavishdevar.librepods.core.devices.DeviceComponentState
import me.kavishdevar.librepods.presentation.icons.AirPodsGlyph
import me.kavishdevar.librepods.presentation.icons.AirPodsGlyphSet
import me.kavishdevar.librepods.presentation.icons.AirPodsGlyphs
import me.kavishdevar.librepods.presentation.icons.LocalIcons
import kotlin.math.PI
import kotlin.math.min

/** At or below this, and not charging, a battery reads as low: red arc or bar and a "Low" chip. */
const val LOW_BATTERY_THRESHOLD = 20

/**
 * Buds within this many points of each other (and agreeing on charging and
 * placement) show as one ring with the lower value. Real buds drift a few
 * points apart in normal use.
 */
const val COMBINE_BUDS_WITHIN = 10

enum class BatteryPart { Left, Right, Buds, Case, Headset }

enum class Whereabouts { InEar, InCase, Out }

@Immutable
data class BatteryReading(
    val part: BatteryPart,
    @StringRes val label: Int,
    /** 0..100, or null when that part isn't reachable right now. */
    val level: Int?,
    val charging: Boolean = false,
    /** Where a bud is, when the AirPods report it; null for the case or when unknown. */
    val whereabouts: Whereabouts? = null,
    /** Silhouette of this model's part, from [AirPodsGlyphs]. */
    val glyph: AirPodsGlyph? = null,
    /** Simplified silhouette for 20 to 32 dp; null means use [glyph]. */
    val smallGlyph: AirPodsGlyph? = null,
) {
    val missing: Boolean get() = level == null
    val low: Boolean get() = level != null && level <= LOW_BATTERY_THRESHOLD && !charging
}

/**
 * One reading per part, in the order of [components]. A part reads as missing
 * when it has no battery, reports DISCONNECTED or an out-of-range level, or
 * when [connected] is false.
 */
fun batteryReadings(
    components: List<DeviceComponent>,
    battery: Set<Battery>,
    componentState: Set<DeviceComponentState>,
    glyphs: AirPodsGlyphSet,
    connected: Boolean = true,
): List<BatteryReading> {
    fun glyph(id: String?) = id?.let { AirPodsGlyphs[it] }
    fun of(type: BatteryComponent) = battery.firstOrNull { it.component == type }
        ?.takeIf { connected && it.status != BatteryStatus.DISCONNECTED && it.level in 0..100 }
    fun charging(b: Battery?) = b?.status == BatteryStatus.CHARGING || b?.status == BatteryStatus.OPTIMIZED_CHARGING
    fun where(component: DeviceComponent, charging: Boolean): Whereabouts? =
        when (componentState.firstOrNull { it.component == component }?.status) {
            ComponentStatus.IN_EAR -> Whereabouts.InEar
            ComponentStatus.IN_CASE -> Whereabouts.InCase
            ComponentStatus.OUT_OF_EAR -> Whereabouts.Out
            // Not reported: a charging bud can only be in the case.
            else -> if (charging) Whereabouts.InCase else null
        }
    val parts = components.ifEmpty { listOf(DeviceComponent.LEFT, DeviceComponent.RIGHT, DeviceComponent.CASE) }
    return parts.map { part ->
        when (part) {
            DeviceComponent.LEFT -> of(BatteryComponent.LEFT).let {
                val c = charging(it)
                BatteryReading(BatteryPart.Left, R.string.left, it?.level, c, where(DeviceComponent.LEFT, c), glyph(glyphs.left), glyph(glyphs.leftSmall))
            }
            DeviceComponent.RIGHT -> of(BatteryComponent.RIGHT).let {
                val c = charging(it)
                BatteryReading(BatteryPart.Right, R.string.right, it?.level, c, where(DeviceComponent.RIGHT, c), glyph(glyphs.right), glyph(glyphs.rightSmall))
            }
            DeviceComponent.CASE -> of(BatteryComponent.CASE).let {
                BatteryReading(BatteryPart.Case, R.string.case_label, it?.level, charging(it), glyph = glyph(glyphs.case), smallGlyph = glyph(glyphs.caseSmall))
            }
            DeviceComponent.HEADSET -> of(BatteryComponent.HEADSET).let {
                BatteryReading(BatteryPart.Headset, R.string.airpods_headset, it?.level, charging(it), glyph = glyph(glyphs.headset), smallGlyph = glyph(glyphs.headsetSmall))
            }
        }
    }
}

/** Whether the buds show as one ring: see [COMBINE_BUDS_WITHIN]. */
fun budsCombined(left: BatteryReading?, right: BatteryReading?): Boolean {
    if (left?.level == null || right?.level == null) return false
    return kotlin.math.abs(left.level - right.level) <= COMBINE_BUDS_WITHIN &&
        left.charging == right.charging &&
        left.whereabouts == right.whereabouts
}

/** The one-line status under the device name: where the buds are, or null when that isn't known. */
@StringRes
fun batteryStatusLine(readings: List<BatteryReading>): Int? {
    val left = readings.firstOrNull { it.part == BatteryPart.Left }
    val right = readings.firstOrNull { it.part == BatteryPart.Right }
    if (left == null && right == null) return null
    val leftIn = left?.whereabouts == Whereabouts.InEar && !left.missing
    val rightIn = right?.whereabouts == Whereabouts.InEar && !right.missing
    return when {
        leftIn && rightIn -> R.string.in_ear
        leftIn -> R.string.left_in_ear
        rightIn -> R.string.right_in_ear
        left?.whereabouts == Whereabouts.InCase && right?.whereabouts == Whereabouts.InCase -> R.string.in_case
        left?.whereabouts == null && right?.whereabouts == null -> null
        left?.missing == true && right?.missing == true -> null
        else -> R.string.not_in_ear
    }
}

/** TalkBack text for one gauge: part, level, charging, low, placement. */
@Composable
private fun spokenReading(r: BatteryReading): String {
    val parts = mutableListOf(stringResource(r.label))
    parts += if (r.missing) stringResource(R.string.not_connected) else "${r.level}%"
    if (r.charging) parts += stringResource(R.string.charging)
    if (r.low) parts += stringResource(R.string.low)
    when (r.whereabouts) {
        Whereabouts.InEar -> parts += stringResource(R.string.in_ear)
        Whereabouts.InCase -> parts += stringResource(R.string.in_case)
        Whereabouts.Out -> parts += stringResource(R.string.not_in_ear)
        null -> {}
    }
    return parts.joinToString(", ")
}

// ---------------------------------------------------------------------------
// Home screen: one combined bud ring, splitting into Left and Right, and the
// case as a bar underneath.

/**
 * The home screen's battery: one ring for both buds while they agree (see
 * [budsCombined]), a ring per bud when they don't, and the case as a bar.
 * AirPods Max get a single ring. The case bar is left out when the case
 * isn't reporting.
 *
 * [caseContainer] is the fill behind the case bar, or null for none (when the
 * whole block already sits on a card).
 */
@Composable
fun BatteryOverview(
    readings: List<BatteryReading>,
    pairGlyph: AirPodsGlyph?,
    caseContainer: Color?,
    modifier: Modifier = Modifier,
) {
    val left = readings.firstOrNull { it.part == BatteryPart.Left }
    val right = readings.firstOrNull { it.part == BatteryPart.Right }
    val case = readings.firstOrNull { it.part == BatteryPart.Case }
    val headset = readings.firstOrNull { it.part == BatteryPart.Headset }

    // The home screen counts as fully drawn once the battery is on screen. The
    // system logs it ("Fully drawn") and uses it to tune app startup.
    ReportDrawn()

    Column(modifier.fillMaxWidth()) {
        when {
            headset != null -> HeroGauge(headset, listOfNotNull(headset.glyph))
            left != null && right != null && (budsCombined(left, right) || (left.missing && right.missing)) -> {
                val both = BatteryReading(
                    part = BatteryPart.Buds,
                    label = R.string.buds,
                    level = if (left.missing) null else min(left.level!!, right.level!!),
                    charging = left.charging && right.charging,
                    whereabouts = left.whereabouts,
                )
                HeroGauge(both, pairGlyph?.let { listOf(it) } ?: listOfNotNull(left.glyph, right.glyph))
            }
            left != null || right != null -> Row(Modifier.fillMaxWidth()) {
                left?.let { BudGauge(it, Modifier.weight(1f)) }
                right?.let { BudGauge(it, Modifier.weight(1f)) }
            }
        }
        if (case != null && !case.missing) {
            Spacer(Modifier.height(16.dp))
            CaseBar(case, caseContainer)
        }
    }
}

@Composable
private fun HeroGauge(reading: BatteryReading, glyphs: List<AirPodsGlyph>) {
    val spoken = spokenReading(reading)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.clearAndSetSemantics { contentDescription = spoken }
    ) {
        val pair = glyphs.size > 1 || reading.part == BatteryPart.Buds
        LevelRing(reading.level, reading.low, size = 96.dp, stroke = 6.dp, glyphs = glyphs, glyphBox = if (pair) GlyphBox.Pair else GlyphBox.Single, ledOn = reading.charging)
        Spacer(Modifier.width(20.dp))
        Column {
            Percent(reading.level, MaterialTheme.typography.displayMedium.copy(letterSpacing = (-0.5).sp), MaterialTheme.typography.headlineSmall)
            Chips(reading, Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun BudGauge(reading: BatteryReading, modifier: Modifier) {
    val spoken = spokenReading(reading)
    // Top-aligned so both rings sit on one line even when only one bud has a chip.
    Row(
        verticalAlignment = Alignment.Top,
        modifier = modifier.clearAndSetSemantics { contentDescription = spoken }
    ) {
        LevelRing(
            reading.level, reading.low, size = 64.dp, stroke = 5.dp,
            glyphs = listOfNotNull(reading.smallGlyph ?: reading.glyph), glyphBox = GlyphBox.Single, ledOn = reading.charging
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.padding(top = 6.dp)) {
            Percent(reading.level, MaterialTheme.typography.titleLarge, MaterialTheme.typography.titleSmall)
            Text(
                text = stringResource(reading.label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Chips(reading, Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun CaseBar(reading: BatteryReading, container: Color?) {
    val spoken = spokenReading(reading)
    val accent = levelColor(reading.low)
    val progress by animateFloatAsState(
        targetValue = (reading.level ?: 0) / 100f,
        animationSpec = tween(300, easing = FastOutSlowInEasing),
        label = "caseLevel"
    )
    val track = trackColor()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .then(if (container != null) Modifier.background(container, RoundedCornerShape(16.dp)).padding(horizontal = 16.dp) else Modifier)
            .clearAndSetSemantics { contentDescription = spoken }
    ) {
        val glyph = reading.smallGlyph ?: reading.glyph
        if (glyph != null) {
            GlyphCanvas(
                listOf(glyph),
                body = MaterialTheme.colorScheme.onSurfaceVariant,
                tip = MaterialTheme.colorScheme.onSurfaceVariant,
                cut = container ?: MaterialTheme.colorScheme.surface,
                led = if (reading.charging) chargingLed() else (container ?: MaterialTheme.colorScheme.surface),
                modifier = Modifier.size(24.dp)
            )
        }
        Text(
            text = stringResource(reading.label),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        Canvas(
            Modifier
                .weight(1f)
                .height(8.dp)
        ) {
            val h = size.height
            val gap = 4.dp.toPx()
            val fill = (size.width * progress).coerceAtLeast(h)
            drawRoundRect(accent, size = Size(fill, h), cornerRadius = CornerRadius(h / 2))
            if (fill + gap < size.width - h) {
                drawRoundRect(track, topLeft = Offset(fill + gap, 0f), size = Size(size.width - fill - gap, h), cornerRadius = CornerRadius(h / 2))
                // Stop mark at the full end, as on Material's linear indicators.
                drawCircle(accent, radius = 2.dp.toPx(), center = Offset(size.width - h / 2, h / 2))
            }
        }
        if (reading.charging) {
            Icon(LocalIcons.current.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
        }
        if (reading.low) LowChip()
        Percent(reading.level, MaterialTheme.typography.titleLarge, MaterialTheme.typography.titleSmall)
    }
}

@Composable
private fun Chips(reading: BatteryReading, modifier: Modifier) {
    if (!reading.charging && !reading.low) return
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (reading.charging) {
            StatusChip(
                text = stringResource(R.string.charging),
                container = MaterialTheme.colorScheme.primaryContainer,
                content = MaterialTheme.colorScheme.onPrimaryContainer,
                bolt = true,
            )
        }
        if (reading.low) LowChip()
    }
}

@Composable
private fun LowChip() = StatusChip(
    text = stringResource(R.string.low),
    container = MaterialTheme.colorScheme.errorContainer,
    content = MaterialTheme.colorScheme.onErrorContainer,
    bolt = false,
)

@Composable
private fun StatusChip(text: String, container: Color, content: Color, bolt: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .height(24.dp)
            .background(container, CircleShape)
            .padding(start = if (bolt) 6.dp else 8.dp, end = 8.dp)
    ) {
        if (bolt) {
            Icon(LocalIcons.current.Bolt, contentDescription = null, tint = content, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(text, style = MaterialTheme.typography.labelMedium, color = content, maxLines = 1)
    }
}

/** The number and its percent sign as one unit; a dash when the part is missing. */
@Composable
private fun Percent(level: Int?, numberStyle: TextStyle, signStyle: TextStyle, color: Color = MaterialTheme.colorScheme.onSurface) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            text = level?.toString() ?: "–",
            style = numberStyle.copy(fontFeatureSettings = "tnum"),
            color = if (level == null) MaterialTheme.colorScheme.onSurfaceVariant else color,
            maxLines = 1,
            modifier = Modifier.alignByBaseline()
        )
        if (level != null) {
            Spacer(Modifier.width(2.dp))
            Text(
                text = "%",
                style = signStyle.copy(letterSpacing = 0.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.alignByBaseline()
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Popup and widget style: three equal circles, Left, Case, Right, with the
// charging badge on top of the ring, as on Android's own Bluetooth screens.

/**
 * Equal rings in Left, Case, Right order with the percentage underneath; a
 * single ring for AirPods Max. The case is left out when it isn't reporting.
 * [background] is the color behind the rings, used to ring the charging badge.
 */
@Composable
fun BatteryRingRow(
    readings: List<BatteryReading>,
    background: Color,
    modifier: Modifier = Modifier,
    ringSize: Dp = 72.dp,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    val order = listOf(BatteryPart.Left, BatteryPart.Case, BatteryPart.Right, BatteryPart.Headset)
    val shown = readings
        .filter { it.part in order && !(it.part == BatteryPart.Case && it.missing) }
        .sortedBy { order.indexOf(it.part) }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
    ) {
        shown.forEach { reading ->
            val spoken = spokenReading(reading)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clearAndSetSemantics { contentDescription = spoken }
            ) {
                val stroke = 5.dp
                Box(Modifier.size(ringSize)) {
                    LevelRing(
                        reading.level, reading.low, size = ringSize, stroke = stroke,
                        glyphs = listOfNotNull(reading.smallGlyph ?: reading.glyph),
                        glyphBox = if (reading.part == BatteryPart.Case) GlyphBox.Case else GlyphBox.Single,
                        ledOn = reading.charging,
                    )
                    if (reading.charging && !reading.missing) {
                        // Centred on the ring's stroke, ringed in the background color.
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .offset(y = stroke / 2 - 15.dp)
                                .size(30.dp)
                                .background(background, CircleShape)
                                .padding(3.dp)
                                .background(MaterialTheme.colorScheme.primary, CircleShape)
                        ) {
                            Icon(LocalIcons.current.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Percent(reading.level, MaterialTheme.typography.titleLarge, MaterialTheme.typography.titleSmall, color = contentColor)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Shared drawing.

@Composable
private fun levelColor(low: Boolean): Color =
    if (low) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary

@Composable
private fun trackColor(): Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)

@Composable
private fun chargingLed(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) Color(0xFF6DD58C) else Color(0xFF1B8A3C)

/** How much of a ring's inner disc a glyph may fill, by shape. */
private enum class GlyphBox(val width: Float, val height: Float) {
    Single(0.58f, 0.58f),
    Case(0.56f, 0.56f),
    Pair(0.74f, 0.56f),
}

/**
 * A ring in the accent color (red when [low]) over a faint track, with a
 * tinted disc and the glyph inside. A dashed ring and a faded glyph when
 * [level] is null. The level animates over 300 ms.
 */
@Composable
private fun LevelRing(
    level: Int?,
    low: Boolean,
    size: Dp,
    stroke: Dp,
    glyphs: List<AirPodsGlyph>,
    glyphBox: GlyphBox,
    ledOn: Boolean,
) {
    val missing = level == null
    val accent = levelColor(low)
    val track = trackColor()
    val dashed = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.32f)
    val disc = MaterialTheme.colorScheme.surfaceContainerHighest
    val progress by animateFloatAsState(
        targetValue = (level ?: 0) / 100f,
        animationSpec = tween(300, easing = FastOutSlowInEasing),
        label = "battery"
    )
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(size)) {
        Canvas(Modifier.fillMaxSize()) {
            val strokePx = stroke.toPx()
            val radius = (this.size.minDimension - strokePx) / 2
            val topLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(radius * 2, radius * 2)
            if (missing) {
                drawCircle(
                    dashed, radius = radius,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 5.dp.toPx())))
                )
                return@Canvas
            }
            drawCircle(disc, radius = this.size.minDimension / 2 - strokePx - 4.dp.toPx())
            val sweep = 360f * progress
            // The track stops short of both ends of the arc, as on Material 3 Expressive gauges.
            val gapDeg = ((strokePx + 4.dp.toPx()) / radius * 180f / PI.toFloat())
            val trackSweep = 360f - sweep - 2 * gapDeg
            if (trackSweep > 0f) {
                drawArc(track, startAngle = -90f + sweep + gapDeg, sweepAngle = trackSweep, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(strokePx, cap = StrokeCap.Round))
            }
            drawArc(accent, startAngle = -90f, sweepAngle = sweep.coerceAtLeast(0.1f), useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(strokePx, cap = StrokeCap.Round))
        }
        if (glyphs.isNotEmpty()) {
            val inner = size - stroke * 2 - 8.dp
            val body = MaterialTheme.colorScheme.onSurfaceVariant
            GlyphCanvas(
                glyphs,
                body = body,
                tip = lerp(body, disc, 0.42f),
                cut = disc,
                led = if (ledOn) chargingLed() else disc,
                modifier = Modifier
                    .size(DpSize(inner * glyphBox.width, inner * glyphBox.height))
                    .alpha(if (missing) 0.38f else 1f)
            )
        }
    }
}

/**
 * The home screen's battery ring at hero size, for the welcome page. The track and the
 * both-buds glyph are there from the first frame; the accent arc sweeps in once.
 * Decorative, so it is hidden from TalkBack. [background] is the color behind it.
 */
@Composable
fun WelcomeRing(
    glyph: AirPodsGlyph?,
    background: Color,
    modifier: Modifier = Modifier,
    size: Dp = 188.dp,
    stroke: Dp = 14.dp,
) {
    val accent = levelColor(low = false)
    val track = trackColor()
    val sweep = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        sweep.animateTo(0.82f, tween(durationMillis = 900, easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)))
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clearAndSetSemantics { }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val strokePx = stroke.toPx()
            val radius = (this.size.minDimension - strokePx) / 2
            drawCircle(track, radius = radius, style = Stroke(strokePx))
            // Read in the draw phase: the sweep redraws the ring without recomposing it.
            val degrees = 360f * sweep.value
            if (degrees > 0f) {
                drawArc(
                    accent, startAngle = -90f, sweepAngle = degrees, useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius), size = Size(radius * 2, radius * 2),
                    style = Stroke(strokePx, cap = StrokeCap.Round)
                )
            }
        }
        if (glyph != null) {
            GlyphCanvas(
                listOf(glyph),
                body = MaterialTheme.colorScheme.onSurface,
                tip = MaterialTheme.colorScheme.onSurfaceVariant,
                cut = background,
                led = background,
                modifier = Modifier.size(DpSize(size * 0.56f, size * 0.42f))
            )
        }
    }
}

private class ParsedGlyph(val body: Path, val tip: Path, val cut: Path, val led: Path, val bounds: Rect)

private fun parse(d: String): Path = if (d.isBlank()) Path() else PathParser().parsePathString(d).toPath()

// Parsed lazily, once per glyph, the first time a screen draws it.
private val parsedGlyphs = HashMap<AirPodsGlyph, ParsedGlyph>()

private fun AirPodsGlyph.parsed(): ParsedGlyph = parsedGlyphs.getOrPut(this) {
    val body = parse(body)
    val tip = parse(tip)
    val b = body.getBounds()
    val t = if (this.tip.isBlank()) b else tip.getBounds()
    val bounds = Rect(min(b.left, t.left), min(b.top, t.top), maxOf(b.right, t.right), maxOf(b.bottom, t.bottom))
    ParsedGlyph(body, tip, parse(cut), parse(led), bounds.takeIf { !it.isEmpty } ?: Rect(0f, 0f, width, height))
}

/**
 * Filled AirPods silhouettes, the tip a shade lighter and details cut out in
 * [cut]. Each glyph is fitted by its drawn outline, not its view box, so it
 * sits optically centred. Two glyphs (left and right) are laid side by side
 * as a pair.
 */
@Composable
private fun GlyphCanvas(glyphs: List<AirPodsGlyph>, body: Color, tip: Color, cut: Color, led: Color, modifier: Modifier) {
    val parsed = remember(glyphs) { glyphs.map { it.parsed() } }
    Canvas(modifier) {
        val gap = if (parsed.size > 1) parsed[0].bounds.width * 0.08f else 0f
        val totalW = parsed.sumOf { it.bounds.width.toDouble() }.toFloat() + gap * (parsed.size - 1)
        val top = parsed.minOf { it.bounds.top }
        val totalH = parsed.maxOf { it.bounds.bottom } - top
        val s = min(size.width / totalW, size.height / totalH)
        translate((size.width - totalW * s) / 2, (size.height - totalH * s) / 2) {
            scale(s, s, pivot = Offset.Zero) {
                var x = 0f
                parsed.forEach { p ->
                    translate(x - p.bounds.left, -top) {
                        drawPath(p.tip, tip)
                        drawPath(p.body, body)
                        drawPath(p.cut, cut)
                        drawPath(p.led, led)
                    }
                    x += p.bounds.width + gap
                }
            }
        }
    }
}
