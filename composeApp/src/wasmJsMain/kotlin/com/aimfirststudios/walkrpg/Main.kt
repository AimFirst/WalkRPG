package com.aimfirststudios.walkrpg

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.aimfirststudios.walkrpg.domain.steps.createDefaultStepSource
import kotlinx.browser.document

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val container = document.getElementById("kinhearth-root") ?: document.body ?: return
    ComposeViewport(container) {
        App(platformStepSource = createDefaultStepSource())
    }
}
