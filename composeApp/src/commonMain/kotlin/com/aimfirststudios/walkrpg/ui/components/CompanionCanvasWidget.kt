package com.aimfirststudios.walkrpg.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.presentation.CompanionReaction
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CompanionCanvasWidget(
    pet: Pet?,
    reaction: CompanionReaction,
    reactionCount: Int,
    onTapCompanion: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "companionIdle")
    val idlePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "idleWave",
    )
    val blinkCycle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "blinkCycle",
    )

    val reactionProgress = remember { Animatable(0f) }
    LaunchedEffect(reactionCount) {
        if (reactionCount > 0) {
            reactionProgress.snapTo(1f)
            reactionProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            )
        }
    }

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF13281E),
                        Color(0xFF1D3B2B),
                        Color(0xFF14241B),
                    )
                )
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = pet != null,
                onClick = onTapCompanion,
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawGladeBackdrop(idlePhase)
            val center = Offset(size.width / 2f, size.height * 0.63f)

            if (pet == null) {
                drawEmptyNest(center)
            } else {
                val reactionVal = reactionProgress.value
                val jumpOffset = sin(reactionVal * PI).toFloat() * 34f
                val idleBob = sin(idlePhase) * 6f
                val squashX = 1f + sin(reactionVal * PI * 2f).toFloat() * 0.08f
                val squashY = 1f - sin(reactionVal * PI * 2f).toFloat() * 0.06f
                val isBlinking = blinkCycle > 0.94f

                drawShadow(center, jumpOffset)

                val spriteOrigin = Offset(center.x, center.y - jumpOffset + idleBob)
                when (pet.stage) {
                    PetStage.EGG -> drawMysteryEgg(spriteOrigin, idlePhase, reactionVal)
                    PetStage.HATCHLING -> drawMosskitCreature(
                        center = spriteOrigin,
                        bodyRadius = 42f,
                        scaleX = squashX,
                        scaleY = squashY,
                        idlePhase = idlePhase,
                        isBlinking = isBlinking,
                        hasCrest = false,
                        hasGuardianHalo = false,
                    )
                    PetStage.JUVENILE -> drawMosskitCreature(
                        center = spriteOrigin,
                        bodyRadius = 50f,
                        scaleX = squashX,
                        scaleY = squashY,
                        idlePhase = idlePhase,
                        isBlinking = isBlinking,
                        hasCrest = true,
                        hasGuardianHalo = false,
                    )
                    PetStage.GUARDIAN -> drawMosskitCreature(
                        center = spriteOrigin,
                        bodyRadius = 56f,
                        scaleX = squashX,
                        scaleY = squashY,
                        idlePhase = idlePhase,
                        isBlinking = isBlinking,
                        hasCrest = true,
                        hasGuardianHalo = true,
                    )
                }

                if (reactionVal > 0.02f) {
                    drawReactionParticles(
                        origin = Offset(center.x, center.y - 58f),
                        progress = 1f - reactionVal,
                        reaction = reaction,
                    )
                }
            }
        }

        if (pet != null) {
            Text(
                text = if (pet.isEgg) "Tap egg to check warmth" else "Tap ${pet.name} to pet",
                style = MaterialTheme.typography.labelSmall,
                color = KinhearthPalette.MutedSage,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp),
            )
        }
    }
}

private fun DrawScope.drawGladeBackdrop(phase: Float) {
    // Soft hearth glow in center
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                KinhearthPalette.HearthAmber.copy(alpha = 0.16f),
                Color.Transparent,
            ),
            center = Offset(size.width * 0.5f, size.height * 0.55f),
            radius = size.minDimension * 0.65f,
        ),
        radius = size.minDimension * 0.65f,
        center = Offset(size.width * 0.5f, size.height * 0.55f),
    )

    // Mossy clearing floor ellipse
    drawOval(
        color = Color(0xFF214230),
        topLeft = Offset(size.width * 0.16f, size.height * 0.72f),
        size = Size(size.width * 0.68f, size.height * 0.20f),
    )

    // Floating woodland fireflies
    for (i in 0 until 5) {
        val angle = phase + i * 1.25f
        val fx = size.width * (0.2f + 0.15f * i) + cos(angle) * 10f
        val fy = size.height * 0.30f + sin(angle * 1.3f + i) * 18f
        drawCircle(
            color = KinhearthPalette.HearthAmber.copy(alpha = 0.45f),
            radius = 3.5f,
            center = Offset(fx, fy),
        )
    }
}

private fun DrawScope.drawShadow(center: Offset, jumpOffset: Float) {
    val shrink = (1f - (jumpOffset / 90f)).coerceIn(0.55f, 1f)
    drawOval(
        color = Color.Black.copy(alpha = 0.30f * shrink),
        topLeft = Offset(center.x - 46f * shrink, center.y + 34f),
        size = Size(92f * shrink, 20f * shrink),
    )
}

private fun DrawScope.drawEmptyNest(center: Offset) {
    drawOval(
        color = Color(0xFF5A4028),
        topLeft = Offset(center.x - 58f, center.y + 6f),
        size = Size(116f, 36f),
    )
    drawOval(
        color = Color(0xFF3D2A19),
        topLeft = Offset(center.x - 44f, center.y + 12f),
        size = Size(88f, 22f),
    )
}

private fun DrawScope.drawMysteryEgg(
    center: Offset,
    idlePhase: Float,
    reactionVal: Float,
) {
    val wobble = sin(idlePhase * 2f) * 3f + sin(reactionVal * PI * 6f).toFloat() * 8f

    // Woven nest base
    drawOval(
        color = Color(0xFF6B4C2E),
        topLeft = Offset(center.x - 54f, center.y + 18f),
        size = Size(108f, 30f),
    )

    // Egg shell
    val eggWidth = 76f
    val eggHeight = 96f
    val eggTopLeft = Offset(center.x - eggWidth / 2f + wobble, center.y - eggHeight + 34f)
    drawOval(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFFA9E5BB),
                Color(0xFF4CA871),
                Color(0xFF2B6A47),
            ),
            startY = eggTopLeft.y,
            endY = eggTopLeft.y + eggHeight,
        ),
        topLeft = eggTopLeft,
        size = Size(eggWidth, eggHeight),
    )

    // Glowing amber speckles
    val eggCenter = Offset(eggTopLeft.x + eggWidth / 2f, eggTopLeft.y + eggHeight / 2f)
    drawCircle(
        color = KinhearthPalette.HearthAmber.copy(alpha = 0.85f),
        radius = 7f,
        center = Offset(eggCenter.x - 12f, eggCenter.y - 10f),
    )
    drawCircle(
        color = KinhearthPalette.HearthAmber.copy(alpha = 0.70f),
        radius = 5f,
        center = Offset(eggCenter.x + 14f, eggCenter.y + 4f),
    )
    drawCircle(
        color = Color(0xFFDFFBE7).copy(alpha = 0.65f),
        radius = 4.5f,
        center = Offset(eggCenter.x - 4f, eggCenter.y + 16f),
    )
}

private fun DrawScope.drawMosskitCreature(
    center: Offset,
    bodyRadius: Float,
    scaleX: Float,
    scaleY: Float,
    idlePhase: Float,
    isBlinking: Boolean,
    hasCrest: Boolean,
    hasGuardianHalo: Boolean,
) {
    val rx = bodyRadius * scaleX
    val ry = bodyRadius * scaleY

    if (hasGuardianHalo) {
        drawCircle(
            color = KinhearthPalette.HearthAmber.copy(alpha = 0.75f),
            radius = bodyRadius * 1.18f,
            center = Offset(center.x, center.y - ry * 0.35f),
            style = Stroke(width = 3.5f),
        )
    }

    // Wagging leafy tail
    val tailSwing = sin(idlePhase * 2f) * 12f
    val tailPath = Path().apply {
        moveTo(center.x + rx * 0.55f, center.y + ry * 0.25f)
        quadraticTo(
            center.x + rx * 1.35f,
            center.y - ry * 0.35f + tailSwing,
            center.x + rx * 1.05f,
            center.y + ry * 0.55f + tailSwing * 0.4f,
        )
        close()
    }
    drawPath(tailPath, color = Color(0xFF3E9B63))

    // Left & right leafy ears
    val leftEar = Path().apply {
        moveTo(center.x - rx * 0.65f, center.y - ry * 0.55f)
        lineTo(center.x - rx * 0.98f, center.y - ry * 1.32f)
        lineTo(center.x - rx * 0.18f, center.y - ry * 0.85f)
        close()
    }
    val rightEar = Path().apply {
        moveTo(center.x + rx * 0.65f, center.y - ry * 0.55f)
        lineTo(center.x + rx * 0.98f, center.y - ry * 1.32f)
        lineTo(center.x + rx * 0.18f, center.y - ry * 0.85f)
        close()
    }
    drawPath(leftEar, color = Color(0xFF43A469))
    drawPath(rightEar, color = Color(0xFF43A469))

    // Main round body
    drawOval(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF7CE09D),
                Color(0xFF49AD6F),
                Color(0xFF2E7C4D),
            ),
            startY = center.y - ry,
            endY = center.y + ry,
        ),
        topLeft = Offset(center.x - rx, center.y - ry * 0.85f),
        size = Size(rx * 2f, ry * 1.75f),
    )

    // Cream belly patch
    drawOval(
        color = Color(0xFFE7F7E8).copy(alpha = 0.88f),
        topLeft = Offset(center.x - rx * 0.56f, center.y - ry * 0.05f),
        size = Size(rx * 1.12f, ry * 0.82f),
    )

    // Amber forehead gem for Juvenile / Guardian stages
    if (hasCrest) {
        val gemPath = Path().apply {
            moveTo(center.x, center.y - ry * 0.68f)
            lineTo(center.x + 8f, center.y - ry * 0.46f)
            lineTo(center.x, center.y - ry * 0.28f)
            lineTo(center.x - 8f, center.y - ry * 0.46f)
            close()
        }
        drawPath(gemPath, color = KinhearthPalette.HearthAmber)
    }

    // Eyes
    val eyeY = center.y - ry * 0.18f
    val eyeOffsetX = rx * 0.36f
    if (isBlinking) {
        drawRoundRect(
            color = Color(0xFF14281D),
            topLeft = Offset(center.x - eyeOffsetX - 7f, eyeY),
            size = Size(14f, 3.5f),
            cornerRadius = CornerRadius(2f, 2f),
        )
        drawRoundRect(
            color = Color(0xFF14281D),
            topLeft = Offset(center.x + eyeOffsetX - 7f, eyeY),
            size = Size(14f, 3.5f),
            cornerRadius = CornerRadius(2f, 2f),
        )
    } else {
        drawCircle(Color(0xFF14281D), radius = 6.5f, center = Offset(center.x - eyeOffsetX, eyeY))
        drawCircle(Color(0xFF14281D), radius = 6.5f, center = Offset(center.x + eyeOffsetX, eyeY))
        drawCircle(Color.White, radius = 2.4f, center = Offset(center.x - eyeOffsetX - 2f, eyeY - 2f))
        drawCircle(Color.White, radius = 2.4f, center = Offset(center.x + eyeOffsetX - 2f, eyeY - 2f))
    }

    // Rosy Sunberry cheeks
    drawCircle(
        color = KinhearthPalette.SunberryCoral.copy(alpha = 0.55f),
        radius = 6f,
        center = Offset(center.x - eyeOffsetX - 8f, eyeY + 11f),
    )
    drawCircle(
        color = KinhearthPalette.SunberryCoral.copy(alpha = 0.55f),
        radius = 6f,
        center = Offset(center.x + eyeOffsetX + 8f, eyeY + 11f),
    )

    // Little nose
    drawCircle(
        color = Color(0xFF1E3F2C),
        radius = 3.5f,
        center = Offset(center.x, eyeY + 8f),
    )

    // Little paws
    drawOval(
        color = Color(0xFF286B43),
        topLeft = Offset(center.x - rx * 0.55f, center.y + ry * 0.72f),
        size = Size(22f, 12f),
    )
    drawOval(
        color = Color(0xFF286B43),
        topLeft = Offset(center.x + rx * 0.55f - 22f, center.y + ry * 0.72f),
        size = Size(22f, 12f),
    )
}

private fun DrawScope.drawReactionParticles(
    origin: Offset,
    progress: Float,
    reaction: CompanionReaction,
) {
    val alpha = (1f - progress).coerceIn(0f, 1f)
    val particleColor = when (reaction) {
        CompanionReaction.FED_SUNBERRY -> KinhearthPalette.SunberryCoral
        CompanionReaction.HATCHED -> KinhearthPalette.HearthAmber
        else -> KinhearthPalette.MossGreen
    }
    val count = if (reaction == CompanionReaction.HATCHED) 8 else 5
    for (i in 0 until count) {
        val angle = (i.toFloat() / count) * (2f * PI).toFloat() - (PI / 2f).toFloat()
        val distance = 18f + progress * 64f
        val px = origin.x + cos(angle) * distance
        val py = origin.y + sin(angle) * distance - progress * 24f
        drawCircle(
            color = particleColor.copy(alpha = alpha),
            radius = 6f * (1f - progress * 0.4f),
            center = Offset(px, py),
        )
    }
}
