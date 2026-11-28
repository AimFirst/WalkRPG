package com.aimfirststudios.walkrpg.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object KinhearthPalette {
    val DeepForestBg = Color(0xFF0D1712)
    val CardPine = Color(0xFF16251E)
    val CardElevated = Color(0xFF1F3329)
    val HearthAmber = Color(0xFFE7A93D)
    val HearthAmberDark = Color(0xFF3A280B)
    val MossGreen = Color(0xFF66C487)
    val MossGreenDark = Color(0xFF143823)
    val SunberryCoral = Color(0xFFEB7356)
    val QuarrySlate = Color(0xFF8AA4B5)
    val Parchment = Color(0xFFF3EEE3)
    val MutedSage = Color(0xFFA7BBAE)
    val ErrorCrimson = Color(0xFFFF7B72)
}

private val KinhearthDarkScheme = darkColorScheme(
    primary = KinhearthPalette.HearthAmber,
    onPrimary = Color(0xFF231700),
    primaryContainer = KinhearthPalette.HearthAmberDark,
    onPrimaryContainer = Color(0xFFFFDEA6),
    secondary = KinhearthPalette.MossGreen,
    onSecondary = Color(0xFF062915),
    secondaryContainer = KinhearthPalette.MossGreenDark,
    onSecondaryContainer = Color(0xFFBDF4CE),
    tertiary = KinhearthPalette.SunberryCoral,
    onTertiary = Color(0xFF3B0D03),
    background = KinhearthPalette.DeepForestBg,
    onBackground = KinhearthPalette.Parchment,
    surface = KinhearthPalette.CardPine,
    onSurface = KinhearthPalette.Parchment,
    surfaceVariant = KinhearthPalette.CardElevated,
    onSurfaceVariant = KinhearthPalette.MutedSage,
    error = KinhearthPalette.ErrorCrimson,
)

@Composable
fun KinhearthTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KinhearthDarkScheme,
        content = content,
    )
}
