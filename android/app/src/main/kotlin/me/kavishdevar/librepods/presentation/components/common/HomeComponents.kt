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

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.alpha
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

enum class BatteryPart { Left, Right, Case, Headset }

enum class Whereabouts { InEar, InCase, Out }

data class BatteryRing(
    val part: BatteryPart,
    @StringRes val label: Int,
    /** 0..100, or null when that part isn't reachable right now. */
    val level: Int?,
    val charging: Boolean = false,
    /** Where a bud is, when the AirPods report it; null for the case or when unknown. */
    val whereabouts: Whereabouts? = null,
) {
    /** The case is drawn as a rounded square, like the case itself. */
    val caseShaped: Boolean get() = part == BatteryPart.Case
}

/** Amber that keeps 4.5:1 on the page in both themes. */
@Composable
private fun lowColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) Color(0xFFF0B75A) else Color(0xFF8F5B00)

/**
 * Battery for each part of the AirPods: a filled silhouette of the bud or case
 * inside an ink ring, the percentage underneath. [background] is the color
 * behind the rings; the silhouettes' details are cut out in it.
 */
@Composable
fun BatteryRings(rings: List<BatteryRing>, background: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.Top,
    ) {
        rings.forEachIndexed { i, ring ->
            // The buds read as a pair; the case stands a little apart.
            if (i > 0) Spacer(Modifier.width(if (ring.caseShaped) 24.dp else 8.dp))
            RingGauge(ring, background)
        }
    }
}

@Composable
fun RingGauge(ring: BatteryRing, background: Color, size: Dp = 88.dp) {
    val level = ring.level?.takeIf { it in 0..100 }
    val missing = level == null
    val low = level != null && level < LOW_BATTERY_THRESHOLD && !ring.charging
    val dark = background.luminance() < 0.5f
    val ink = MaterialTheme.colorScheme.onSurface
    val track = ink.copy(alpha = 0.12f)
    val missingTrack = ink.copy(alpha = 0.32f)
    val amber = lowColor()
    val arcColor = if (low) amber else ink
    // White silhouettes on dark backgrounds, ink on light ones, like the system widgets.
    val glyphBody = if (dark) Color.White else ink
    val glyphTip = if (dark) Color(0xFFC4C7D2) else lerp(ink, background, 0.38f)
    val chargingLed = if (dark) Color(0xFF6DD58C) else Color(0xFF1B8A3C)
    val progress by animateFloatAsState(
        targetValue = (level ?: 0) / 100f,
        animationSpec = tween(300, easing = FastOutSlowInEasing),
        label = "battery"
    )

    val label = stringResource(ring.label)
    val spoken = buildString {
        append(label).append(", ")
        if (missing) append(stringResource(R.string.not_connected)) else append("$level%")
        if (ring.charging) append(", ").append(stringResource(R.string.charging))
        if (low) append(", ").append(stringResource(R.string.low))
        when (ring.whereabouts) {
            Whereabouts.InEar -> append(", ").append(stringResource(R.string.in_ear))
            Whereabouts.InCase -> append(", ").append(stringResource(R.string.in_case))
            else -> {}
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(size)
            .clearAndSetSemantics { contentDescription = spoken }
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(size)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokePx = 6.dp.toPx()
                val inset = strokePx / 2
                val bounds = Rect(Offset(inset, inset), Size(this.size.width - strokePx, this.size.height - strokePx))
                val shape = if (ring.caseShaped) roundedSquareFromTop(bounds, cornerFraction = 0.32f) else circleFromTop(bounds)
                if (missing) {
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
            val glyphAlpha = if (missing) 0.16f else 1f
            when (ring.part) {
                BatteryPart.Case -> CaseGlyph(
                    body = glyphBody, cut = background, led = if (ring.charging) chargingLed else background,
                    modifier = Modifier.width(50.dp).height(39.dp).alpha(glyphAlpha)
                )
                else -> BudGlyph(
                    mirrored = ring.part == BatteryPart.Right,
                    body = glyphBody, tip = glyphTip, cut = background,
                    modifier = Modifier.width(39.dp).height(52.dp).alpha(glyphAlpha)
                )
            }
            if (ring.charging && !missing) {
                // Bolt badge on the top of the ring, ringed in the background color.
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = (-7).dp)
                        .size(30.dp)
                        .background(background, CircleShape)
                        .padding(3.dp)
                        .background(ink, CircleShape)
                ) {
                    Icon(LocalIcons.current.Bolt, contentDescription = null, tint = background, modifier = Modifier.size(16.dp))
                }
            }
        }
        // The number and its percent sign as one unit: proportional figures and a
        // fixed gap, so the sign sits the same distance from every number.
        Row(
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.padding(top = 6.dp)
        ) {
            val numberColor = when {
                missing -> MaterialTheme.colorScheme.onSurfaceVariant
                low -> amber
                else -> ink
            }
            Text(
                text = if (missing) "–" else level.toString(),
                style = MaterialTheme.typography.headlineSmall.copy(letterSpacing = (-0.5).sp),
                fontWeight = FontWeight.Normal,
                color = numberColor,
                modifier = Modifier.alignByBaseline()
            )
            if (!missing) {
                Spacer(Modifier.width(1.dp))
                Text(
                    text = "%",
                    style = MaterialTheme.typography.titleSmall.copy(letterSpacing = 0.sp),
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.alignByBaseline()
                )
            }
        }
        // One short status word instead of Left / Right / Case: where each part is.
        val status = when {
            missing -> stringResource(R.string.not_connected)
            low -> stringResource(R.string.low)
            ring.whereabouts == Whereabouts.InEar -> stringResource(R.string.in_ear)
            ring.whereabouts == Whereabouts.InCase -> stringResource(R.string.in_case)
            else -> ""
        }
        Text(
            text = status,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (low) FontWeight.SemiBold else FontWeight.Normal,
            color = if (low) amber else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

// AirPods Pro silhouettes, drawn on a 48x64 (bud) and 64x50 (case) grid.
private val budTip = PathParser().parsePathString("M31 15.5c5.5-2.6 11.6 1 13 7.6 1.3 6.3-1.6 12.6-6.4 13.6-4.6 1-8.8-2.2-11-6.7z").toPath()
private val budBody = PathParser().parsePathString("M20 4C10.6 4 5 10.6 5 18.5c0 3.7 1.3 6.8 3.3 9.2V55.5a5.75 5.75 0 0 0 11.5 0V34.8c1 .15 2 .2 3 .2 8.8 0 15.2-6.2 15.2-15.2C38 10.5 30.5 4 20 4Z").toPath()
private val budMesh = PathParser().parsePathString("M11.3 11.9c1.7-2.7 4.5-4.5 7.9-5.1.9-.16 1.7.45 1.8 1.3.1.8-.4 1.5-1.2 1.7-2.5.55-4.5 1.9-5.8 3.9-.45.7-1.4.9-2.1.5-.8-.5-1.05-1.5-.6-2.3Z").toPath()

@Composable
private fun BudGlyph(mirrored: Boolean, body: Color, tip: Color, cut: Color, modifier: Modifier) {
    Canvas(modifier) {
        val s = size.width / 48f
        withTransform({
            if (mirrored) scale(-1f, 1f, pivot = center)
            scale(s, s, pivot = Offset.Zero)
        }) {
            drawPath(budTip, tip)
            drawPath(budBody, body)
            drawPath(budMesh, cut)
            drawRoundRect(cut, topLeft = Offset(10.7f, 37f), size = Size(1.7f, 13f), cornerRadius = CornerRadius(0.85f))
        }
    }
}

@Composable
private fun CaseGlyph(body: Color, cut: Color, led: Color, modifier: Modifier) {
    Canvas(modifier) {
        val s = size.width / 64f
        scale(s, s, pivot = Offset.Zero) {
            drawRoundRect(body, topLeft = Offset(3f, 4f), size = Size(58f, 42f), cornerRadius = CornerRadius(15f))
            drawLine(cut, Offset(3.3f, 17.5f), Offset(60.7f, 17.5f), strokeWidth = 1.6f)
            drawCircle(led, radius = 2.2f, center = Offset(32f, 25f))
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
