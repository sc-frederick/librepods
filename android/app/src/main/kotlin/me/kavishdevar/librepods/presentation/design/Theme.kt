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

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.materialkolor.material3.rememberDynamicColorScheme
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.LocalHazePerformanceMode
import dev.chrisbanes.haze.blur.HazeBlurDefaults
import dev.chrisbanes.haze.blur.LocalHazeBlurStyle
import dev.chrisbanes.haze.blur.materials.HazeMaterials
import dev.chrisbanes.haze.glass.GlassAccessibilitySettings
import dev.chrisbanes.haze.glass.LocalGlassAccessibilitySettings
import me.kavishdevar.librepods.data.app.AccessibilitySettings
import me.kavishdevar.librepods.data.app.ColorStyle
import me.kavishdevar.librepods.data.app.Design
import me.kavishdevar.librepods.data.app.DesignSystem
import me.kavishdevar.librepods.data.app.FontFamilyOption
import me.kavishdevar.librepods.data.app.FontSettings
import me.kavishdevar.librepods.data.app.IconStyle
import me.kavishdevar.librepods.data.app.LibrePodsHazeBlurStyle
import me.kavishdevar.librepods.presentation.design.typography.GeistTypography
import me.kavishdevar.librepods.presentation.design.typography.InterTypography
import me.kavishdevar.librepods.presentation.design.typography.RobotoFlexTypography
import me.kavishdevar.librepods.presentation.icons.AppleIcons
import me.kavishdevar.librepods.presentation.icons.LocalIcons
import me.kavishdevar.librepods.presentation.icons.MaterialIcons

val ColorScheme.sectionHeader: Color
    get() = onBackground.copy(alpha = 0.6f)

// Every role is set explicitly. Roles left out of darkColorScheme()/lightColorScheme()
// fall back to the Material baseline palette, which is purple, and that leaked into
// disabled rows, dialogs and sheets.
private val AppleDarkColorScheme = darkColorScheme(
    primary = Color(0xFF0091FF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF003258),
    onPrimaryContainer = Color(0xFFB3D9FF),
    inversePrimary = Color(0xFF0088FF),
    secondary = Color(0xFF8E8E93),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF366AA8),
    onSecondaryContainer = Color(0xFFF2F0E8),
    tertiary = Color(0xFFEA7B00),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF5C3100),
    onTertiaryContainer = Color(0xFFFFDCBE),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF1C1C1E),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF2C2C2E),
    onSurfaceVariant = Color(0xFFAEAEB2),
    surfaceTint = Color(0xFF0091FF),
    inverseSurface = Color(0xFFF2F2F7),
    inverseOnSurface = Color(0xFF000000),
    error = Color(0xFFFF453A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF545458),
    outlineVariant = Color(0xFF38383A),
    scrim = Color(0x8C000000),
    surfaceBright = Color(0xFF2C2C2E),
    surfaceDim = Color(0x40888888),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF2C2C2E),
    surfaceContainer = Color(0xFF000000),
    surfaceContainerHigh = Color(0xFF1C1C1E),
    surfaceContainerHighest = Color(0xFF545454),
)

private val AppleLightColorScheme = lightColorScheme(
    primary = Color(0xFF0088FF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFB3D9FF),
    onPrimaryContainer = Color(0xFF003258),
    inversePrimary = Color(0xFF0091FF),
    secondary = Color(0xFF8E8E93),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF6BC0FF),
    onSecondaryContainer = Color(0xFF183B56),
    tertiary = Color(0xFFEA7B00),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDCBE),
    onTertiaryContainer = Color(0xFF4A2800),
    background = Color(0xFFF2F2F7),
    onBackground = Color(0xFF000000),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF000000),
    surfaceVariant = Color(0xFFE5E5EA),
    onSurfaceVariant = Color(0xFF6C6C70),
    surfaceTint = Color(0xFF0088FF),
    inverseSurface = Color(0xFF1C1C1E),
    inverseOnSurface = Color(0xFFFFFFFF),
    error = Color(0xFFFF3B30),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFFC6C6C8),
    outlineVariant = Color(0xFFE5E5EA),
    scrim = Color(0xD9F2F2F7),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0x40D9D9D9),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFE7E7E7),
    surfaceContainer = Color(0xFFF2F2F7),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFF8D8D8D),
)

// One UI tokens are approximations from Samsung's public design guidance and
// screenshots, not Samsung framework constants. Palette values follow the
// SkyFever/librepods One UI theme (GPL-3.0).
private val OneUIDarkColorScheme = darkColorScheme(
    primary = Color(0xFF5C94FF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF1C3A73),
    onPrimaryContainer = Color(0xFFDCE9FF),
    inversePrimary = Color(0xFF3878F5),
    secondary = Color(0xFF9E9E9E),
    onSecondary = Color(0xFF000000),
    secondaryContainer = Color(0xFF2B2B2B),
    onSecondaryContainer = Color(0xFFFAFAFA),
    tertiary = Color(0xFFFF9F2E),
    onTertiary = Color(0xFF000000),
    tertiaryContainer = Color(0xFF5A3300),
    onTertiaryContainer = Color(0xFFFFDDB8),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFAFAFA),
    surface = Color(0xFF171717),
    onSurface = Color(0xFFFAFAFA),
    surfaceVariant = Color(0xFF242424),
    onSurfaceVariant = Color(0xFF9E9E9E),
    surfaceTint = Color(0xFF5C94FF),
    inverseSurface = Color(0xFFFAFAFA),
    inverseOnSurface = Color(0xFF151515),
    error = Color(0xFFFF5B52),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF4A4A4A),
    outlineVariant = Color(0xFF2A2A2A),
    scrim = Color(0x99000000),
    surfaceBright = Color(0xFF242424),
    surfaceDim = Color(0xFF0D0D0D),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF111111),
    surfaceContainer = Color(0xFF000000),
    surfaceContainerHigh = Color(0xFF171717),
    surfaceContainerHighest = Color(0xFF2B2B2B),
)

private val OneUILightColorScheme = lightColorScheme(
    primary = Color(0xFF3878F5),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE9FF),
    onPrimaryContainer = Color(0xFF123C77),
    inversePrimary = Color(0xFF5C94FF),
    secondary = Color(0xFF6E6E6E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE9E9EB),
    onSecondaryContainer = Color(0xFF151515),
    tertiary = Color(0xFFF08C00),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFE2C2),
    onTertiaryContainer = Color(0xFF4A2800),
    background = Color(0xFFF2F2F4),
    onBackground = Color(0xFF151515),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF151515),
    surfaceVariant = Color(0xFFF0F0F0),
    onSurfaceVariant = Color(0xFF595959),
    surfaceTint = Color(0xFF3878F5),
    inverseSurface = Color(0xFF2B2B2B),
    inverseOnSurface = Color(0xFFFAFAFA),
    error = Color(0xFFE0362C),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFFC4C4C4),
    outlineVariant = Color(0xFFE3E3E3),
    scrim = Color(0x66000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE3E3E5),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F7F8),
    surfaceContainer = Color(0xFFF2F2F4),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFE9E9EB),
)

@Composable
fun LibrePodsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    design: Design = Design(),
    accessibilitySettings: AccessibilitySettings = AccessibilitySettings(),
    fontSettings: FontSettings = FontSettings(),
    content: @Composable () -> Unit
) {
    // This fork offers Material and One UI only. Anyone who had the Apple design
    // selected gets Material; the Apple code stays so upstream merges stay simple.
    val design = if (design.system == DesignSystem.Apple) {
        design.copy(system = DesignSystem.Material, iconStyle = IconStyle.Material)
    } else design

    val typography = when(fontSettings.fontFamilyOption) {
        FontFamilyOption.SystemDefault -> Typography()
        // The Expressive variant (weight 800-1000, 150% width, slanted) is not part of this
        // fork's type system. The value stays so stored settings from upstream still load.
        FontFamilyOption.RobotoFlex, FontFamilyOption.RobotoFlexExpressive -> RobotoFlexTypography
        FontFamilyOption.Inter -> InterTypography
        FontFamilyOption.Geist -> GeistTypography
    }

    CompositionLocalProvider(
        LocalDesign provides design,
        LocalAccessibilitySettings provides accessibilitySettings,
        LocalIcons provides when (design.iconStyle) {
            IconStyle.Material -> MaterialIcons
            IconStyle.Apple -> AppleIcons
        },
        LocalGlassAccessibilitySettings provides GlassAccessibilitySettings(
            reduceTransparency = accessibilitySettings.reduceTransparency,
            increaseContrast = accessibilitySettings.increaseContrast,
            showBorders = accessibilitySettings.showBorders,
        ),
        LocalHazePerformanceMode provides HazePerformanceMode.Fixed(design.hazePerformanceMode),
    ) {
        val context = LocalContext.current
        val colorScheme = when (design.colorStyle) {
            ColorStyle.Custom -> {
                rememberDynamicColorScheme(
                    seedColor = design.overrideMaterialColor,
                    isDark = darkTheme,
                    contrastLevel = design.contrastLevel,
                    isAmoled = design.amoledMode,
                    style = design.paletteStyle,
                )
            }
            // "Default" means the design system's own palette. Material's own palette
            // is the wallpaper (dynamic) color scheme, like every other Android app.
            ColorStyle.Default -> when (design.system) {
                DesignSystem.Apple -> if (darkTheme) AppleDarkColorScheme else AppleLightColorScheme
                DesignSystem.OneUI -> if (darkTheme) OneUIDarkColorScheme else OneUILightColorScheme
                DesignSystem.Material -> if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            ColorStyle.Wallpaper -> if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        val surfaces = when (design.system) {
            // Android 16 settings: tinted page, brighter cards on top.
            DesignSystem.Material -> if (darkTheme) {
                LibrePodsSurfaces(page = colorScheme.surface, card = colorScheme.surfaceContainerHigh)
            } else {
                LibrePodsSurfaces(page = colorScheme.surfaceContainer, card = colorScheme.surfaceBright)
            }
            DesignSystem.OneUI -> if (design.colorStyle == ColorStyle.Default) {
                LibrePodsSurfaces(page = colorScheme.background, card = colorScheme.surface)
            } else if (darkTheme) {
                LibrePodsSurfaces(page = colorScheme.surfaceContainerLowest, card = colorScheme.surfaceContainerHigh)
            } else {
                LibrePodsSurfaces(page = colorScheme.surfaceContainer, card = colorScheme.surfaceBright)
            }
            DesignSystem.Apple -> LibrePodsSurfaces(
                page = if (design.colorStyle == ColorStyle.Custom) colorScheme.surface else colorScheme.surfaceContainer,
                card = colorScheme.surfaceContainerHigh,
            )
        }

        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            typography = typography
        ) {
            val containerColor = surfaces.page.copy(0.3f)

            val hazeBlurStyle = when(design.hazeBlurStyle) {
                LibrePodsHazeBlurStyle.UltraThin -> HazeMaterials.ultraThin(containerColor).then {
                    progressive(if (design.progressiveBlurEnabled) HazeProgressive.verticalGradient(startIntensity = 1f, endIntensity = 0f) else null)
                }
                LibrePodsHazeBlurStyle.Thin -> HazeMaterials.thin(containerColor).then {
                    progressive(if (design.progressiveBlurEnabled) HazeProgressive.verticalGradient(startIntensity = 1f, endIntensity = 0f) else null)
                }
                LibrePodsHazeBlurStyle.Regular -> HazeMaterials.regular(containerColor).then {
                    progressive(if (design.progressiveBlurEnabled) HazeProgressive.verticalGradient(startIntensity = 1f, endIntensity = 0f) else null)
                }
                LibrePodsHazeBlurStyle.Thick -> HazeMaterials.thick(containerColor).then {
                    progressive(if (design.progressiveBlurEnabled) HazeProgressive.verticalGradient(startIntensity = 1f, endIntensity = 0f) else null)
                }
                LibrePodsHazeBlurStyle.UltraThick -> HazeMaterials.ultraThick(containerColor).then {
                    progressive(if (design.progressiveBlurEnabled) HazeProgressive.verticalGradient(startIntensity = 1f, endIntensity = 0f) else null)
                }
                LibrePodsHazeBlurStyle.Custom -> HazeBlurDefaults.style.then {
                    backgroundColor(containerColor)
                    blurRadius(design.hazeBlurRadius)
                    noiseFactor(design.hazeNoiseFactor)
                    alpha(design.alpha)
                    progressive(if (design.progressiveBlurEnabled) HazeProgressive.verticalGradient(startIntensity = 1f, endIntensity = 0f) else null)
                }
            }

            CompositionLocalProvider(
                LocalHazeBlurStyle provides hazeBlurStyle,
                LocalSurfaces provides surfaces,
            ) {
                content()
            }
        }
    }
}
