package com.aimfirststudios.walkrpg.ui.animation

import androidx.compose.runtime.Composable

/**
 * Lightweight cross-platform tactile feedback abstraction.
 * Android uses Compose's [LocalHapticFeedback]; Wasm and Desktop are clean no-ops.
 */
interface PlatformHaptics {
    fun tick()
}

@Composable
expect fun rememberPlatformHaptics(): PlatformHaptics
