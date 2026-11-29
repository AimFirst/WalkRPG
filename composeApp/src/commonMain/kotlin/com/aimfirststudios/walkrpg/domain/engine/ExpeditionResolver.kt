package com.aimfirststudios.walkrpg.domain.engine

import com.aimfirststudios.walkrpg.domain.model.ExpeditionDuration
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.kinhearth.domain.catalog.PetElement
import kotlin.math.ceil
import kotlin.math.roundToLong
import kotlin.random.Random

data class ExpeditionYieldPreview(
    val estimatedTotalLoot: Long,
    val estimatedBondXp: Long,
    val estimatedBeastTamingXp: Long,
    val elementMatched: Boolean,
    val lootMultiplier: Double,
)

data class ExpeditionReward(
    val resourceDrops: Map<ItemKey, Long>,
    val totalLootCount: Long,
    val bondXpGained: Long,
    val beastTamingXpGained: Long,
    val elementMatched: Boolean,
    val updatedPet: Pet,
    val didEvolve: Boolean,
)

object ExpeditionResolver {

    const val ELEMENT_MATCH_BONUS_MULTIPLIER: Double = 1.30

    fun isElementMatched(petElement: PetElement, biome: HexBiome): Boolean =
        biome.favoredElement == petElement

    fun isElementMatched(pet: Pet, biome: HexBiome): Boolean =
        biome.favoredElement != null && biome.favoredElement in pet.speciesInfo.elements

    fun previewEstimatedYield(
        pet: Pet,
        targetHex: ExploredHex,
        duration: ExpeditionDuration,
        sanctuaryLevel: Int = 1,
    ): ExpeditionYieldPreview {
        val matched = isElementMatched(pet, targetHex.biome)
        val baseTotal = computeBaseTotalLoot(
            petStage = pet.stage,
            targetTier = targetHex.tier,
            duration = duration,
            sanctuaryLevel = sanctuaryLevel,
        )
        val totalMultiplier = if (matched) ELEMENT_MATCH_BONUS_MULTIPLIER else 1.0
        val estimatedTotal = ceil(baseTotal.toDouble() * totalMultiplier).toLong().coerceAtLeast(1L)
        val bondXp = computeBondXp(duration, targetHex.tier, matched)
        val beastXp = computeBeastTamingXp(duration, targetHex.tier)
        return ExpeditionYieldPreview(
            estimatedTotalLoot = estimatedTotal,
            estimatedBondXp = bondXp,
            estimatedBeastTamingXp = beastXp,
            elementMatched = matched,
            lootMultiplier = WorldMapGenerator.tierLootMultiplier(targetHex.tier) * totalMultiplier,
        )
    }

    fun resolveReward(
        pet: Pet,
        targetHex: ExploredHex,
        durationHours: Int,
        sanctuaryLevel: Int = 1,
        random: Random = Random.Default,
    ): ExpeditionReward {
        require(!pet.isEgg) { "Hatch this egg before sending it on an expedition." }
        require(!targetHex.isCitadel) { "Pets can only be dispatched to wild explored hexes." }

        val duration = ExpeditionDuration.fromHours(durationHours)
        val matched = isElementMatched(pet, targetHex.biome)
        val baseTotal = computeBaseTotalLoot(
            petStage = pet.stage,
            targetTier = targetHex.tier,
            duration = duration,
            sanctuaryLevel = sanctuaryLevel,
        )
        val elementMult = if (matched) ELEMENT_MATCH_BONUS_MULTIPLIER else 1.0
        val totalDrops = ceil(baseTotal.toDouble() * elementMult).toLong().coerceAtLeast(1L)

        val drops = mutableMapOf<ItemKey, Long>()
        val biome = targetHex.biome
        val totalWeight = biome.woodWeight + biome.stoneWeight + biome.berryWeight
        repeat(totalDrops.toInt()) {
            val roll = random.nextInt(totalWeight)
            val item = when {
                roll < biome.woodWeight -> ItemKey.OAK_WOOD
                roll < biome.woodWeight + biome.stoneWeight -> ItemKey.RIVER_STONE
                else -> ItemKey.SUNBERRY
            }
            drops[item] = (drops[item] ?: 0L) + 1L
        }

        val bondXpGained = computeBondXp(duration, targetHex.tier, matched)
        val beastTamingXpGained = computeBeastTamingXp(duration, targetHex.tier)
        val newBondXp = pet.bondXp + bondXpGained
        val nextStage = PetProgression.stageForHatchedBondXp(newBondXp)
        val updatedPet = pet.copy(
            stage = nextStage,
            bondXp = newBondXp,
        )

        return ExpeditionReward(
            resourceDrops = drops.toMap(),
            totalLootCount = totalDrops,
            bondXpGained = bondXpGained,
            beastTamingXpGained = beastTamingXpGained,
            elementMatched = matched,
            updatedPet = updatedPet,
            didEvolve = nextStage != pet.stage,
        )
    }

    private fun computeBaseTotalLoot(
        petStage: PetStage,
        targetTier: Int,
        duration: ExpeditionDuration,
        sanctuaryLevel: Int,
    ): Long {
        val stageMult = when (petStage) {
            PetStage.EGG -> 0.5
            PetStage.HATCHLING -> 1.0
            PetStage.JUVENILE -> 1.25
            PetStage.GUARDIAN -> 1.55
        }
        val tierMult = WorldMapGenerator.tierLootMultiplier(targetTier)
        val sanctuaryBonus = 1.0 + (sanctuaryLevel.coerceAtLeast(1) - 1) * 0.08
        return (duration.baseLootRolls.toDouble() * tierMult * stageMult * sanctuaryBonus)
            .roundToLong()
            .coerceAtLeast(1L)
    }

    private fun computeBondXp(
        duration: ExpeditionDuration,
        targetTier: Int,
        elementMatched: Boolean,
    ): Long {
        val tierScale = 1.0 + (targetTier.coerceAtLeast(1) - 1) * 0.25
        val matchScale = if (elementMatched) 1.20 else 1.0
        return (duration.baseBondXp.toDouble() * tierScale * matchScale).roundToLong()
    }

    private fun computeBeastTamingXp(
        duration: ExpeditionDuration,
        targetTier: Int,
    ): Long {
        val tierScale = 1.0 + (targetTier.coerceAtLeast(1) - 1) * 0.20
        return (duration.baseBeastTamingXp.toDouble() * tierScale).roundToLong()
    }
}
