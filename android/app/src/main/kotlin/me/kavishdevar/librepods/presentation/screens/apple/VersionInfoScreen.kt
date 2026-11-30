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

package me.kavishdevar.librepods.presentation.screens.apple

import me.kavishdevar.librepods.presentation.design.typography.GeistMonoFamily
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.kavishdevar.librepods.R
import me.kavishdevar.librepods.presentation.components.primitives.StyledList
import me.kavishdevar.librepods.presentation.components.primitives.styledListItem
import me.kavishdevar.librepods.presentation.components.primitives.StyledScaffold
import me.kavishdevar.librepods.presentation.viewmodel.AppleViewModel

@Composable
fun VersionScreen(
    viewModel: AppleViewModel,
    navigateBack: (() -> Unit)?
) {
    val uiState by viewModel.uiState.collectAsState()

    val metadata = uiState.metadata

    StyledScaffold(
        title = stringResource(R.string.about_these_airpods),
        navigateBack = navigateBack
    ) { topPadding, bottomPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(topPadding))
            // Identifiers are set in Geist Mono so similar characters (0/O, 1/l) stay apart.
            val rows = listOf(
                R.string.model_name to (metadata.modelName to false),
                R.string.model_number to (metadata.modelNumber to true),
                R.string.serial_number to (metadata.serialNumber to true),
                R.string.left_serial_number to (metadata.leftSerialNumber to true),
                R.string.right_serial_number to (metadata.rightSerialNumber to true),
                R.string.firmware to (metadata.version3 to true),
            ).filter { it.second.first.isNotBlank() }
            StyledList {
                rows.forEach { (label, value) ->
                    val (text, mono) = value
                    styledListItem(
                        contentText = stringResource(label),
                        supportingContent = {
                            Text(
                                text = text,
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = if (mono) GeistMonoFamily else null,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        enabled = false
                    )
                }
            }
            Spacer(modifier = Modifier.height(bottomPadding))
        }
    }
}
