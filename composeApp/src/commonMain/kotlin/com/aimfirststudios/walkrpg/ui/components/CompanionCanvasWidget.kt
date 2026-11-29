package com.aimfirststudios.walkrpg.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.domain.engine.PetProgression
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.presentation.CompanionReaction
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.catalog.PetElement
import kotlin.math.PI
import kotlin.math.abs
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
            animation = tween(durationMillis = 2600, easing = LinearEasing),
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

    // Spring-physics bounce (Animatable with Spring.DampingRatioMediumBouncy) + floating particle burst
    val springBounce = remember { Animatable(0f) }
    val particleProgress = remember { Animatable(1f) }
    LaunchedEffect(reactionCount) {
        if (reactionCount > 0) {
            springBounce.snapTo(1f)
            springBounce.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
    }
    LaunchedEffect(reactionCount) {
        if (reactionCount > 0) {
            particleProgress.snapTo(0f)
            particleProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 950, easing = FastOutSlowInEasing),
            )
        }
    }

    val interactionSource = remember { MutableInteractionSource() }
    val palette = pet?.let { it.element.toPalette(it.speciesInfo.secondaryElement) }
        ?: PetElement.MOSS.toPalette()
    val secondaryPalette = pet?.speciesInfo?.secondaryElement?.toPalette()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(216.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF13281E),
                        palette.dark.copy(alpha = 0.48f),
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
            drawGladeBackdrop(idlePhase, palette, secondaryPalette)
            val center = Offset(size.width / 2f, size.height * 0.64f)

            if (pet == null) {
                drawEmptyNest(center)
            } else {
                val bounceVal = springBounce.value
                val pProg = particleProgress.value
                val jumpOffset = abs(bounceVal) * 38f
                val idleBob = sin(idlePhase) * 6f
                val idleBreathX = 1f + sin(idlePhase * 1.5f) * 0.025f
                val idleBreathY = 1f - sin(idlePhase * 1.5f) * 0.025f
                val squashX = idleBreathX - bounceVal * 0.12f
                val squashY = idleBreathY + bounceVal * 0.14f
                val isBlinking = blinkCycle > 0.94f

                drawShadow(center, jumpOffset)

                val spriteOrigin = Offset(center.x, center.y - jumpOffset + idleBob)
                drawPetByStage(
                    pet = pet,
                    palette = palette,
                    secondaryPalette = secondaryPalette,
                    spriteOrigin = spriteOrigin,
                    scale = 1f,
                    squashX = squashX,
                    squashY = squashY,
                    idlePhase = idlePhase,
                    reactionVal = abs(bounceVal),
                    isBlinking = isBlinking,
                )

                if (pProg < 0.98f) {
                    drawHeartAndSparkleParticles(
                        origin = Offset(center.x, center.y - 60f),
                        progress = pProg,
                        reaction = reaction,
                        accentColor = palette.accent,
                    )
                }
            }
        }

        if (pet != null) {
            val hint = when {
                pet.isEgg && eggCrackIntensity(pet) >= 0.6f -> "Almost ready to hatch!"
                pet.isEgg -> "Tap egg to check warmth"
                else -> "Tap ${pet.name} to pet"
            }
            Text(
                text = hint,
                style = MaterialTheme.typography.labelSmall,
                color = if (pet.isEgg && eggCrackIntensity(pet) >= 0.6f) {
                    KinhearthPalette.HearthAmber
                } else {
                    KinhearthPalette.MutedSage
                },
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
    val secondaryPalette = pet.speciesInfo.secondaryElement?.toPalette()
    val secondaryGlow = pet.speciesInfo.secondaryElement?.badgeColor()?.copy(alpha = 0.30f)
        ?: KinhearthPalette.CardPine

    val infiniteTransition = rememberInfiniteTransition(label = "avatarIdle")
    val idlePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "avatarPhase",
    )

    var tapCount by remember { mutableIntStateOf(0) }
    val tapBounce = remember { Animatable(0f) }
    LaunchedEffect(tapCount) {
        if (tapCount > 0) {
            tapBounce.snapTo(1f)
            tapBounce.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    Box(
        modifier = modifier
            .size(64.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        palette.mid.copy(alpha = 0.30f),
                        secondaryGlow,
                    )
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                tapCount += 1
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val scale = (size.minDimension / 148f).coerceAtLeast(0.28f)
            val bounce = abs(tapBounce.value) * 8f
            val breath = sin(idlePhase) * 2f
            val origin = Offset(size.width / 2f, size.height * 0.68f - bounce + breath)
            drawPetByStage(
                pet = pet,
                palette = palette,
                secondaryPalette = secondaryPalette,
                spriteOrigin = origin,
                scale = scale,
                squashX = 1f - tapBounce.value * 0.08f,
                squashY = 1f + tapBounce.value * 0.10f,
                idlePhase = idlePhase,
                reactionVal = abs(tapBounce.value),
                isBlinking = false,
            )
        }
    }
}

private fun eggCrackIntensity(pet: Pet): Float {
    if (!pet.isEgg) return 0f
    val target = PetProgression.eggHatchTargetSteps(pet).coerceAtLeast(1)
    val remainingFraction = (pet.hatchStepsRemaining.toFloat() / target.toFloat()).coerceIn(0f, 1f)
    // Intensity rises sharply in the final 35% of hatching steps
    return if (remainingFraction <= 0.35f) {
        ((0.35f - remainingFraction) / 0.35f).coerceIn(0.15f, 1f)
    } else {
        0f
    }
}

private fun DrawScope.drawPetByStage(
    pet: Pet,
    palette: ElementPalette,
    secondaryPalette: ElementPalette?,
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
            pet = pet,
            center = spriteOrigin,
            palette = palette,
            scale = scale,
            idlePhase = idlePhase,
            reactionVal = reactionVal,
        )

        PetStage.HATCHLING -> drawElementalCreature(
            element = pet.element,
            stage = pet.stage,
            center = spriteOrigin,
            bodyRadius = 40f * scale,
            palette = palette,
            secondaryPalette = secondaryPalette,
            scale = scale,
            scaleX = squashX,
            scaleY = squashY,
            idlePhase = idlePhase,
            isBlinking = isBlinking,
        )

        PetStage.JUVENILE -> drawElementalCreature(
            element = pet.element,
            stage = pet.stage,
            center = spriteOrigin,
            bodyRadius = 48f * scale,
            palette = palette,
            secondaryPalette = secondaryPalette,
            scale = scale,
            scaleX = squashX,
            scaleY = squashY,
            idlePhase = idlePhase,
            isBlinking = isBlinking,
        )

        PetStage.GUARDIAN -> drawElementalCreature(
            element = pet.element,
            stage = pet.stage,
            center = spriteOrigin,
            bodyRadius = 54f * scale,
            palette = palette,
            secondaryPalette = secondaryPalette,
            scale = scale,
            scaleX = squashX,
            scaleY = squashY,
            idlePhase = idlePhase,
            isBlinking = isBlinking,
        )
    }
}

private fun DrawScope.drawGladeBackdrop(
    phase: Float,
    palette: ElementPalette,
    secondaryPalette: ElementPalette?,
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                palette.accent.copy(alpha = 0.18f),
                secondaryPalette?.mid?.copy(alpha = 0.08f) ?: Color.Transparent,
                Color.Transparent,
            ),
            center = Offset(size.width * 0.5f, size.height * 0.55f),
            radius = size.minDimension * 0.68f,
        ),
        radius = size.minDimension * 0.68f,
        center = Offset(size.width * 0.5f, size.height * 0.55f),
    )

    drawOval(
        color = Color(0xFF214230),
        topLeft = Offset(size.width * 0.16f, size.height * 0.72f),
        size = Size(size.width * 0.68f, size.height * 0.20f),
    )

    for (i in 0 until 6) {
        val angle = phase + i * 1.05f
        val fx = size.width * (0.16f + 0.135f * i) + cos(angle) * 11f
        val fy = size.height * 0.28f + sin(angle * 1.3f + i) * 18f
        val moteColor = if (secondaryPalette != null && i % 2 == 1) secondaryPalette.light else palette.accent
        drawCircle(
            color = moteColor.copy(alpha = 0.52f),
            radius = 3.2f,
            center = Offset(fx, fy),
        )
    }
}

private fun DrawScope.drawShadow(center: Offset, jumpOffset: Float) {
    val shrink = (1f - (jumpOffset / 95f)).coerceIn(0.50f, 1f)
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
    pet: Pet,
    center: Offset,
    palette: ElementPalette,
    scale: Float,
    idlePhase: Float,
    reactionVal: Float,
) {
    val crackLevel = eggCrackIntensity(pet)
    // Intensified periodic shiver as hatch_steps_remaining nears zero
    val shiverBurst = if (crackLevel > 0f) {
        val pulse = sin(idlePhase * 4f)
        if (pulse > 0.3f) sin(idlePhase * 22f) * (3f + crackLevel * 6f) else 0f
    } else {
        0f
    }
    val wobble = (sin(idlePhase * 2f) * 3f + shiverBurst + sin(reactionVal * PI * 6f).toFloat() * 8f) * scale

    drawOval(
        color = Color(0xFF6B4C2E),
        topLeft = Offset(center.x - 54f * scale, center.y + 18f * scale),
        size = Size(108f * scale, 30f * scale),
    )

    val eggWidth = 76f * scale
    val eggHeight = 96f * scale
    val eggTopLeft = Offset(center.x - eggWidth / 2f + wobble, center.y - eggHeight + 34f * scale)

    if (crackLevel > 0f) {
        drawCircle(
            color = palette.accent.copy(alpha = 0.16f + 0.20f * crackLevel),
            radius = 58f * scale,
            center = Offset(eggTopLeft.x + eggWidth / 2f, eggTopLeft.y + eggHeight / 2f),
        )
    }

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

    // Progressive zigzag cracks when hatch_steps_remaining nears zero
    if (crackLevel > 0f) {
        val crackPath = Path().apply {
            moveTo(eggCenter.x - 18f * scale, eggCenter.y - 16f * scale)
            lineTo(eggCenter.x - 4f * scale, eggCenter.y - 4f * scale)
            lineTo(eggCenter.x + 6f * scale, eggCenter.y - 12f * scale)
            lineTo(eggCenter.x + 16f * scale, eggCenter.y + 2f * scale)
            if (crackLevel > 0.5f) {
                moveTo(eggCenter.x - 4f * scale, eggCenter.y - 4f * scale)
                lineTo(eggCenter.x - 10f * scale, eggCenter.y + 12f * scale)
                lineTo(eggCenter.x + 4f * scale, eggCenter.y + 22f * scale)
            }
        }
        drawPath(
            path = crackPath,
            color = Color(0xFFFFF4C2),
            style = Stroke(width = (2.2f + crackLevel * 1.4f) * scale, cap = StrokeCap.Round),
        )
    }
}

private fun DrawScope.drawElementalCreature(
    element: PetElement,
    stage: PetStage,
    center: Offset,
    bodyRadius: Float,
    palette: ElementPalette,
    secondaryPalette: ElementPalette?,
    scale: Float,
    scaleX: Float,
    scaleY: Float,
    idlePhase: Float,
    isBlinking: Boolean,
) {
    val rx = bodyRadius * scaleX
    val ry = bodyRadius * scaleY
    val hasCrest = stage == PetStage.JUVENILE || stage == PetStage.GUARDIAN
    val isGuardian = stage == PetStage.GUARDIAN

    // Stage & Element Aura
    drawElementalAura(
        element = element,
        isGuardian = isGuardian,
        center = center,
        bodyRadius = bodyRadius,
        ry = ry,
        palette = palette,
        secondaryPalette = secondaryPalette,
        scale = scale,
        idlePhase = idlePhase,
    )

    // Element-specific tail / wings silhouette
    drawElementalTailAndWings(
        element = element,
        isGuardian = isGuardian,
        center = center,
        rx = rx,
        ry = ry,
        palette = palette,
        scale = scale,
        idlePhase = idlePhase,
    )

    // Element-specific ears / horns / tufts
    drawElementalEars(
        element = element,
        hasCrest = hasCrest,
        center = center,
        rx = rx,
        ry = ry,
        palette = palette,
        scale = scale,
    )

    // Main body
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

    // Element-specific chest / forehead crest for Juvenile & Guardian
    if (hasCrest) {
        drawElementalCrest(
            element = element,
            isGuardian = isGuardian,
            center = center,
            ry = ry,
            palette = palette,
            scale = scale,
            idlePhase = idlePhase,
        )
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

private fun DrawScope.drawElementalAura(
    element: PetElement,
    isGuardian: Boolean,
    center: Offset,
    bodyRadius: Float,
    ry: Float,
    palette: ElementPalette,
    secondaryPalette: ElementPalette?,
    scale: Float,
    idlePhase: Float,
) {
    val auraCenter = Offset(center.x, center.y - ry * 0.25f)
    val pulse = 1f + sin(idlePhase * 2f) * 0.05f

    if (isGuardian) {
        drawCircle(
            color = palette.accent.copy(alpha = 0.20f),
            radius = bodyRadius * 1.30f * pulse,
            center = auraCenter,
        )
        drawCircle(
            color = (secondaryPalette?.light ?: palette.accent).copy(alpha = 0.82f),
            radius = bodyRadius * 1.22f * pulse,
            center = Offset(center.x, center.y - ry * 0.32f),
            style = Stroke(width = 3.5f * scale),
        )
    }

    // Orbiting elemental motes around the silhouette
    val orbCount = if (isGuardian) 4 else 2
    for (i in 0 until orbCount) {
        val angle = idlePhase + i * (2f * PI / orbCount).toFloat()
        val ox = auraCenter.x + cos(angle) * bodyRadius * 1.32f
        val oy = auraCenter.y + sin(angle) * bodyRadius * 0.92f
        when (element) {
            PetElement.ASTRAL -> drawSparkle(Offset(ox, oy), 6.5f * scale, palette.accent.copy(alpha = 0.85f))
            PetElement.FROST -> drawCircle(palette.light.copy(alpha = 0.78f), 4.2f * scale, Offset(ox, oy))
            PetElement.FLAME -> drawCircle(palette.accent.copy(alpha = 0.82f), 4.6f * scale, Offset(ox, oy))
            PetElement.STONE -> drawRoundRect(
                color = palette.accent.copy(alpha = 0.75f),
                topLeft = Offset(ox - 4f * scale, oy - 4f * scale),
                size = Size(8f * scale, 8f * scale),
                cornerRadius = CornerRadius(2f * scale, 2f * scale),
            )
            PetElement.MOSS -> drawCircle(palette.light.copy(alpha = 0.72f), 4.0f * scale, Offset(ox, oy))
        }
    }
}

private fun DrawScope.drawElementalTailAndWings(
    element: PetElement,
    isGuardian: Boolean,
    center: Offset,
    rx: Float,
    ry: Float,
    palette: ElementPalette,
    scale: Float,
    idlePhase: Float,
) {
    val tailSwing = sin(idlePhase * 2f) * 12f * scale
    when (element) {
        PetElement.ASTRAL -> {
            // Starlight wings on both sides
            val wingSpan = if (isGuardian) 1.55f else 1.28f
            val leftWing = Path().apply {
                moveTo(center.x - rx * 0.65f, center.y - ry * 0.10f)
                quadraticTo(
                    center.x - rx * wingSpan,
                    center.y - ry * 0.85f + tailSwing * 0.4f,
                    center.x - rx * 1.10f,
                    center.y + ry * 0.35f,
                )
                close()
            }
            val rightWing = Path().apply {
                moveTo(center.x + rx * 0.65f, center.y - ry * 0.10f)
                quadraticTo(
                    center.x + rx * wingSpan,
                    center.y - ry * 0.85f + tailSwing * 0.4f,
                    center.x + rx * 1.10f,
                    center.y + ry * 0.35f,
                )
                close()
            }
            drawPath(leftWing, color = palette.tail.copy(alpha = 0.88f))
            drawPath(rightWing, color = palette.tail.copy(alpha = 0.88f))
        }

        PetElement.FLAME -> {
            // Blazing multi-tipped flame plume tail
            val flameTail = Path().apply {
                moveTo(center.x + rx * 0.55f, center.y + ry * 0.25f)
                lineTo(center.x + rx * 1.38f, center.y - ry * 0.50f + tailSwing)
                lineTo(center.x + rx * 1.08f, center.y + ry * 0.05f + tailSwing * 0.5f)
                lineTo(center.x + rx * 1.32f, center.y + ry * 0.45f + tailSwing * 0.3f)
                close()
            }
            drawPath(flameTail, color = palette.tail)
        }

        PetElement.STONE -> {
            // Chunky armored boulder tail
            drawRoundRect(
                color = palette.tail,
                topLeft = Offset(center.x + rx * 0.62f, center.y + ry * 0.10f + tailSwing * 0.2f),
                size = Size(rx * 0.58f, ry * 0.42f),
                cornerRadius = CornerRadius(6f * scale, 6f * scale),
            )
        }

        PetElement.FROST,
        PetElement.MOSS -> {
            // Bushy leaf/snow-plume tail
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
        }
    }
}

private fun DrawScope.drawElementalEars(
    element: PetElement,
    hasCrest: Boolean,
    center: Offset,
    rx: Float,
    ry: Float,
    palette: ElementPalette,
    scale: Float,
) {
    when (element) {
        PetElement.STONE -> {
            // Sturdy rounded badger ears + stone horns on evolved stages
            drawCircle(
                color = palette.ear,
                radius = rx * 0.28f,
                center = Offset(center.x - rx * 0.65f, center.y - ry * 0.72f),
            )
            drawCircle(
                color = palette.ear,
                radius = rx * 0.28f,
                center = Offset(center.x + rx * 0.65f, center.y - ry * 0.72f),
            )
            if (hasCrest) {
                val hornLeft = Path().apply {
                    moveTo(center.x - rx * 0.42f, center.y - ry * 0.75f)
                    lineTo(center.x - rx * 0.60f, center.y - ry * 1.25f)
                    lineTo(center.x - rx * 0.18f, center.y - ry * 0.86f)
                    close()
                }
                val hornRight = Path().apply {
                    moveTo(center.x + rx * 0.42f, center.y - ry * 0.75f)
                    lineTo(center.x + rx * 0.60f, center.y - ry * 1.25f)
                    lineTo(center.x + rx * 0.18f, center.y - ry * 0.86f)
                    close()
                }
                drawPath(hornLeft, color = palette.accent)
                drawPath(hornRight, color = palette.accent)
            }
        }

        PetElement.FROST -> {
            // Tall owl-lynx ear tufts
            val leftEar = Path().apply {
                moveTo(center.x - rx * 0.62f, center.y - ry * 0.58f)
                lineTo(center.x - rx * 0.88f, center.y - ry * 1.44f)
                lineTo(center.x - rx * 0.20f, center.y - ry * 0.82f)
                close()
            }
            val rightEar = Path().apply {
                moveTo(center.x + rx * 0.62f, center.y - ry * 0.58f)
                lineTo(center.x + rx * 0.88f, center.y - ry * 1.44f)
                lineTo(center.x + rx * 0.20f, center.y - ry * 0.82f)
                close()
            }
            drawPath(leftEar, color = palette.ear)
            drawPath(rightEar, color = palette.ear)
        }

        else -> {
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
        }
    }
}

private fun DrawScope.drawElementalCrest(
    element: PetElement,
    isGuardian: Boolean,
    center: Offset,
    ry: Float,
    palette: ElementPalette,
    scale: Float,
    idlePhase: Float,
) {
    val crestCenter = Offset(center.x, center.y - ry * 0.52f)
    when (element) {
        PetElement.ASTRAL -> drawSparkle(crestCenter, (if (isGuardian) 12f else 9f) * scale, palette.accent)
        PetElement.MOSS -> {
            // Sprout leaf crest
            drawCircle(
                color = palette.accent,
                radius = 5.5f * scale,
                center = Offset(crestCenter.x - 4f * scale, crestCenter.y),
            )
            drawCircle(
                color = palette.light,
                radius = 5.5f * scale,
                center = Offset(crestCenter.x + 4f * scale, crestCenter.y - 3f * scale),
            )
        }
        else -> {
            val gemSize = (if (isGuardian) 10f else 8f) * scale
            val gemPath = Path().apply {
                moveTo(center.x, center.y - ry * 0.70f)
                lineTo(center.x + gemSize, center.y - ry * 0.48f)
                lineTo(center.x, center.y - ry * 0.28f)
                lineTo(center.x - gemSize, center.y - ry * 0.48f)
                close()
            }
            drawPath(gemPath, color = palette.accent)
        }
    }
    if (isGuardian) {
        val crownFloat = sin(idlePhase * 2f) * 2f * scale
        drawSparkle(
            center = Offset(center.x, center.y - ry * 1.06f + crownFloat),
            radius = 7f * scale,
            color = palette.accent,
        )
    }
}

private fun DrawScope.drawHeartAndSparkleParticles(
    origin: Offset,
    progress: Float,
    reaction: CompanionReaction,
    accentColor: Color,
) {
    val alpha = (1f - progress).coerceIn(0f, 1f)
    val count = if (reaction == CompanionReaction.HATCHED) 10 else 6
    for (i in 0 until count) {
        val angle = (i.toFloat() / count) * (2f * PI).toFloat() - (PI / 2f).toFloat()
        val distance = 18f + progress * 72f
        val px = origin.x + cos(angle) * distance
        val py = origin.y + sin(angle) * distance - progress * 28f
        val size = 8f * (1f - progress * 0.35f)
        if (i % 2 == 0) {
            val heartColor = if (reaction == CompanionReaction.HATCHED) KinhearthPalette.HearthAmber else KinhearthPalette.SunberryCoral
            drawHeart(Offset(px, py), size, heartColor.copy(alpha = alpha))
        } else {
            drawSparkle(Offset(px, py), size, accentColor.copy(alpha = alpha))
        }
    }
}

private fun DrawScope.drawHeart(
    center: Offset,
    size: Float,
    color: Color,
) {
    val path = Path().apply {
        moveTo(center.x, center.y + size * 0.7f)
        cubicTo(
            center.x - size * 1.2f,
            center.y - size * 0.1f,
            center.x - size * 0.6f,
            center.y - size * 1.0f,
            center.x,
            center.y - size * 0.35f,
        )
        cubicTo(
            center.x + size * 0.6f,
            center.y - size * 1.0f,
            center.x + size * 1.2f,
            center.y - size * 0.1f,
            center.x,
            center.y + size * 0.7f,
        )
        close()
    }
    drawPath(path, color = color)
}

fun DrawScope.drawSparkle(
    center: Offset,
    radius: Float,
    color: Color,
) {
    val inner = radius * 0.34f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path, color = color)
}
