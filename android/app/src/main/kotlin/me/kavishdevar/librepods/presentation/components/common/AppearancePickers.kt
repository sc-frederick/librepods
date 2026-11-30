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

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import me.kavishdevar.librepods.R
import me.kavishdevar.librepods.data.app.DesignSystem
import me.kavishdevar.librepods.data.app.NightTheme
import me.kavishdevar.librepods.presentation.design.LocalSurfaces

/**
 * Material or One UI, as two tiles with a tiny sketch of each. The Apple
 * design is no longer offered; existing Apple users are shown Material.
 */
@Composable
fun DesignTiles(
    selected: DesignSystem,
    onSelect: (DesignSystem) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        DesignTile(
            label = stringResource(R.string.material),
            selected = selected != DesignSystem.OneUI,
            onClick = { onSelect(DesignSystem.Material) },
            modifier = Modifier.weight(1f),
        ) { MaterialSketch() }
        DesignTile(
            label = stringResource(R.string.one_ui),
            selected = selected == DesignSystem.OneUI,
            onClick = { onSelect(DesignSystem.OneUI) },
            modifier = Modifier.weight(1f),
        ) { OneUISketch() }
    }
}

@Composable
private fun DesignTile(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sketch: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .background(LocalSurfaces.current.card, shape)
            .border(2.dp, if (selected) MaterialTheme.colorScheme.primary else Color.Transparent, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .background(LocalSurfaces.current.page, RoundedCornerShape(12.dp))
                .padding(8.dp)
        ) { sketch() }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun MaterialSketch() {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.fillMaxWidth(0.6f).height(14.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp)))
        Box(Modifier.fillMaxWidth().height(14.dp).background(LocalSurfaces.current.card, RoundedCornerShape(4.dp)))
        Box(Modifier.fillMaxWidth().height(14.dp).background(LocalSurfaces.current.card, RoundedCornerShape(4.dp)))
    }
}

@Composable
private fun OneUISketch() {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("Aa", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Box(Modifier.fillMaxWidth().height(14.dp).background(LocalSurfaces.current.card, RoundedCornerShape(8.dp)))
        Box(Modifier.fillMaxWidth().height(14.dp).background(LocalSurfaces.current.card, RoundedCornerShape(8.dp)))
    }
}

/** Light / System / Dark as one segmented control. */
@Composable
fun ThemeSegmented(
    selected: NightTheme,
    onSelect: (NightTheme) -> Unit,
) {
    val options = listOf(
        NightTheme.Light to R.string.light,
        NightTheme.System to R.string.system,
        NightTheme.Dark to R.string.dark,
    )
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, (theme, label) ->
            SegmentedButton(
                selected = selected == theme,
                onClick = { onSelect(theme) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
            ) {
                Text(stringResource(label))
            }
        }
    }
}
