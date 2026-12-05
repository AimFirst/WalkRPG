package com.aimfirststudios.walkrpg.ui.animation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.ui.components.drawSparkle
import com.kinhearth.domain.catalog.PetElement
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Elemental color palettes used by [RadialBurstCanvas] and [ParticleBurstEffect].
 */
enum class ElementalBurstPalette(
    val primary: Color,
    val secondary: Color,
    val highlight: Color,
    val glow: Color,
) {
    GOLD_EMBER(
        primary = Color(0xFFE7A93D),
        secondary = Color(0xFFEB7356),
        highlight = Color(0xFFFFE599),
        glow = Color(0xFFF59E0B),
    ),
    FROST_CYAN(
        primary = Color(0xFF56B7E6),
        secondary = Color(0xFFAEEBFF),
        highlight = Color(0xFFECF9FF),
        glow = Color(0xFF38BDF8),
    ),
    EMERALD_LEAF(
        primary = Color(0xFF66C487),
        secondary = Color(0xFFA7E89E),
        highlight = Color(0xFFD9FBE3),
        glow = Color(0xFF22C55E),
    ),
    STARLIGHT_PURPLE(
        primary = Color(0xFFA855F7),
        secondary = Color(0xFFD4B2FF),
        highlight = Color(0xFFFFE57F),
        glow = Color(0xFF8E63D9),
    ),
    GALE_TEAL(
        primary = Color(0xFF2DD4BF),
        secondary = Color(0xFF99F6E4),
        highlight = Color(0xFFE6FFFA),
        glow = Color(0xFF14B8A6),
    ),
}

fun PetElement.toBurstPalette(): ElementalBurstPalette = when (this) {
    PetElement.EMBER -> ElementalBurstPalette.GOLD_EMBER
    PetElement.FROST -> ElementalBurstPalette.FROST_CYAN
    PetElement.TERRA -> ElementalBurstPalette.EMERALD_LEAF
    PetElement.GALE -> ElementalBurstPalette.GALE_TEAL
    PetElement.ASTRAL -> ElementalBurstPalette.STARLIGHT_PURPLE
}

private enum class BurstParticleShape {
    SPARKLE,
    DIAMOND,
    ORB,
}

private data class BurstParticleSeed(
    val angleRad: Float,
    val speedFactor: Float,
    val baseRadiusDp: Float,
    val colorSlot: Int,
    val shape: BurstParticleShape,
    val liftBias: Float,
)

/**
 * Renders soft rotating radial rays, an expanding shockwave ring, and central glow over [progress] in `0f..1f`.
 */
@Composable
fun RadialBurstCanvas(
    progress: Float,
    palette: ElementalBurstPalette,
    rayCount: Int = 12,
    modifier: Modifier = Modifier,
) {
    val clamped = progress.coerceIn(0f, 1f)
    Canvas(modifier = modifier.fillMaxSize()) {
        if (clamped <= 0f || clamped >= 1f) return@Canvas
        val center = Offset(size.width * 0.5f, size.height * 0.5f)
        val maxRadius = size.minDimension * 0.52f
        val fade = (1f - clamped).coerceIn(0f, 1f)

        // Central radial glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.highlight.copy(alpha = 0.45f * fade),
                    palette.glow.copy(alpha = 0.22f * fade),
                    Color.Transparent,
                ),
                center = center,
                radius = maxRadius * (0.45f + clamped * 0.65f),
            ),
            radius = maxRadius * (0.45f + clamped * 0.65f),
            center = center,
        )

        // Expanding shockwave ring
        val ringRadius = maxRadius * (0.18f + clamped * 0.85f)
        drawCircle(
            color = palette.primary.copy(alpha = 0.55f * fade),
            radius = ringRadius,
            center = center,
            style = Stroke(width = (6f * fade).coerceAtLeast(1f)),
        )

        // Rotating radial rays
        val rotationOffset = clamped * 0.45f
        val safeRays = rayCount.coerceAtLeast(4)
        for (i in 0 until safeRays) {
            val angle = rotationOffset + (i.toFloat() / safeRays.toFloat()) * (2f * PI).toFloat()
            val innerR = maxRadius * (0.14f + clamped * 0.20f)
            val outerR = maxRadius * (0.42f + clamped * 0.60f)
            val start = Offset(center.x + cos(angle) * innerR, center.y + sin(angle) * innerR)
            val end = Offset(center.x + cos(angle) * outerR, center.y + sin(angle) * outerR)
            val rayColor = if (i % 2 == 0) palette.primary else palette.highlight
            drawLine(
                color = rayColor.copy(alpha = 0.42f * fade),
                start = start,
                end = end,
                strokeWidth = (4.5f * fade).coerceAtLeast(1.2f),
            )
        }
    }
}

/**
 * Lightweight Compose Canvas particle burst overlay supporting elemental palettes.
 */
@Composable
fun ParticleBurstEffect(
    triggerKey: Any,
    palette: ElementalBurstPalette,
    particleCount: Int = 28,
    durationMillis: Int = 1150,
    modifier: Modifier = Modifier,
) {
    val progress = remember(triggerKey) { Animatable(0f) }
    val seeds = remember(triggerKey, particleCount) {
        val rng = Random(triggerKey.hashCode())
        List(particleCount.coerceAtLeast(1)) { index ->
            val baseAngle = (index.toFloat() / particleCount.coerceAtLeast(1)) * (2f * PI).toFloat()
            BurstParticleSeed(
                angleRad = baseAngle + (rng.nextFloat() - 0.5f) * 0.35f,
                speedFactor = 0.55f + rng.nextFloat() * 0.65f,
                baseRadiusDp = 3.5f + rng.nextFloat() * 4.5f,
                colorSlot = index % 3,
                shape = BurstParticleShape.entries[index % BurstParticleShape.entries.size],
                liftBias = rng.nextFloat() * 16f,
            )
        }
    }

    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
        )
    }

    val p = progress.value
    if (p >= 0.99f) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val center = Offset(size.width * 0.5f, size.height * 0.5f)
        val travelMax = size.minDimension * 0.48f
        val alpha = (1f - p * p).coerceIn(0f, 1f)

        seeds.forEach { seed ->
            val distance = travelMax * seed.speedFactor * p
            val gravityY = p * p * 18.dp.toPx() - seed.liftBias * p
            val px = center.x + cos(seed.angleRad) * distance
            val py = center.y + sin(seed.angleRad) * distance + gravityY
            val radiusPx = seed.baseRadiusDp.dp.toPx() * (1f - p * 0.35f)
            val color = when (seed.colorSlot) {
                0 -> palette.primary
                1 -> palette.secondary
                else -> palette.highlight
            }.copy(alpha = alpha)

            when (seed.shape) {
                BurstParticleShape.SPARKLE -> drawSparkle(
                    center = Offset(px, py),
                    radius = radiusPx * 1.25f,
                    color = color,
                )
                BurstParticleShape.DIAMOND -> drawDiamondParticle(
                    center = Offset(px, py),
                    radius = radiusPx * 1.1f,
                    color = color,
                )
                BurstParticleShape.ORB -> drawCircle(
                    color = color,
                    radius = radiusPx * 0.8f,
                    center = Offset(px, py),
                )
            }
        }
    }
}

private fun DrawScope.drawDiamondParticle(
    center: Offset,
    radius: Float,
    color: Color,
) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius * 0.7f, center.y)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius * 0.7f, center.y)
        close()
    }
    drawPath(path, color = color)
}
