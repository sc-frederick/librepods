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

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.kavishdevar.librepods.R
import me.kavishdevar.librepods.presentation.icons.LocalIcons

/** Below this, a battery reads as low: amber arc, amber number and the word "Low". */
const val LOW_BATTERY_THRESHOLD = 20

data class BatteryRing(
    @StringRes val label: Int,
    /** 0..100, or null when that part isn't reachable right now. */
    val level: Int?,
    val charging: Boolean = false,
    /** The case is drawn as a rounded square, like the case itself. */
    val caseShaped: Boolean = false,
)

/** Amber that keeps 4.5:1 on the page in both themes. */
@Composable
private fun lowColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) Color(0xFFF0B75A) else Color(0xFF8F5B00)

/**
 * Battery for each part of the AirPods: buds as circles, the case as a rounded
 * square. Ink on the page; the accent is saved for the controls below.
 */
@Composable
fun BatteryRings(rings: List<BatteryRing>, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.Top,
    ) {
        rings.forEachIndexed { i, ring ->
            // The buds read as a pair; the case stands a little apart.
            if (i > 0) Spacer(Modifier.width(if (ring.caseShaped) 24.dp else 8.dp))
            RingGauge(ring)
        }
    }
}

@Composable
fun RingGauge(ring: BatteryRing, size: Dp = 88.dp) {
    val level = ring.level?.takeIf { it in 0..100 }
    val low = level != null && level < LOW_BATTERY_THRESHOLD && !ring.charging
    val ink = MaterialTheme.colorScheme.onSurface
    val track = ink.copy(alpha = 0.12f)
    val missingTrack = ink.copy(alpha = 0.32f)
    val amber = lowColor()
    val arcColor = if (low) amber else ink
    val progress by animateFloatAsState(
        targetValue = (level ?: 0) / 100f,
        animationSpec = tween(300, easing = FastOutSlowInEasing),
        label = "battery"
    )

    val label = stringResource(ring.label)
    val spoken = buildString {
        append(label).append(", ")
        if (level == null) append(stringResource(R.string.not_connected)) else append("$level%")
        if (ring.charging) append(", ").append(stringResource(R.string.charging))
        if (low) append(", ").append(stringResource(R.string.low))
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clearAndSetSemantics { contentDescription = spoken }
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(size)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokePx = 6.dp.toPx()
                val inset = strokePx / 2
                val shape = if (ring.caseShaped) {
                    roundedSquareFromTop(Rect(Offset(inset, inset), Size(this.size.width - strokePx, this.size.height - strokePx)), cornerFraction = 0.32f)
                } else {
                    circleFromTop(Rect(Offset(inset, inset), Size(this.size.width - strokePx, this.size.height - strokePx)))
                }
                if (level == null) {
                    drawPath(
                        shape, missingTrack,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 5.dp.toPx())))
                    )
                } else {
                    drawPath(shape, track, style = Stroke(width = strokePx))
                    if (progress > 0f) {
                        val measure = PathMeasure().apply { setPath(shape, false) }
                        val arc = Path()
                        measure.getSegment(0f, measure.length * progress, arc, true)
                        drawPath(arc, arcColor, style = Stroke(width = strokePx, cap = StrokeCap.Round))
                    }
                }
            }
            if (level == null) {
                Text("–", style = MaterialTheme.typography.headlineSmall, color = missingTrack)
            } else {
                Text(
                    text = buildAnnotatedString {
                        append(level.toString())
                        withStyle(SpanStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal, color = MaterialTheme.colorScheme.onSurfaceVariant)) {
                            append("%")
                        }
                    },
                    style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum", letterSpacing = (-0.5).sp),
                    fontWeight = FontWeight.SemiBold,
                    color = if (low) amber else ink,
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 8.dp)
        ) {
            if (ring.charging) {
                Icon(LocalIcons.current.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(2.dp))
            }
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (low) {
                Text(
                    " " + stringResource(R.string.low),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = amber
                )
            }
        }
    }
}

/** A circle path that starts at 12 o'clock and runs clockwise. */
private fun circleFromTop(bounds: Rect) = Path().apply {
    arcTo(bounds, -90f, 359.99f, forceMoveTo = true)
}

/** A rounded square that starts at the top center and runs clockwise. */
private fun roundedSquareFromTop(b: Rect, cornerFraction: Float) = Path().apply {
    val r = b.width * cornerFraction
    moveTo(b.center.x, b.top)
    lineTo(b.right - r, b.top)
    arcTo(Rect(b.right - 2 * r, b.top, b.right, b.top + 2 * r), -90f, 90f, false)
    lineTo(b.right, b.bottom - r)
    arcTo(Rect(b.right - 2 * r, b.bottom - 2 * r, b.right, b.bottom), 0f, 90f, false)
    lineTo(b.left + r, b.bottom)
    arcTo(Rect(b.left, b.bottom - 2 * r, b.left + 2 * r, b.bottom), 90f, 90f, false)
    lineTo(b.left, b.top + r)
    arcTo(Rect(b.left, b.top, b.left + 2 * r, b.top + 2 * r), 180f, 90f, false)
    lineTo(b.center.x, b.top)
}

data class ListeningModeOption(
    val value: Int,
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
)

/**
 * The chosen listening mode is a wide pill with its name; the others are icon
 * pills of the same height. Widths animate so the choice slides into place.
 */
@Composable
fun ListeningModeChips(
    options: List<ListeningModeOption>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val gap = 8.dp
        val compact = if (options.size > 3) 52.dp else 64.dp
        val wide = maxWidth - compact * (options.size - 1) - gap * (options.size - 1)
        Row(
            horizontalArrangement = Arrangement.spacedBy(gap),
            modifier = Modifier.selectableGroup()
        ) {
            options.forEach { option ->
                val isSelected = option.value == selected
                val width by animateDpAsState(
                    targetValue = if (isSelected) wide else compact,
                    animationSpec = tween(250, easing = FastOutSlowInEasing),
                    label = "chipWidth"
                )
                val container by animateColorAsState(
                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                    animationSpec = tween(200),
                    label = "chipColor"
                )
                val content = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                val name = stringResource(option.label)
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .width(width)
                        .height(56.dp)
                        .clip(CircleShape)
                        .background(container)
                        .selectable(
                            selected = isSelected,
                            role = Role.RadioButton,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(),
                            onClick = {
                                if (!isSelected) {
                                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                    onSelect(option.value)
                                }
                            }
                        )
                        .semantics { contentDescription = name }
                        .padding(horizontal = 12.dp)
                ) {
                    Icon(
                        painter = painterResource(option.icon),
                        contentDescription = null,
                        tint = content,
                        modifier = Modifier.size(28.dp)
                    )
                    if (isSelected && width > compact + 24.dp) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = name,
                            color = content,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            // Already announced through the chip's description.
                            modifier = Modifier.clearAndSetSemantics { },
                            autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 15.sp),
                        )
                    }
                }
            }
        }
    }
}
