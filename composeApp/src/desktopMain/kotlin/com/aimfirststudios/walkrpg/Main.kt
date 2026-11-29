package com.aimfirststudios.walkrpg

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.aimfirststudios.walkrpg.domain.steps.createDefaultStepSource

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Kinhearth — Citadel & Sanctuary",
        state = rememberWindowState(width = 1100.dp, height = 780.dp),
    ) {
        App(platformStepSource = createDefaultStepSource())
    }
}
