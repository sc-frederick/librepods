package me.kavishdevar.librepods.presentation.navigation

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf

val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

val LocalTransitionProgress = compositionLocalOf { 0f }
val LocalIsCurrentEntry = compositionLocalOf { false }

/**
 * Whether the screen is sliding in or out right now. Call it in a draw or layer block, not
 * during composition: it reads the transition offset, which changes every frame.
 */
val LocalScreenInTransition = staticCompositionLocalOf<() -> Boolean> { { false } }
