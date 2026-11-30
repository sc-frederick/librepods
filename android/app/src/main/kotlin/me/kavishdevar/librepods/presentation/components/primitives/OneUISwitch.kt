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

package me.kavishdevar.librepods.presentation.components.primitives

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import me.kavishdevar.librepods.presentation.design.LocalAccessibilitySettings

/**
 * Samsung-style switch: a short pill track with a larger white thumb that
 * overhangs it. The thumb's ring and the track turn the accent color when on.
 */
@Composable
fun OneUISwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val haptics = LocalHapticFeedback.current
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val differentiateWithoutColor = LocalAccessibilitySettings.current.differentiateWithoutColor

    val accent = MaterialTheme.colorScheme.primary
    val offTrack = if (dark) Color(0xFF4A4A4A) else Color(0xFFD5D5D7)
    val offRing = if (dark) Color(0xFF6E6E6E) else Color(0xFFB4B4B6)
    val thumbFill = if (dark) Color(0xFF242424) else Color.White

    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        // A tap, not a drag: settle without overshoot.
        animationSpec = spring(dampingRatio = 1f, stiffness = 700f),
        label = "oneui-switch",
    )
    val trackColor by animateColorAsState(if (checked) accent else offTrack, label = "oneui-switch-track")
    val ringColor by animateColorAsState(if (checked) accent else offRing, label = "oneui-switch-ring")
    val alpha = if (enabled) 1f else 0.4f

    Canvas(
        modifier = modifier
            .size(width = 48.dp, height = 28.dp)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onValueChange = {
                    haptics.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                    onCheckedChange(it)
                },
            )
    ) {
        val thumbRadius = 11.dp.toPx()
        val ring = 2.dp.toPx()
        val trackHeight = 18.dp.toPx()
        val trackTop = (size.height - trackHeight) / 2f
        val inset = 3.dp.toPx()

        drawRoundRect(
            color = trackColor.copy(alpha = trackColor.alpha * alpha),
            topLeft = Offset(inset, trackTop),
            size = Size(size.width - inset * 2, trackHeight),
            cornerRadius = CornerRadius(trackHeight / 2f),
        )

        val startX = thumbRadius + ring / 2f
        val endX = size.width - thumbRadius - ring / 2f
        val center = Offset(startX + (endX - startX) * progress, size.height / 2f)
        drawCircle(color = thumbFill.copy(alpha = alpha.coerceAtLeast(0.85f)), radius = thumbRadius, center = center)
        drawCircle(color = ringColor.copy(alpha = alpha), radius = thumbRadius - ring / 2f, center = center, style = Stroke(ring))

        if (differentiateWithoutColor) {
            // A small mark inside the thumb so the state does not rely on color.
            if (checked) {
                drawLine(ringColor, Offset(center.x, center.y - 4.dp.toPx()), Offset(center.x, center.y + 4.dp.toPx()), strokeWidth = ring)
            } else {
                drawCircle(ringColor, radius = 3.5.dp.toPx(), center = center, style = Stroke(ring * 0.75f))
            }
        }
    }
}
