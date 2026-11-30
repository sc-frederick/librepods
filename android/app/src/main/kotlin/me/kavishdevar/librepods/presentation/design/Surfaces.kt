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

package me.kavishdevar.librepods.presentation.design

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * The two surfaces every screen is built from: the page behind everything and
 * the cards/list groups on top of it. Each design system maps them to different
 * color scheme roles, so components should read these instead of picking
 * colorScheme roles themselves.
 */
@Immutable
data class LibrePodsSurfaces(
    val page: Color,
    val card: Color,
)

val LocalSurfaces = staticCompositionLocalOf {
    LibrePodsSurfaces(page = Color.Unspecified, card = Color.Unspecified)
}
