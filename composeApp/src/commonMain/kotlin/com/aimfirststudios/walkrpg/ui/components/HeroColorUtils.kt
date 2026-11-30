package com.aimfirststudios.walkrpg.ui.components

import androidx.compose.ui.graphics.Color
import com.aimfirststudios.walkrpg.domain.model.HeroCustomizationPalette
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.kinhearth.ui.sprites.SpriteRegistry
import com.kinhearth.ui.sprites.SpriteSpec

/**
 * Pure Kotlin hex color parser (`#RRGGBB` or `#AARRGGBB`) for multiplatform `commonMain`.
 */
fun parseHexColor(
    hex: String,
    fallback: Color = Color(0xFF3B82F6),
): Color {
    val cleaned = HeroCustomizationPalette.sanitizeAccentHex(hex).removePrefix("#")
    val rgb = cleaned.toLongOrNull(16) ?: return fallback
    val r = ((rgb shr 16) and 0xFF).toInt()
    val g = ((rgb shr 8) and 0xFF).toInt()
    val b = (rgb and 0xFF).toInt()
    return Color(red = r, green = g, blue = b, alpha = 255)
}

/**
 * Resolves a [Pet]'s sprite strip, falling back to the adolescent species strip when higher-stage
 * artwork is pending registration in [SpriteRegistry].
 */
fun Pet.resolvedStripSprite(): SpriteSpec {
    if (SpriteRegistry.hasAsset(sprite.resourceKey)) return sprite
    if ((stage == PetStage.TEEN || stage == PetStage.ADULT) &&
        SpriteRegistry.hasAsset(speciesInfo.sprite.resourceKey)
    ) {
        return speciesInfo.sprite
    }
    return sprite
}
