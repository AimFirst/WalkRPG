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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.domain.engine.PetProgression
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.presentation.CompanionReaction
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.catalog.PetElement
import com.kinhearth.ui.sprites.SpriteRegistry
import com.kinhearth.ui.sprites.SpriteSpec
import com.kinhearth.ui.sprites.SpriteStripAnimator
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

    val bounceVal = springBounce.value
    val pProg = particleProgress.value
    val jumpOffsetPx = abs(bounceVal) * 28f
    val idleBobPx = sin(idlePhase) * 4f
    val squashX = (1f + sin(idlePhase * 1.5f) * 0.02f) - bounceVal * 0.10f
    val squashY = (1f - sin(idlePhase * 1.5f) * 0.02f) + bounceVal * 0.12f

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
        // Layer 1: Glade backdrop, ambient motes, ground shadow, and Guardian/Egg lighting aura
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawGladeBackdrop(idlePhase, palette, secondaryPalette)
            val groundCenter = Offset(size.width / 2f, size.height * 0.77f)

            if (pet == null) {
                drawEmptyNest(Offset(size.width / 2f, size.height * 0.66f))
            } else {
                drawShadow(groundCenter, jumpOffsetPx)

                val crackLevel = eggCrackIntensity(pet)
                if (pet.isEgg && crackLevel > 0f) {
                    drawCircle(
                        color = palette.accent.copy(alpha = 0.14f + 0.18f * crackLevel),
                        radius = size.minDimension * 0.30f,
                        center = Offset(size.width / 2f, size.height * 0.56f),
                    )
                } else if (pet.stage == PetStage.GUARDIAN) {
                    val pulse = 1f + sin(idlePhase * 2f) * 0.05f
                    drawCircle(
                        color = (secondaryPalette?.light ?: palette.accent).copy(alpha = 0.28f),
                        radius = size.minDimension * 0.32f * pulse,
                        center = Offset(size.width / 2f, size.height * 0.55f),
                        style = Stroke(width = 3f),
                    )
                }
            }
        }

        // Layer 2: Data-driven horizontal PNG sprite-strip companion (or safe fallback badge)
        if (pet != null) {
            val spriteBoxSize = when (pet.stage) {
                PetStage.EGG -> 96.dp
                PetStage.HATCHLING -> 100.dp
                PetStage.JUVENILE -> 110.dp
                PetStage.GUARDIAN -> 120.dp
            }
            val crackLevel = eggCrackIntensity(pet)
            val eggShiverX = if (pet.isEgg) {
                val shiver = if (crackLevel > 0f && sin(idlePhase * 4f) > 0.3f) {
                    sin(idlePhase * 22f) * (3f + crackLevel * 5f)
                } else {
                    0f
                }
                sin(idlePhase * 2f) * 2.5f + shiver + sin(abs(bounceVal) * PI * 6f).toFloat() * 7f
            } else {
                0f
            }

            SpriteStripAnimator(
                spec = pet.resolvedDisplaySprite(),
                fallbackTint = palette.mid,
                fallbackBadgeText = pet.speciesInfo.displayName.take(3).uppercase(),
                contentDescription = "${pet.name} (${pet.speciesInfo.displayName})",
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 36.dp)
                    .size(spriteBoxSize)
                    .graphicsLayer {
                        translationX = eggShiverX
                        translationY = -jumpOffsetPx + idleBobPx
                        scaleX = squashX
                        scaleY = squashY
                    },
            )

            // Layer 3: Heart & sparkle particle burst on tap / feed / hatch
            if (pProg < 0.98f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawHeartAndSparkleParticles(
                        origin = Offset(size.width / 2f, size.height * 0.44f),
                        progress = pProg,
                        reaction = reaction,
                        accentColor = palette.accent,
                    )
                }
            }

            val hint = when {
                pet.isEgg && crackLevel >= 0.6f -> "Almost ready to hatch!"
                pet.isEgg -> "Tap egg to check warmth"
                else -> "Tap ${pet.name} to pet"
            }
            Text(
                text = hint,
                style = MaterialTheme.typography.labelSmall,
                color = if (pet.isEgg && crackLevel >= 0.6f) {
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
        contentAlignment = Alignment.Center,
    ) {
        SpriteStripAnimator(
            spec = pet.resolvedDisplaySprite(),
            fallbackTint = palette.mid,
            fallbackBadgeText = pet.speciesInfo.displayName.take(2).uppercase(),
            contentDescription = "${pet.name} (${pet.speciesInfo.displayName})",
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp)
                .graphicsLayer {
                    translationY = -abs(tapBounce.value) * 6f + sin(idlePhase) * 1.5f
                    scaleX = 1f - tapBounce.value * 0.08f
                    scaleY = 1f + tapBounce.value * 0.10f
                },
        )
    }
}

private fun Pet.resolvedDisplaySprite(): SpriteSpec {
    if (SpriteRegistry.hasAsset(sprite.resourceKey)) return sprite
    if ((stage == PetStage.JUVENILE || stage == PetStage.GUARDIAN) &&
        SpriteRegistry.hasAsset(speciesInfo.sprite.resourceKey)
    ) {
        return speciesInfo.sprite
    }
    return sprite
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

private fun DrawScope.drawShadow(groundCenter: Offset, jumpOffset: Float) {
    val shrink = (1f - (jumpOffset / 95f)).coerceIn(0.50f, 1f)
    val shadowW = (size.minDimension * 0.42f) * shrink
    val shadowH = (size.minDimension * 0.09f) * shrink
    drawOval(
        color = Color.Black.copy(alpha = 0.30f * shrink),
        topLeft = Offset(groundCenter.x - shadowW * 0.5f, groundCenter.y),
        size = Size(shadowW, shadowH),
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
