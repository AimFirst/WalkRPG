package com.aimfirststudios.walkrpg.domain.model

import com.aimfirststudios.walkrpg.domain.engine.HexMasteryRules
import com.kinhearth.domain.catalog.PetElement
import kotlin.math.abs

enum class HexBiome(
    val dbKey: String,
    val displayName: String,
    val zoneBiome: ZoneBiome,
    val favoredElement: PetElement?,
    val hasBeasts: Boolean,
    val baseEncounterChance: Double,
    val baseMonsterPower: Int,
    val woodWeight: Int,
    val stoneWeight: Int,
    val berryWeight: Int,
    val subtitle: String,
    val encounterSummary: String,
) {
    CITADEL(
        dbKey = "citadel",
        displayName = "Tribe Citadel",
        zoneBiome = ZoneBiome.FOREST,
        favoredElement = null,
        hasBeasts = false,
        baseEncounterChance = 0.0,
        baseMonsterPower = 0,
        woodWeight = 34,
        stoneWeight = 33,
        berryWeight = 33,
        subtitle = "The warm central hearth where your Tribe's buildings and Sanctuary stand.",
        encounterSummary = "Safe Haven",
    ),
    WHISPERING_WOODS(
        dbKey = "whispering_woods",
        displayName = "Whispering Woods",
        zoneBiome = ZoneBiome.FOREST,
        favoredElement = PetElement.MOSS,
        hasBeasts = true,
        baseEncounterChance = 0.30,
        baseMonsterPower = 14,
        woodWeight = 55,
        stoneWeight = 15,
        berryWeight = 30,
        subtitle = "Sun-dappled timberland rich in Oak Wood and wild Sunberries.",
        encounterSummary = "Timber Wolves & Bramble Sprites",
    ),
    MOSSY_QUARRY(
        dbKey = "mossy_quarry",
        displayName = "Mossy Quarry",
        zoneBiome = ZoneBiome.QUARRY_CAVERN,
        favoredElement = PetElement.STONE,
        hasBeasts = false,
        baseEncounterChance = 0.40,
        baseMonsterPower = 18,
        woodWeight = 20,
        stoneWeight = 60,
        berryWeight = 20,
        subtitle = "Ancient terraced stoneworks rich in dense River Stone.",
        encounterSummary = "Pebble Golems & Quarry Beetles",
    ),
    MISTY_BOG(
        dbKey = "misty_bog",
        displayName = "Misty Bog",
        zoneBiome = ZoneBiome.SWAMP,
        favoredElement = PetElement.FLAME,
        hasBeasts = true,
        baseEncounterChance = 0.50,
        baseMonsterPower = 22,
        woodWeight = 25,
        stoneWeight = 15,
        berryWeight = 60,
        subtitle = "Steaming marshland thick with Sunberry reeds and lurking swamp beasts.",
        encounterSummary = "Bogfang Hounds & Mire Lurkers",
    ),
    CRYSTAL_CAVERN(
        dbKey = "crystal_cavern",
        displayName = "Crystal Cavern",
        zoneBiome = ZoneBiome.QUARRY_CAVERN,
        favoredElement = PetElement.ASTRAL,
        hasBeasts = false,
        baseEncounterChance = 0.52,
        baseMonsterPower = 28,
        woodWeight = 15,
        stoneWeight = 65,
        berryWeight = 20,
        subtitle = "Luminous subterranean vaults pulsing with starlit mineral veins.",
        encounterSummary = "Prism Golems & Geode Crawlers",
    ),
    FROSTPEAK_RIDGE(
        dbKey = "frostpeak_ridge",
        displayName = "Frostpeak Ridge",
        zoneBiome = ZoneBiome.FOREST,
        favoredElement = PetElement.FROST,
        hasBeasts = true,
        baseEncounterChance = 0.56,
        baseMonsterPower = 32,
        woodWeight = 40,
        stoneWeight = 35,
        berryWeight = 25,
        subtitle = "Windswept alpine pines and glacial crags guarding high-tier bounty.",
        encounterSummary = "Rime Stags & Frostfang Stalkers",
    );

    val preferredElement: PetElement?
        get() = favoredElement

    companion object {
        val wildBiomes: List<HexBiome> = listOf(
            WHISPERING_WOODS,
            MOSSY_QUARRY,
            MISTY_BOG,
            CRYSTAL_CAVERN,
            FROSTPEAK_RIDGE,
        )

        fun fromDbKey(raw: String): HexBiome? =
            entries.firstOrNull { it.dbKey.equals(raw, ignoreCase = true) }
    }
}

data class HexCoordinate(
    val q: Int,
    val r: Int,
) {
    val s: Int get() = -q - r

    fun distanceTo(other: HexCoordinate): Int =
        (abs(q - other.q) + abs(r - other.r) + abs(s - other.s)) / 2

    fun distanceFromOrigin(): Int = distanceTo(ORIGIN)

    fun neighbors(): List<HexCoordinate> = AXIAL_DIRECTIONS.map { (dq, dr) ->
        HexCoordinate(q + dq, r + dr)
    }

    fun isAdjacentTo(other: HexCoordinate): Boolean = distanceTo(other) == 1

    fun label(): String = "($q, $r)"

    companion object {
        val ORIGIN = HexCoordinate(0, 0)
        val STARTER_WOODS = HexCoordinate(1, 0)
        val STARTER_QUARRY = HexCoordinate(0, 1)

        private val AXIAL_DIRECTIONS = listOf(
            1 to 0,
            1 to -1,
            0 to -1,
            -1 to 0,
            -1 to 1,
            0 to 1,
        )
    }
}

data class ExploredHex(
    val tribeId: String,
    val coordinate: HexCoordinate,
    val biome: HexBiome,
    val tier: Int,
    val unlockedByPlayerId: String? = null,
    val unlockedAtEpochMillis: Long = 0L,
    val stepsInvested: Long = 0L,
    val masteryStars: Int = HexMasteryRules.starsForSteps(stepsInvested),
) {
    val isCitadel: Boolean get() = biome == HexBiome.CITADEL

    val effectiveMasteryStars: Int
        get() = if (isCitadel) {
            0
        } else {
            maxOf(masteryStars.coerceIn(0, HexMasteryRules.MAX_STARS), HexMasteryRules.starsForSteps(stepsInvested))
        }

    val masteryResourceYieldBonusPct: Double
        get() = if (isCitadel) 0.0 else HexMasteryRules.resourceYieldBonusPct(effectiveMasteryStars)

    val masteryExpeditionSpeedBonusPct: Double
        get() = if (isCitadel) 0.0 else HexMasteryRules.expeditionSpeedBonusPct(effectiveMasteryStars)

    val unlocksRareElementalEggs: Boolean
        get() = !isCitadel && HexMasteryRules.unlocksRareElementalEggs(effectiveMasteryStars)

    val displayTitle: String
        get() = if (isCitadel) biome.displayName else "Tier $tier ${biome.displayName}"

    fun withAddedSteps(delta: Long): ExploredHex {
        if (isCitadel || delta <= 0L) return this
        val nextSteps = stepsInvested + delta
        return copy(
            stepsInvested = nextSteps,
            masteryStars = HexMasteryRules.starsForSteps(nextSteps),
        )
    }
}

data class FrontierHexPreview(
    val coordinate: HexCoordinate,
    val biome: HexBiome,
    val tier: Int,
    val scoutingCost: Long,
) {
    val displayTitle: String get() = "Tier $tier ${biome.displayName}"
}

data class TribeActivityEvent(
    val id: String,
    val tribeId: String,
    val actorPlayerId: String?,
    val eventType: String,
    val summary: String,
    val createdAtEpochMillis: Long,
)
