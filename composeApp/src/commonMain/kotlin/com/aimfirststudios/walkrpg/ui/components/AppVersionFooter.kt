package com.aimfirststudios.walkrpg.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.config.AppBuildInfo
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette

@Composable
fun AppVersionFooter(modifier: Modifier = Modifier) {
    val shaSuffix = AppBuildInfo.GIT_SHA
        .takeIf { it.isNotBlank() && it != "local" }
        ?.let { " ($it)" }
        ?: ""
    Text(
        text = "Kinhearth v${AppBuildInfo.VERSION_NAME}$shaSuffix",
        style = MaterialTheme.typography.labelSmall,
        color = KinhearthPalette.MutedSage.copy(alpha = 0.65f),
        textAlign = TextAlign.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    )
}
