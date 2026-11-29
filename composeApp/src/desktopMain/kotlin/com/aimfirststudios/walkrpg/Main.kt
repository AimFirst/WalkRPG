package com.aimfirststudios.walkrpg

import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.aimfirststudios.walkrpg.domain.steps.createDefaultStepSource
import java.awt.Taskbar
import java.awt.image.BufferedImage
import javax.imageio.ImageIO

private fun loadDesktopIconImage(): BufferedImage? = runCatching {
    Thread.currentThread().contextClassLoader
        ?.getResourceAsStream("icon.png")
        ?.use(ImageIO::read)
}.getOrNull()

fun main() = application {
    val desktopIconImage = loadDesktopIconImage()
    if (desktopIconImage != null) {
        runCatching {
            if (Taskbar.isTaskbarSupported()) {
                val taskbar = Taskbar.getTaskbar()
                if (taskbar.isSupported(Taskbar.Feature.ICON_IMAGE)) {
                    taskbar.iconImage = desktopIconImage
                }
            }
        }
    }
    val windowIcon = desktopIconImage?.let {
        BitmapPainter(
            image = it.toComposeImageBitmap(),
            filterQuality = FilterQuality.None,
        )
    }

    Window(
        onCloseRequest = ::exitApplication,
        title = "Kinhearth — Citadel & Sanctuary",
        icon = windowIcon,
        state = rememberWindowState(width = 1100.dp, height = 780.dp),
    ) {
        App(platformStepSource = createDefaultStepSource())
    }
}
