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

package me.kavishdevar.librepods.presentation.design.typography

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import me.kavishdevar.librepods.R

// Geist and Geist Mono (SIL Open Font License 1.1) are variable fonts; each
// weight is an instance of the same file.
private fun variable(res: Int, vararg weights: Int) = FontFamily(
    weights.map { w ->
        Font(res, weight = FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
    }
)

val GeistFamily = variable(R.font.geist, 400, 500, 600, 700)

/** For identifiers and versions only: model numbers, serials, firmware. Never for labels. */
val GeistMonoFamily = variable(R.font.geist_mono, 400, 500)

val GeistTypography = Typography().run {
    copy(
        displayLarge = displayLarge.copy(fontFamily = GeistFamily),
        displayMedium = displayMedium.copy(fontFamily = GeistFamily),
        displaySmall = displaySmall.copy(fontFamily = GeistFamily),

        headlineLarge = headlineLarge.copy(fontFamily = GeistFamily),
        headlineMedium = headlineMedium.copy(fontFamily = GeistFamily),
        headlineSmall = headlineSmall.copy(fontFamily = GeistFamily),

        titleLarge = titleLarge.copy(fontFamily = GeistFamily, fontWeight = FontWeight.SemiBold),
        titleMedium = titleMedium.copy(fontFamily = GeistFamily),
        titleSmall = titleSmall.copy(fontFamily = GeistFamily),

        bodyLarge = bodyLarge.copy(fontFamily = GeistFamily),
        bodyMedium = bodyMedium.copy(fontFamily = GeistFamily),
        bodySmall = bodySmall.copy(fontFamily = GeistFamily),

        labelLarge = labelLarge.copy(fontFamily = GeistFamily),
        labelMedium = labelMedium.copy(fontFamily = GeistFamily),
        labelSmall = labelSmall.copy(fontFamily = GeistFamily),

        displayLargeEmphasized = displayLargeEmphasized.copy(fontFamily = GeistFamily),
        displayMediumEmphasized = displayMediumEmphasized.copy(fontFamily = GeistFamily),
        displaySmallEmphasized = displaySmallEmphasized.copy(fontFamily = GeistFamily),

        headlineLargeEmphasized = headlineLargeEmphasized.copy(fontFamily = GeistFamily),
        headlineMediumEmphasized = headlineMediumEmphasized.copy(fontFamily = GeistFamily),
        headlineSmallEmphasized = headlineSmallEmphasized.copy(fontFamily = GeistFamily),

        titleLargeEmphasized = titleLargeEmphasized.copy(fontFamily = GeistFamily, fontWeight = FontWeight.SemiBold),
        titleMediumEmphasized = titleMediumEmphasized.copy(fontFamily = GeistFamily),
        titleSmallEmphasized = titleSmallEmphasized.copy(fontFamily = GeistFamily),

        bodyLargeEmphasized = bodyLargeEmphasized.copy(fontFamily = GeistFamily),
        bodyMediumEmphasized = bodyMediumEmphasized.copy(fontFamily = GeistFamily),
        bodySmallEmphasized = bodySmallEmphasized.copy(fontFamily = GeistFamily),

        labelLargeEmphasized = labelLargeEmphasized.copy(fontFamily = GeistFamily),
        labelMediumEmphasized = labelMediumEmphasized.copy(fontFamily = GeistFamily),
        labelSmallEmphasized = labelSmallEmphasized.copy(fontFamily = GeistFamily)
    )
}
