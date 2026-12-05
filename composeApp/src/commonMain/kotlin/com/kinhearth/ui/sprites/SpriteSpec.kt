package com.kinhearth.ui.sprites

import com.aimfirststudios.walkrpg.domain.model.HeroBodyType
import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.kinhearth.domain.catalog.ResourceNodeCatalog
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
 * Animation state of the player hero inside the Adventure Strip.
 */
enum class HeroAnimationState {
    IDLE,
    WALK,
    ACT,
}

/**
 * Bundled horizontal sprite strips for the player hero across idle, walking, and acting states.
 */
data class HeroSpriteSet(
    val idle: SpriteSpec,
    val walk: SpriteSpec,
    val act: SpriteSpec,
) : HasSprite {
    override val sprite: SpriteSpec
        get() = idle

    fun spriteFor(state: HeroAnimationState): SpriteSpec = when (state) {
        HeroAnimationState.IDLE -> idle
        HeroAnimationState.WALK -> walk
        HeroAnimationState.ACT -> act
    }
}

/**
 * Sprite specifications for the animated Adventure Strip (hero + biome resource nodes).
 */
object AdventureSprites {
    val HeroTrailblazer = HeroSpriteSet(
        idle = SpriteSpec(
            resourceKey = "hero_idle",
            frameCount = 4,
            frameWidthPx = 32,
            frameHeightPx = 32,
            fps = 4,
        ),
        walk = SpriteSpec(
            resourceKey = "hero_walk",
            frameCount = 4,
            frameWidthPx = 32,
            frameHeightPx = 32,
            fps = 8,
        ),
        act = SpriteSpec(
            resourceKey = "hero_act",
            frameCount = 4,
            frameWidthPx = 32,
            frameHeightPx = 32,
            fps = 7,
        ),
    )

    val HeroBoy = HeroSpriteSet(
        idle = SpriteSpec(
            resourceKey = "hero_boy_idle",
            frameCount = 4,
            frameWidthPx = 32,
            frameHeightPx = 32,
            fps = 4,
        ),
        walk = SpriteSpec(
            resourceKey = "hero_boy_walk",
            frameCount = 4,
            frameWidthPx = 32,
            frameHeightPx = 32,
            fps = 8,
        ),
        act = SpriteSpec(
            resourceKey = "hero_boy_act",
            frameCount = 4,
            frameWidthPx = 32,
            frameHeightPx = 32,
            fps = 7,
        ),
    )

    val HeroGirl = HeroSpriteSet(
        idle = SpriteSpec(
            resourceKey = "hero_girl_idle",
            frameCount = 4,
            frameWidthPx = 32,
            frameHeightPx = 32,
            fps = 4,
        ),
        walk = SpriteSpec(
            resourceKey = "hero_girl_walk",
            frameCount = 4,
            frameWidthPx = 32,
            frameHeightPx = 32,
            fps = 8,
        ),
        act = SpriteSpec(
            resourceKey = "hero_girl_act",
            frameCount = 4,
            frameWidthPx = 32,
            frameHeightPx = 32,
            fps = 7,
        ),
    )

    fun heroFor(bodyType: HeroBodyType): HeroSpriteSet = when (bodyType) {
        HeroBodyType.BOY -> HeroBoy
        HeroBodyType.GIRL -> HeroGirl
    }

    val HeroTrailblazerIdle: SpriteSpec
        get() = HeroTrailblazer.idle

    val HeroTrailblazerWalk: SpriteSpec
        get() = HeroTrailblazer.walk

    val HeroTrailblazerAct: SpriteSpec
        get() = HeroTrailblazer.act

    fun resourceNodeFor(biome: HexBiome): SpriteSpec =
        ResourceNodeCatalog.byBiome(biome)?.sprite ?: VillagePropSprites.Campfire
}

enum class AscendedCrownStyle {
    TERRA_LAUREL,
    FROST_DIADEM,
    EMBER_HALO,
    GALE_CREST,
    ASTRAL_CIRCLET,
}

/**
 * Distinct layered visual specification for an Ascended companion variant.
 * Combines the species' Adult sprite strip with an animated elemental aura, crown crest,
 * and luminous highlight tint without duplicating PNG strip assets.
 */
data class AscendedVisualSpec(
    val variantKey: String,
    val speciesKey: String,
    val baseSprite: SpriteSpec,
    val auraColorHex: Long,
    val crownColorHex: Long,
    val highlightColorHex: Long,
    val crownStyle: AscendedCrownStyle,
)

