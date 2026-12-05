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
    val oreWeight: Int,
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
        woodWeight = 25,
        stoneWeight = 25,
        oreWeight = 25,
        berryWeight = 25,
        subtitle = "The warm central hearth where your Tribe's buildings and Sanctuary stand.",
        encounterSummary = "Safe Haven",
    ),
    WHISPERING_WOODS(
        dbKey = "whispering_woods",
        displayName = "Whispering Woods",
        zoneBiome = ZoneBiome.FOREST,
        favoredElement = PetElement.TERRA,
        hasBeasts = true,
        baseEncounterChance = 0.30,
        baseMonsterPower = 14,
        woodWeight = 50,
        stoneWeight = 12,
        oreWeight = 10,
        berryWeight = 28,
        subtitle = "Sun-dappled timberland rich in Oak Wood and wild Sunberries.",
        encounterSummary = "Timber Wolves & Bramble Sprites",
    ),
    MOSSY_QUARRY(
        dbKey = "mossy_quarry",
        displayName = "Mossy Quarry",
        zoneBiome = ZoneBiome.QUARRY_CAVERN,
        favoredElement = PetElement.TERRA,
        hasBeasts = false,
        baseEncounterChance = 0.40,
        baseMonsterPower = 18,
        woodWeight = 12,
        stoneWeight = 44,
        oreWeight = 32,
        berryWeight = 12,
        subtitle = "Ancient terraced stoneworks rich in dense River Stone and Iron Ore.",
        encounterSummary = "Pebble Golems & Quarry Beetles",
    ),
    MISTY_BOG(
        dbKey = "misty_bog",
        displayName = "Misty Bog",
        zoneBiome = ZoneBiome.SWAMP,
        favoredElement = PetElement.GALE,
        hasBeasts = true,
        baseEncounterChance = 0.50,
        baseMonsterPower = 22,
        woodWeight = 20,
        stoneWeight = 10,
        oreWeight = 12,
        berryWeight = 58,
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
        woodWeight = 10,
        stoneWeight = 38,
        oreWeight = 37,
        berryWeight = 15,
        subtitle = "Luminous subterranean vaults pulsing with starlit mineral and ore veins.",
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
        woodWeight = 32,
        stoneWeight = 24,
        oreWeight = 24,
        berryWeight = 20,
        subtitle = "Windswept alpine pines and glacial crags guarding high-tier bounty.",
        encounterSummary = "Rime Stags & Frostfang Stalkers",
    ),
    EMBER_CALDERA(
        dbKey = "ember_caldera",
        displayName = "Ember Caldera",
        zoneBiome = ZoneBiome.QUARRY_CAVERN,
        favoredElement = PetElement.EMBER,
        hasBeasts = true,
        baseEncounterChance = 0.60,
        baseMonsterPower = 38,
        woodWeight = 15,
        stoneWeight = 30,
        oreWeight = 35,
        berryWeight = 20,
        subtitle = "Volcanic basalt ridges veined with molten iron slag and smoldering ember vents.",
        encounterSummary = "Caldera Hellhounds & Magma Wyrms",
    ),
    ASTRAL_SANCTUM(
        dbKey = "astral_sanctum",
        displayName = "Astral Sanctum",
        zoneBiome = ZoneBiome.SWAMP,
        favoredElement = PetElement.ASTRAL,
        hasBeasts = true,
        baseEncounterChance = 0.64,
        baseMonsterPower = 44,
        woodWeight = 22,
        stoneWeight = 24,
        oreWeight = 26,
        berryWeight = 28,
        subtitle = "Starlit floating ruins humming with celestial essence and apex astral phantoms.",
        encounterSummary = "Astral Wraiths & Eclipse Guardians",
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
            EMBER_CALDERA,
            ASTRAL_SANCTUM,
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
