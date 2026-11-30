package com.aimfirststudios.walkrpg.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.catalog.WorldBossTemplate
import com.kinhearth.ui.sprites.SpriteStripAnimator
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Displays a Weekly World Boss's 48x48 animated pixel-art sprite strip at [spriteSize]
 * with nearest-neighbor pixel fidelity (`FilterQuality.None`) and a damped hit-flash /
 * recoil shake whenever [hitPulseCount] increments.
 */
@Composable
fun WorldBossAnimatedSprite(
    template: WorldBossTemplate,
    spriteSize: Dp = 112.dp,
    defeated: Boolean = false,
    hitPulseCount: Int = 0,
    hitDelayMillis: Long = 0L,
    modifier: Modifier = Modifier,
) {
    val shakeOffsetDp = remember(template.bossKey) { Animatable(0f) }
    val hitFlashAlpha = remember(template.bossKey) { Animatable(0f) }

    LaunchedEffect(hitPulseCount) {
        if (hitPulseCount <= 0) return@LaunchedEffect
        if (hitDelayMillis > 0L) {
            delay(hitDelayMillis)
        }
        coroutineScope {
            launch {
                hitFlashAlpha.snapTo(0.55f)
                hitFlashAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
                )
            }
            launch {
                val recoilKeyframes = listOf(-7f, 6f, -4.5f, 3f, -1.5f, 0f)
                for (targetDp in recoilKeyframes) {
                    shakeOffsetDp.animateTo(
                        targetValue = targetDp,
                        animationSpec = tween(durationMillis = 42),
                    )
                }
            }
        }
    }

    val elementColor = template.element.badgeColor()
    val flashFraction = (hitFlashAlpha.value / 0.55f).coerceIn(0f, 1f)
    val frameBorderColor = lerp(
        start = elementColor.copy(alpha = 0.45f),
        stop = KinhearthPalette.ErrorCrimson,
        fraction = flashFraction,
    )
    val bossMonogram = remember(template.bossKey, template.bossName) {
        template.bossName
            .split(" ")
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .ifBlank { "WB" }
    }

    Surface(
        color = elementColor.copy(alpha = 0.18f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, frameBorderColor),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier.padding(6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(
                modifier = Modifier
                    .size(width = spriteSize * 0.72f, height = spriteSize * 0.18f)
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp),
            ) {
                drawOval(
                    color = Color.Black.copy(alpha = if (defeated) 0.20f else 0.36f),
                    topLeft = Offset.Zero,
                    size = Size(size.width, size.height),
                )
            }

            SpriteStripAnimator(
                entity = template,
                alpha = if (defeated) 0.55f else 1f,
                fallbackTint = elementColor,
                fallbackBadgeText = bossMonogram,
                colorFilter = if (hitFlashAlpha.value > 0.01f) {
                    ColorFilter.tint(
                        color = KinhearthPalette.ErrorCrimson.copy(alpha = hitFlashAlpha.value),
                        blendMode = BlendMode.SrcAtop,
                    )
                } else {
                    null
                },
                contentDescription = template.bossName,
                modifier = Modifier
                    .size(spriteSize)
                    .graphicsLayer {
                        translationX = shakeOffsetDp.value.dp.toPx()
                    },
            )
        }
    }
}
