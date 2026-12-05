package com.aimfirststudios.walkrpg.ui.animation

import androidx.compose.runtime.Composable

private object NoOpPlatformHaptics : PlatformHaptics {
    override fun tick() = Unit
}

@Composable
actual fun rememberPlatformHaptics(): PlatformHaptics = NoOpPlatformHaptics
