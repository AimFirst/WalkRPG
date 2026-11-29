package com.kinhearth.ui.sprites

import com.aimfirststudios.walkrpg.domain.model.HexBiome
import kotlin.math.floor

/**
 * Metadata describing a horizontal PNG sprite strip in
 * `composeApp/src/commonMain/composeResources/drawable/<resourceKey>.png`.
 */
data class SpriteSpec(
    val resourceKey: String,
    val frameCount: Int,
    val frameWidthPx: Int,
    val frameHeightPx: Int,
    val fps: Int = 6,
) {
    init {
        require(resourceKey.isNotBlank()) { "SpriteSpec.resourceKey must not be blank." }
        require(frameCount >= 1) { "SpriteSpec.frameCount must be >= 1, got $frameCount." }
        require(frameWidthPx > 0) { "SpriteSpec.frameWidthPx must be > 0, got $frameWidthPx." }
        require(frameHeightPx > 0) { "SpriteSpec.frameHeightPx must be > 0, got $frameHeightPx." }
        require(fps >= 0) { "SpriteSpec.fps must be >= 0, got $fps." }
    }

    /** Total pixel width of the horizontal sprite strip. */
    val stripWidthPx: Int get() = frameCount * frameWidthPx

    /** Duration of a single animation frame in milliseconds (0 when static). */
    val frameDurationMillis: Int
        get() = if (fps <= 0) 0 else (1_000 / fps).coerceAtLeast(16)

    /** Total duration of one full animation loop in milliseconds (0 when static). */
    val totalCycleDurationMillis: Int
        get() = frameDurationMillis * frameCount

    /** Computes a wrapped frame index (`0 until frameCount`) for a continuous elapsed time in seconds. */
    fun frameIndexAt(elapsedSeconds: Float): Int {
        if (frameCount <= 1 || fps <= 0) return 0
        val rawFrame = floor(elapsedSeconds.toDouble() * fps.toDouble()).toLong()
        val wrapped = ((rawFrame % frameCount) + frameCount) % frameCount
        return wrapped.toInt()
    }
}

/**
 * Contract for any domain entity or catalog definition that renders via a horizontal sprite strip.
 */
interface HasSprite {
    val sprite: SpriteSpec
}

/**
 * Shared sprite specifications for village landmarks and homestead cabins.
 */
object VillagePropSprites {
    val Campfire = SpriteSpec(
        resourceKey = "village_campfire",
        frameCount = 4,
        frameWidthPx = 32,
        frameHeightPx = 32,
        fps = 6,
    )

    fun homesteadCabin(tier: Int): SpriteSpec {
        val clampedTier = tier.coerceIn(1, 5)
        return SpriteSpec(
            resourceKey = "homestead_cabin_tier_$clampedTier",
            frameCount = 2,
            frameWidthPx = 48,
            frameHeightPx = 48,
            fps = 2,
        )
    }
}

/**
 * Sprite specifications for the animated Adventure Strip (hero + biome resource nodes).
 */
object AdventureSprites {
    val HeroTrailblazerWalk = SpriteSpec(
        resourceKey = "hero_trailblazer_walk",
        frameCount = 4,
        frameWidthPx = 32,
        frameHeightPx = 32,
        fps = 6,
    )

    val HeroTrailblazerIdle = SpriteSpec(
        resourceKey = "hero_trailblazer_idle",
        frameCount = 2,
        frameWidthPx = 32,
        frameHeightPx = 32,
        fps = 2,
    )

    fun resourceNodeFor(biome: HexBiome): SpriteSpec = when (biome) {
        HexBiome.CITADEL -> VillagePropSprites.Campfire
        HexBiome.WHISPERING_WOODS -> SpriteSpec(
            resourceKey = "node_oak_tree",
            frameCount = 2,
            frameWidthPx = 32,
            frameHeightPx = 32,
            fps = 2,
        )
        HexBiome.MOSSY_QUARRY -> SpriteSpec(
            resourceKey = "node_river_stone",
            frameCount = 2,
            frameWidthPx = 32,
            frameHeightPx = 32,
            fps = 2,
        )
        HexBiome.MISTY_BOG -> SpriteSpec(
            resourceKey = "node_sunberry_bush",
            frameCount = 2,
            frameWidthPx = 32,
            frameHeightPx = 32,
            fps = 2,
        )
        HexBiome.CRYSTAL_CAVERN -> SpriteSpec(
            resourceKey = "node_crystal_vein",
            frameCount = 2,
            frameWidthPx = 32,
            frameHeightPx = 32,
            fps = 3,
        )
        HexBiome.FROSTPEAK_RIDGE -> SpriteSpec(
            resourceKey = "node_frost_pine",
            frameCount = 2,
            frameWidthPx = 32,
            frameHeightPx = 32,
            fps = 2,
        )
    }
}
