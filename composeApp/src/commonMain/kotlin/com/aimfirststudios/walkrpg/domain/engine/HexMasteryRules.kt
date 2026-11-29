package com.aimfirststudios.walkrpg.domain.engine

import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.kinhearth.domain.catalog.PetSpeciesCatalog
import com.kinhearth.domain.catalog.PetSpeciesInfo

/**
 * Pure domain rules for 3-Star Biome Hex Mastery:
 * - 1 Star  (1,000 steps):  +15% resource yield
 * - 2 Stars (5,000 steps):  +30% resource yield & +15% Sanctuary Expedition speed
 * - 3 Stars (15,000 steps): +50% resource yield & unlocks rare elemental egg drops on that tile
 */
object HexMasteryRules {
    const val MAX_STARS: Int = 3
    const val STAR_1_STEPS: Long = 1_000L
    const val STAR_2_STEPS: Long = 5_000L
    const val STAR_3_STEPS: Long = 15_000L

    fun starsForSteps(stepsInvested: Long): Int {
        val safeSteps = stepsInvested.coerceAtLeast(0L)
        return when {
            safeSteps >= STAR_3_STEPS -> 3
            safeSteps >= STAR_2_STEPS -> 2
            safeSteps >= STAR_1_STEPS -> 1
            else -> 0
        }
    }

    fun nextStarThreshold(currentStars: Int): Long? = when (currentStars.coerceIn(0, MAX_STARS)) {
        0 -> STAR_1_STEPS
        1 -> STAR_2_STEPS
        2 -> STAR_3_STEPS
        else -> null
    }

    fun progressTowardNextStar(stepsInvested: Long): Float {
        val safeSteps = stepsInvested.coerceAtLeast(0L)
        val stars = starsForSteps(safeSteps)
        if (stars >= MAX_STARS) return 1f
        val floorSteps = when (stars) {
            0 -> 0L
            1 -> STAR_1_STEPS
            else -> STAR_2_STEPS
        }
        val nextTarget = nextStarThreshold(stars) ?: return 1f
        val span = (nextTarget - floorSteps).coerceAtLeast(1L)
        val progress = (safeSteps - floorSteps).coerceIn(0L, span)
        return (progress.toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }

    fun overallMasteryProgress(stepsInvested: Long): Float {
        val safeSteps = stepsInvested.coerceAtLeast(0L)
        val stars = starsForSteps(safeSteps)
        if (stars >= MAX_STARS) return 1f
        return ((stars.toFloat() + progressTowardNextStar(safeSteps)) / MAX_STARS.toFloat())
            .coerceIn(0f, 1f)
    }

    fun resourceYieldBonusPct(stars: Int): Double = when (stars.coerceIn(0, MAX_STARS)) {
        1 -> 0.15
        2 -> 0.30
        3 -> 0.50
        else -> 0.0
    }

    fun expeditionSpeedBonusPct(stars: Int): Double =
        if (stars >= 2) 0.15 else 0.0

    fun unlocksRareElementalEggs(stars: Int): Boolean =
        stars >= 3

    fun rareEggChanceBonusPct(stars: Int): Double =
        if (stars >= 3) 0.06 else 0.0

    fun rareEggSpeciesForBiome(biome: HexBiome, rollSeed: Int): PetSpeciesInfo {
        val favored = biome.favoredElement
        val matching = if (favored != null) {
            PetSpeciesCatalog.rareSpecies.filter { favored in it.elements }
        } else {
            emptyList()
        }
        val pool = matching.ifEmpty { PetSpeciesCatalog.rareSpecies }
        val index = (rollSeed.coerceAtLeast(0)) % pool.size
        return pool[index]
    }

    fun starBadgeText(stars: Int): String = when (stars.coerceIn(0, MAX_STARS)) {
        1 -> "★"
        2 -> "★★"
        3 -> "★★★"
        else -> ""
    }

    fun starTrackText(stars: Int): String {
        val filled = stars.coerceIn(0, MAX_STARS)
        return "★".repeat(filled) + "☆".repeat(MAX_STARS - filled)
    }

    fun perkSummary(stars: Int): String = when (stars.coerceIn(0, MAX_STARS)) {
        1 -> "+15% Resource Yield"
        2 -> "+30% Resource Yield • +15% Expedition Speed"
        3 -> "+50% Resource Yield • +15% Expedition Speed • Rare Elemental Eggs"
        else -> "Walk 1,000 steps here for 1★ (+15% Yield)"
    }
}
