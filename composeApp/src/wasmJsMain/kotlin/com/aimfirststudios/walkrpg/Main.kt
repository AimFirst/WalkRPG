package com.aimfirststudios.walkrpg

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.aimfirststudios.walkrpg.domain.steps.createDefaultStepSource
import kotlinx.browser.document

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val body = document.body ?: return
    ComposeViewport(body) {
        App(platformStepSource = createDefaultStepSource())
    }
}
