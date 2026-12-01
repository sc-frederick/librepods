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

import me.kavishdevar.librepods.presentation.icons.AirPodsGlyph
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.constrainWidth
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
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.foundation.text.modifiers.TextAutoSizeLayoutScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import kotlin.math.floor
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.kavishdevar.librepods.R
import me.kavishdevar.librepods.presentation.icons.LocalIcons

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
                val width = animateDpAsState(
                    targetValue = if (isSelected) wide else compact,
                    animationSpec = tween(250, easing = FastOutSlowInEasing),
                    label = "chipWidth"
                )
                val container = animateColorAsState(
                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                    animationSpec = tween(200),
                    label = "chipColor"
                )
                // Whether the name has room. The width changes every frame while a chip
                // grows; a flow hands composition only the moment it crosses the threshold,
                // where a derived state would wake the composer on every frame.
                val threshold = compact + 24.dp
                var showLabel by remember(width, threshold) {
                    mutableStateOf(Snapshot.withoutReadObservation { width.value > threshold })
                }
                LaunchedEffect(width, threshold) {
                    snapshotFlow { width.value > threshold }.collect { showLabel = it }
                }
                val content = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                val name = stringResource(option.label)
                val labelStyle = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                val labelFit = remember(name, labelStyle, LocalDensity.current, LocalLayoutDirection.current,
                    LocalFontFamilyResolver.current, LocaleList.current) { ChipLabelFit() }
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .layout { measurable, constraints ->
                            val pixels = constraints.constrainWidth(width.value.roundToPx())
                            val child = measurable.measure(constraints.copy(minWidth = pixels, maxWidth = pixels))
                            layout(child.width, child.height) { child.placeRelative(0, 0) }
                        }
                        .height(56.dp)
                        .clip(CircleShape)
                        .drawBehind { drawRect(container.value) }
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
                    if (isSelected && showLabel) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = name,
                            color = content,
                            style = labelStyle,
                            maxLines = 1,
                            softWrap = false,
                            // Already announced through the chip's description.
                            modifier = Modifier
                                .clearAndSetSemantics { }
                                .layout { measurable, constraints ->
                                    val maxWidth = labelFit.measureWidth(constraints)
                                    val child = measurable.measure(constraints.copy(maxWidth = maxWidth))
                                    layout(child.width, child.height) { child.placeRelative(0, 0) }
                                },
                            autoSize = labelFit,
                        )
                    }
                }
            }
        }
    }
}

// StepBased searches in physical pixels, including at non-linear accessibility
// font scales. A no-wrap, clipped label has a single natural width for each
// probe size, so its layout can be reused as the available width animates.
private class ChipLabelFit : TextAutoSize {
    private val thresholds = mutableMapOf<TextUnit, TextLayoutResult>()
    private var lastHeight = -1
    private var wideFitWidth = Constraints.Infinity

    // Above this boundary every probe fits, including the chosen font. Text
    // keeps the same natural width. The enclosing Row still moves it each frame.
    fun measureWidth(constraints: Constraints): Int {
        if (constraints.maxHeight == lastHeight && constraints.maxWidth >= wideFitWidth &&
            thresholds.values.none { it.multiParagraph.intrinsics.hasStaleResolvedFonts }) {
            return maxOf(constraints.minWidth, wideFitWidth)
        }
        return constraints.maxWidth
    }

    override fun equals(other: Any?) = this === other
    override fun hashCode() = System.identityHashCode(this)

    override fun TextAutoSizeLayoutScope.getFontSize(constraints: Constraints, text: AnnotatedString): TextUnit {
        if (lastHeight != constraints.maxHeight) {
            thresholds.clear()
            wideFitWidth = Constraints.Infinity
            lastHeight = constraints.maxHeight
        }

        var allFit = true
        var requiredWidth = 0
        fun fits(pixels: Float): Boolean {
            val size = pixels.toSp()
            val cached = thresholds[size]
            val probe = if (cached != null && !cached.multiParagraph.intrinsics.hasStaleResolvedFonts) {
                cached
            } else {
                if (cached != null) wideFitWidth = Constraints.Infinity
                performLayout(Constraints(maxHeight = constraints.maxHeight), text, size).also {
                    thresholds[size] = it
                }
            }
            requiredWidth = maxOf(requiredWidth, probe.size.width)
            val fits = !probe.didOverflowHeight && probe.multiParagraph.width <= constraints.maxWidth
            if (!fits) allFit = false
            return fits
        }

        val minimum = 11.sp.toPx()
        val maximum = 15.sp.toPx()
        val step = 0.25.sp.toPx()
        var low = minimum
        var high = maximum
        while (high - low >= step) {
            val mid = (low + high) / 2
            if (fits(mid)) low = mid else high = mid
        }
        val lowerStep = minimum + floor((low - minimum) / step) * step
        val next = lowerStep + step
        val chosen = (if (next <= maximum && fits(next)) next else lowerStep).toSp()
        // The rounded-down step is not necessarily one of the probed sizes.
        val chosenLayout = thresholds[chosen]
        if (allFit && chosenLayout != null && !chosenLayout.multiParagraph.intrinsics.hasStaleResolvedFonts &&
            !chosenLayout.didOverflowHeight && chosenLayout.size.width <= constraints.maxWidth) {
            wideFitWidth = maxOf(requiredWidth, chosenLayout.size.width)
        }
        return chosen
    }
}
