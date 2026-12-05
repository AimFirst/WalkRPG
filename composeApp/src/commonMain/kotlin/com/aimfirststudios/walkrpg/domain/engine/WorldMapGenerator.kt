package com.aimfirststudios.walkrpg.domain.engine

import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.FrontierHexPreview
import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.HexCoordinate
import com.kinhearth.domain.catalog.ProgressionTierCatalog
import kotlin.math.max
import kotlin.math.roundToInt

object WorldMapGenerator {

    private val tierOnePool = listOf(
        HexBiome.WHISPERING_WOODS,
        HexBiome.MOSSY_QUARRY,
        HexBiome.MISTY_BOG,
    )

    private val outerRingPool = listOf(
        HexBiome.WHISPERING_WOODS,
        HexBiome.MOSSY_QUARRY,
        HexBiome.MISTY_BOG,
        HexBiome.CRYSTAL_CAVERN,
        HexBiome.FROSTPEAK_RIDGE,
    )

    fun tierFor(coord: HexCoordinate): Int =
        max(1, coord.distanceFromOrigin())

    fun scoutingUnlockCost(tier: Int): Long {
        val safeTier = tier.coerceAtLeast(1).toLong()
        return 1_000L * safeTier * safeTier
    }

    fun seedFor(tribeId: String, coord: HexCoordinate): Long {
        var hash = -3750763034362895579L // FNV-1a 64-bit offset basis
        val fnvPrime = 1099511628211L
        for (ch in tribeId) {
            hash = hash xor ch.code.toLong()
            hash *= fnvPrime
        }
        hash = hash xor 0xFFL
        hash *= fnvPrime
        hash = hash xor coord.q.toLong()
        hash *= fnvPrime
        hash = hash xor coord.r.toLong()
        hash *= fnvPrime

        // SplitMix64 finalizer for uniform bit distribution
        var z = hash + -7046029254386353131L
        z = (z xor (z ushr 30)) * -4658895280553007687L
        z = (z xor (z ushr 27)) * -7723592293110705685L
        return z xor (z ushr 31)
    }

    fun biomeFor(tribeId: String, coord: HexCoordinate): HexBiome = when (coord) {
        HexCoordinate.ORIGIN -> HexBiome.CITADEL
        HexCoordinate.STARTER_WOODS -> HexBiome.WHISPERING_WOODS
        HexCoordinate.STARTER_QUARRY -> HexBiome.MOSSY_QUARRY
        else -> {
            val tier = tierFor(coord)
            val tierBiomes = ProgressionTierCatalog.forTier(tier).hexBiomes
                .sortedBy { it.ordinal }
                .ifEmpty { tierOnePool }
            val rawSeed = seedFor(tribeId, coord)
            val positiveIndex = ((rawSeed ushr 1) % tierBiomes.size.toLong()).toInt()
            tierBiomes[positiveIndex]
        }
    }

    fun previewHex(tribeId: String, coord: HexCoordinate): FrontierHexPreview {
        val tier = tierFor(coord)
        return FrontierHexPreview(
            coordinate = coord,
            biome = biomeFor(tribeId, coord),
            tier = tier,
            scoutingCost = scoutingUnlockCost(tier),
        )
    }

    fun starterHexes(tribeId: String): List<ExploredHex> = listOf(
        ExploredHex(
            tribeId = tribeId,
            coordinate = HexCoordinate.ORIGIN,
            biome = HexBiome.CITADEL,
            tier = 1,
        ),
        ExploredHex(
            tribeId = tribeId,
            coordinate = HexCoordinate.STARTER_WOODS,
            biome = HexBiome.WHISPERING_WOODS,
            tier = 1,
        ),
        ExploredHex(
            tribeId = tribeId,
            coordinate = HexCoordinate.STARTER_QUARRY,
            biome = HexBiome.MOSSY_QUARRY,
            tier = 1,
        ),
    )

    fun frontierHexes(
        tribeId: String,
        explored: List<ExploredHex>,
    ): List<FrontierHexPreview> {
        val exploredCoords = explored.mapTo(mutableSetOf()) { it.coordinate }
        val frontierCoords = linkedSetOf<HexCoordinate>()
        for (tile in explored) {
            for (neighbor in tile.coordinate.neighbors()) {
                if (neighbor !in exploredCoords) {
                    frontierCoords.add(neighbor)
                }
            }
        }
        return frontierCoords
            .map { previewHex(tribeId, it) }
            .sortedWith(compareBy<FrontierHexPreview> { it.tier }.thenBy { it.coordinate.q }.thenBy { it.coordinate.r })
    }

    fun tierLootMultiplier(tier: Int): Double =
        ProgressionTierCatalog.forTier(tier).baseMaterialDropMultiplier

    fun tierXpMultiplier(tier: Int): Double =
        1.0 + (tier.coerceAtLeast(1) - 1) * 0.35

    fun scaledMonsterPower(biome: HexBiome, tier: Int): Int {
        if (biome == HexBiome.CITADEL || biome.baseMonsterPower <= 0) return 0
        val factor = 1.0 + (tier.coerceAtLeast(1) - 1) * 0.65
        return (biome.baseMonsterPower.toDouble() * factor).roundToInt()
    }

    fun scaledEncounterChance(biome: HexBiome, tier: Int): Double {
        if (biome == HexBiome.CITADEL || biome.baseEncounterChance <= 0.0) return 0.0
        return (biome.baseEncounterChance + (tier.coerceAtLeast(1) - 1) * 0.04).coerceAtMost(0.80)
    }
}
