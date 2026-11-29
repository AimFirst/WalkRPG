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
import androidx.compose.foundation.layout.size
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
import com.kinhearth.domain.catalog.PetElement
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class ElementPalette(
    val light: Color,
    val mid: Color,
    val dark: Color,
    val ear: Color,
    val tail: Color,
    val belly: Color,
    val accent: Color,
)

private fun PetElement.toPalette(secondary: PetElement? = null): ElementPalette {
    val base = when (this) {
        PetElement.MOSS -> ElementPalette(
            light = Color(0xFF7CE09D),
            mid = Color(0xFF49AD6F),
            dark = Color(0xFF2E7C4D),
            ear = Color(0xFF43A469),
            tail = Color(0xFF3E9B63),
            belly = Color(0xFFE7F7E8),
            accent = KinhearthPalette.HearthAmber,
        )

        PetElement.FLAME -> ElementPalette(
            light = Color(0xFFFFB27A),
            mid = Color(0xFFE86A42),
            dark = Color(0xFFA2361C),
            ear = Color(0xFFD6562E),
            tail = Color(0xFFF39C3D),
            belly = Color(0xFFFFEBD6),
            accent = Color(0xFFFFD166),
        )

        PetElement.STONE -> ElementPalette(
            light = Color(0xFFB8C7D1),
            mid = Color(0xFF7C92A1),
            dark = Color(0xFF4C5E6B),
            ear = Color(0xFF6B808F),
            tail = Color(0xFF8C7A5B),
            belly = Color(0xFFE8EEF2),
            accent = Color(0xFFD8A852),
        )

        PetElement.FROST -> ElementPalette(
            light = Color(0xFFAEEBFF),
            mid = Color(0xFF56B7E6),
            dark = Color(0xFF27709C),
            ear = Color(0xFF4AA9D8),
            tail = Color(0xFF85DCFF),
            belly = Color(0xFFECF9FF),
            accent = Color(0xFFD4F5FF),
        )

        PetElement.ASTRAL -> ElementPalette(
            light = Color(0xFFD4B2FF),
            mid = Color(0xFF8E63D9),
            dark = Color(0xFF4C2E8A),
            ear = Color(0xFF7D53C7),
            tail = Color(0xFFE5A4FF),
            belly = Color(0xFFF3EBFF),
            accent = Color(0xFFFFE57F),
        )
    }
    if (secondary == null || secondary == this) return base
    val secPalette = secondary.toPalette(secondary = null)
    return base.copy(
        tail = secPalette.mid,
        accent = secPalette.light,
        ear = secPalette.ear,
    )
}

fun PetElement.badgeColor(): Color = toPalette().mid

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
    val palette = pet?.let { it.element.toPalette(it.speciesInfo.secondaryElement) }
        ?: PetElement.MOSS.toPalette()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF13281E),
                        palette.dark.copy(alpha = 0.45f),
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
            drawGladeBackdrop(idlePhase, palette)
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
                drawPetByStage(
                    pet = pet,
                    palette = palette,
                    spriteOrigin = spriteOrigin,
                    scale = 1f,
                    squashX = squashX,
                    squashY = squashY,
                    idlePhase = idlePhase,
                    reactionVal = reactionVal,
                    isBlinking = isBlinking,
                )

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

@Composable
fun PetAvatarCanvas(
    pet: Pet,
    modifier: Modifier = Modifier,
) {
    val palette = pet.element.toPalette(pet.speciesInfo.secondaryElement)
    val secondaryGlow = pet.speciesInfo.secondaryElement?.badgeColor()?.copy(alpha = 0.30f)
        ?: KinhearthPalette.CardPine
    Box(
        modifier = modifier
            .size(62.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        palette.mid.copy(alpha = 0.28f),
                        secondaryGlow,
                    )
                )
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val scale = (size.minDimension / 145f).coerceAtLeast(0.28f)
            val origin = Offset(size.width / 2f, size.height * 0.66f)
            drawPetByStage(
                pet = pet,
                palette = palette,
                spriteOrigin = origin,
                scale = scale,
                squashX = 1f,
                squashY = 1f,
                idlePhase = 0.5f,
                reactionVal = 0f,
                isBlinking = false,
            )
        }
    }
}

private fun DrawScope.drawPetByStage(
    pet: Pet,
    palette: ElementPalette,
    spriteOrigin: Offset,
    scale: Float,
    squashX: Float,
    squashY: Float,
    idlePhase: Float,
    reactionVal: Float,
    isBlinking: Boolean,
) {
    when (pet.stage) {
        PetStage.EGG -> drawMysteryEgg(
            center = spriteOrigin,
            palette = palette,
            scale = scale,
            idlePhase = idlePhase,
            reactionVal = reactionVal,
        )

        PetStage.HATCHLING -> drawElementalCreature(
            center = spriteOrigin,
            bodyRadius = 42f * scale,
            palette = palette,
            scale = scale,
            scaleX = squashX,
            scaleY = squashY,
            idlePhase = idlePhase,
            isBlinking = isBlinking,
            hasCrest = false,
            hasGuardianHalo = false,
        )

        PetStage.JUVENILE -> drawElementalCreature(
            center = spriteOrigin,
            bodyRadius = 50f * scale,
            palette = palette,
            scale = scale,
            scaleX = squashX,
            scaleY = squashY,
            idlePhase = idlePhase,
            isBlinking = isBlinking,
            hasCrest = true,
            hasGuardianHalo = false,
        )

        PetStage.GUARDIAN -> drawElementalCreature(
            center = spriteOrigin,
            bodyRadius = 56f * scale,
            palette = palette,
            scale = scale,
            scaleX = squashX,
            scaleY = squashY,
            idlePhase = idlePhase,
            isBlinking = isBlinking,
            hasCrest = true,
            hasGuardianHalo = true,
        )
    }
}

private fun DrawScope.drawGladeBackdrop(
    phase: Float,
    palette: ElementPalette,
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                palette.accent.copy(alpha = 0.16f),
                Color.Transparent,
            ),
            center = Offset(size.width * 0.5f, size.height * 0.55f),
            radius = size.minDimension * 0.65f,
        ),
        radius = size.minDimension * 0.65f,
        center = Offset(size.width * 0.5f, size.height * 0.55f),
    )

    drawOval(
        color = Color(0xFF214230),
        topLeft = Offset(size.width * 0.16f, size.height * 0.72f),
        size = Size(size.width * 0.68f, size.height * 0.20f),
    )

    for (i in 0 until 5) {
        val angle = phase + i * 1.25f
        val fx = size.width * (0.2f + 0.15f * i) + cos(angle) * 10f
        val fy = size.height * 0.30f + sin(angle * 1.3f + i) * 18f
        drawCircle(
            color = palette.accent.copy(alpha = 0.50f),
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
    palette: ElementPalette,
    scale: Float,
    idlePhase: Float,
    reactionVal: Float,
) {
    val wobble = (sin(idlePhase * 2f) * 3f + sin(reactionVal * PI * 6f).toFloat() * 8f) * scale

    drawOval(
        color = Color(0xFF6B4C2E),
        topLeft = Offset(center.x - 54f * scale, center.y + 18f * scale),
        size = Size(108f * scale, 30f * scale),
    )

    val eggWidth = 76f * scale
    val eggHeight = 96f * scale
    val eggTopLeft = Offset(center.x - eggWidth / 2f + wobble, center.y - eggHeight + 34f * scale)
    drawOval(
        brush = Brush.verticalGradient(
            colors = listOf(
                palette.light,
                palette.mid,
                palette.dark,
            ),
            startY = eggTopLeft.y,
            endY = eggTopLeft.y + eggHeight,
        ),
        topLeft = eggTopLeft,
        size = Size(eggWidth, eggHeight),
    )

    val eggCenter = Offset(eggTopLeft.x + eggWidth / 2f, eggTopLeft.y + eggHeight / 2f)
    drawCircle(
        color = palette.accent.copy(alpha = 0.85f),
        radius = 7f * scale,
        center = Offset(eggCenter.x - 12f * scale, eggCenter.y - 10f * scale),
    )
    drawCircle(
        color = palette.accent.copy(alpha = 0.70f),
        radius = 5f * scale,
        center = Offset(eggCenter.x + 14f * scale, eggCenter.y + 4f * scale),
    )
    drawCircle(
        color = palette.belly.copy(alpha = 0.65f),
        radius = 4.5f * scale,
        center = Offset(eggCenter.x - 4f * scale, eggCenter.y + 16f * scale),
    )
}

private fun DrawScope.drawElementalCreature(
    center: Offset,
    bodyRadius: Float,
    palette: ElementPalette,
    scale: Float,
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
            color = palette.accent.copy(alpha = 0.20f),
            radius = bodyRadius * 1.24f,
            center = Offset(center.x, center.y - ry * 0.25f),
        )
        drawCircle(
            color = palette.accent.copy(alpha = 0.80f),
            radius = bodyRadius * 1.18f,
            center = Offset(center.x, center.y - ry * 0.35f),
            style = Stroke(width = 3.5f * scale),
        )
    }

    // Wagging tail
    val tailSwing = sin(idlePhase * 2f) * 12f * scale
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
    drawPath(tailPath, color = palette.tail)

    // Left & right ears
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
    drawPath(leftEar, color = palette.ear)
    drawPath(rightEar, color = palette.ear)

    // Main round body
    drawOval(
        brush = Brush.verticalGradient(
            colors = listOf(
                palette.light,
                palette.mid,
                palette.dark,
            ),
            startY = center.y - ry,
            endY = center.y + ry,
        ),
        topLeft = Offset(center.x - rx, center.y - ry * 0.85f),
        size = Size(rx * 2f, ry * 1.75f),
    )

    // Soft belly patch
    drawOval(
        color = palette.belly.copy(alpha = 0.88f),
        topLeft = Offset(center.x - rx * 0.56f, center.y - ry * 0.05f),
        size = Size(rx * 1.12f, ry * 0.82f),
    )

    // Forehead gem for Juvenile & Guardian stages
    if (hasCrest) {
        val gemSize = 8f * scale
        val gemPath = Path().apply {
            moveTo(center.x, center.y - ry * 0.68f)
            lineTo(center.x + gemSize, center.y - ry * 0.46f)
            lineTo(center.x, center.y - ry * 0.28f)
            lineTo(center.x - gemSize, center.y - ry * 0.46f)
            close()
        }
        drawPath(gemPath, color = palette.accent)
    }

    // Eyes
    val eyeY = center.y - ry * 0.18f
    val eyeOffsetX = rx * 0.36f
    val eyeRadius = 6.5f * scale
    if (isBlinking) {
        drawRoundRect(
            color = Color(0xFF14281D),
            topLeft = Offset(center.x - eyeOffsetX - 7f * scale, eyeY),
            size = Size(14f * scale, 3.5f * scale),
            cornerRadius = CornerRadius(2f * scale, 2f * scale),
        )
        drawRoundRect(
            color = Color(0xFF14281D),
            topLeft = Offset(center.x + eyeOffsetX - 7f * scale, eyeY),
            size = Size(14f * scale, 3.5f * scale),
            cornerRadius = CornerRadius(2f * scale, 2f * scale),
        )
    } else {
        drawCircle(Color(0xFF14281D), radius = eyeRadius, center = Offset(center.x - eyeOffsetX, eyeY))
        drawCircle(Color(0xFF14281D), radius = eyeRadius, center = Offset(center.x + eyeOffsetX, eyeY))
        drawCircle(
            Color.White,
            radius = 2.4f * scale,
            center = Offset(center.x - eyeOffsetX - 2f * scale, eyeY - 2f * scale),
        )
        drawCircle(
            Color.White,
            radius = 2.4f * scale,
            center = Offset(center.x + eyeOffsetX - 2f * scale, eyeY - 2f * scale),
        )
    }

    // Cheeks & nose
    drawCircle(
        color = KinhearthPalette.SunberryCoral.copy(alpha = 0.55f),
        radius = 6f * scale,
        center = Offset(center.x - eyeOffsetX - 8f * scale, eyeY + 11f * scale),
    )
    drawCircle(
        color = KinhearthPalette.SunberryCoral.copy(alpha = 0.55f),
        radius = 6f * scale,
        center = Offset(center.x + eyeOffsetX + 8f * scale, eyeY + 11f * scale),
    )
    drawCircle(
        color = Color(0xFF1E3F2C),
        radius = 3.5f * scale,
        center = Offset(center.x, eyeY + 8f * scale),
    )

    // Paws
    val pawW = 22f * scale
    val pawH = 12f * scale
    drawOval(
        color = palette.dark,
        topLeft = Offset(center.x - rx * 0.55f, center.y + ry * 0.72f),
        size = Size(pawW, pawH),
    )
    drawOval(
        color = palette.dark,
        topLeft = Offset(center.x + rx * 0.55f - pawW, center.y + ry * 0.72f),
        size = Size(pawW, pawH),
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
