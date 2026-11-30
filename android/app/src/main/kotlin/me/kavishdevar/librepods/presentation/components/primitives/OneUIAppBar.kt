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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.lerp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import me.kavishdevar.librepods.R
import kotlin.math.max
import kotlin.math.roundToInt

private val OneUIToolbarHeight = 56.dp

/**
 * One UI's expanded app bar: the title sits large and centered in an empty
 * "viewing area" at the top of the screen, and the back button and actions sit
 * in the toolbar row below it, within thumb reach. Scrolling the content
 * collapses the viewing area and the title slides into the toolbar row.
 *
 * Title layout adapted from SkyFever/librepods (GPL-3.0).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OneUIAppBar(
    title: String,
    navigateBack: (() -> Unit)?,
    scrollBehavior: TopAppBarScrollBehavior,
    containerColor: Color,
    expandable: Boolean = true,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val density = LocalDensity.current
    val windowHeight = with(density) { LocalWindowInfo.current.containerSize.height.toDp() }
    // About a quarter of the screen, and none at all on short (landscape) windows
    // where it would leave no room for content.
    val viewingAreaHeight: Dp = if (!expandable || windowHeight < 560.dp) 0.dp else min(windowHeight * 0.25f, 200.dp)
    val viewingAreaPx = with(density) { viewingAreaHeight.toPx() }

    SideEffect {
        if (scrollBehavior.state.heightOffsetLimit != -viewingAreaPx) {
            scrollBehavior.state.heightOffsetLimit = -viewingAreaPx
        }
    }

    val expansion = if (viewingAreaPx == 0f) 0f else (1f - scrollBehavior.state.collapsedFraction).coerceIn(0f, 1f)
    val currentHeight = OneUIToolbarHeight + with(density) { (viewingAreaPx + scrollBehavior.state.heightOffset).coerceAtLeast(0f).toDp() }

    val titleStyle = lerp(
        MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.SemiBold),
        expansion,
    )

    Layout(
        modifier = Modifier
            .fillMaxWidth()
            .background(containerColor)
            .windowInsetsPadding(TopAppBarDefaults.windowInsets)
            .height(currentHeight)
            .clipToBounds(),
        content = {
            Row {
                if (navigateBack != null) {
                    IconButton(onClick = navigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.back),
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
            Row(content = actions)
            Text(
                text = title,
                modifier = Modifier.semantics { heading() },
                color = MaterialTheme.colorScheme.onSurface,
                style = titleStyle,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val barHeight = OneUIToolbarHeight.roundToPx().coerceAtMost(height)
        val edge = 4.dp.roundToPx()

        val nav = measurables[0].measure(Constraints(maxWidth = width, maxHeight = barHeight))
        val actionRow = measurables[1].measure(
            Constraints(maxWidth = (width - nav.width - 2 * edge).coerceAtLeast(0), maxHeight = barHeight)
        )

        val collapsedStart = if (nav.width > 0) nav.width + edge else 20.dp.roundToPx()
        val collapsedWidth = (width - collapsedStart - actionRow.width - 2 * edge).coerceAtLeast(0)
        val expandedWidth = (width - 48.dp.roundToPx()).coerceAtLeast(0)
        val titleWidth = (collapsedWidth + (expandedWidth - collapsedWidth) * expansion).roundToInt()
        val titlePlaceable = measurables[2].measure(Constraints(maxWidth = titleWidth, maxHeight = height))

        // Interpolate between the centered spot in the viewing area and the leading
        // spot in the toolbar row; one title node, so nothing fades or jumps.
        val expandedX = (width - titlePlaceable.width) / 2f
        val expandedY = (height - barHeight - titlePlaceable.height) / 2f
        val collapsedY = height - barHeight + (barHeight - titlePlaceable.height) / 2f
        val titleX = (collapsedStart + (expandedX - collapsedStart) * expansion)
            .coerceIn(0f, max(0f, (width - titlePlaceable.width).toFloat()))
        val titleY = (collapsedY + (expandedY - collapsedY) * expansion)
            .coerceIn(0f, max(0f, (height - titlePlaceable.height).toFloat()))

        layout(width, height) {
            nav.placeRelative(edge, height - barHeight + (barHeight - nav.height) / 2)
            actionRow.placeRelative(
                (width - actionRow.width - edge).coerceAtLeast(0),
                height - barHeight + (barHeight - actionRow.height) / 2
            )
            titlePlaceable.placeRelative(titleX.roundToInt(), titleY.roundToInt())
        }
    }
}
