package com.aimfirststudios.walkrpg.domain.engine

import com.aimfirststudios.walkrpg.domain.model.Pet
import com.kinhearth.domain.catalog.BuildingCatalog
import kotlin.math.roundToLong

data class CampForagingPetOutcome(
    val petUpdate: PetStepUpdate,
    val herbsGathered: Long,
    val eggShardsGathered: Long,
)

data class CampForagingResolution(
    val outcomes: List<CampForagingPetOutcome>,
    val totalHerbsGathered: Long,
    val totalEggShardsGathered: Long,
    val totalBondXpEarned: Long,
) {
    companion object {
        val EMPTY = CampForagingResolution(
            outcomes = emptyList(),
            totalHerbsGathered = 0L,
            totalEggShardsGathered = 0L,
            totalBondXpEarned = 0L,
        )
    }
}

/**
 * Pure domain resolver for benched hatched pets assigned to Camp Foraging Slots.
 * While walking, assigned companions passively earn Bond XP and gather bonus Herbs (Sunberries)
 * and Egg Shards.
 */
object CampForagingResolver {
    const val BASE_FORAGING_SLOTS: Int = 2
    const val PASSIVE_BOND_XP_STEP_RATIO: Double = 0.35
    const val EGG_SHARD_ADOPTION_COST: Long = 10L

    fun maxSlotsForSanctuaryLevel(sanctuaryLevel: Int): Int =
        BuildingCatalog.campForagingSlotsForSanctuary(sanctuaryLevel)

    fun resolveWalk(
        foragingPets: List<Pet>,
        stepDelta: Long,
        bondXpMultiplier: Double = 1.0,
        sanctuaryLevel: Int = 1,
    ): CampForagingResolution {
        if (stepDelta <= 0L || foragingPets.isEmpty()) return CampForagingResolution.EMPTY

        val eligiblePets = foragingPets.filter { !it.isEgg }
        if (eligiblePets.isEmpty()) return CampForagingResolution.EMPTY

        val safeBondMult = bondXpMultiplier.coerceAtLeast(1.0)
        val safeSanctuaryLv = sanctuaryLevel.coerceAtLeast(1)
        val passiveStepEquivalent = (stepDelta.toDouble() * PASSIVE_BOND_XP_STEP_RATIO)
            .roundToLong()
            .coerceAtLeast(1L)

        var totalHerbs = 0L
        var totalShards = 0L
        var totalBond = 0L

        val outcomes = eligiblePets.map { pet ->
            val petUpdate = PetProgression.applyWalkSteps(
                pet = pet,
                stepDelta = passiveStepEquivalent,
                bondXpMultiplier = safeBondMult,
            )
            val foragingStat = pet.currentStats.foraging
            val herbYieldFactor = 1.0 + foragingStat * 0.02 + (safeSanctuaryLv - 1) * 0.08
            val herbsGathered = ((stepDelta.toDouble() / 400.0) * herbYieldFactor).toLong()
            val shardYieldFactor = 1.0 + foragingStat * 0.015
            val eggShardsGathered = ((stepDelta.toDouble() / 1_000.0) * shardYieldFactor).toLong()

            totalHerbs += herbsGathered
            totalShards += eggShardsGathered
            totalBond += petUpdate.bondXpGained

            CampForagingPetOutcome(
                petUpdate = petUpdate,
                herbsGathered = herbsGathered,
                eggShardsGathered = eggShardsGathered,
            )
        }

        return CampForagingResolution(
            outcomes = outcomes,
            totalHerbsGathered = totalHerbs,
            totalEggShardsGathered = totalShards,
            totalBondXpEarned = totalBond,
        )
    }
}
