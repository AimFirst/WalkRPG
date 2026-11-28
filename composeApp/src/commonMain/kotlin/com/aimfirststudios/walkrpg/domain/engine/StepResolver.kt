package com.aimfirststudios.walkrpg.domain.engine

import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.StarterZone
import kotlin.math.max
import kotlin.random.Random

class StepResolver(
    private val random: Random = Random.Default,
) {

    fun resolve(
        stepDelta: Long,
        zone: StarterZone,
        player: Player,
        activePartnerPet: Pet?,
    ): StepResolutionResult {
        val safeSteps = stepDelta.coerceAtLeast(0L)
        val stepsPerAction = stepsPerAction(player.bootsTier)
        if (safeSteps == 0L) {
            return StepResolutionResult(
                stepsProcessed = 0L,
                stepsPerAction = stepsPerAction,
                actionsResolved = 0,
                remainderSteps = 0L,
                xpGained = 0L,
                updatedPlayer = player,
                leveledUp = false,
                resourceDrops = emptyMap(),
                scoutingPointsEarned = 0L,
                petUpdate = activePartnerPet?.let { PetProgression.applyWalkSteps(it, 0L) },
            )
        }

        val actionsResolved = (safeSteps / stepsPerAction).toInt()
        val remainderSteps = safeSteps % stepsPerAction

        val drops = mutableMapOf<ItemKey, Long>()
        val companionBonusChance = activePartnerBonusDropChance(activePartnerPet)
        val weaponCritChance = ((player.weaponTier.coerceAtLeast(1) - 1) * 0.06).coerceAtMost(0.45)

        repeat(actionsResolved) {
            val rolledItem = rollZoneItem(zone)
            var amount = 1L
            if (random.nextDouble() < weaponCritChance) {
                amount += 1L
            }
            if (companionBonusChance > 0.0 && random.nextDouble() < companionBonusChance) {
                amount += 1L
            }
            drops[rolledItem] = (drops[rolledItem] ?: 0L) + amount
        }

        val xpGained = actionsResolved.toLong() * xpPerAction(player.weaponTier)
        val newTotalXp = player.xp + xpGained
        val newLevel = LevelProgression.levelForTotalXp(newTotalXp)
        val updatedPlayer = player.copy(
            xp = newTotalXp,
            level = newLevel,
        )

        val petUpdate = activePartnerPet?.let { pet ->
            PetProgression.applyWalkSteps(pet, safeSteps)
        }

        return StepResolutionResult(
            stepsProcessed = safeSteps,
            stepsPerAction = stepsPerAction,
            actionsResolved = actionsResolved,
            remainderSteps = remainderSteps,
            xpGained = xpGained,
            updatedPlayer = updatedPlayer,
            leveledUp = newLevel > player.level,
            resourceDrops = drops.toMap(),
            scoutingPointsEarned = safeSteps,
            petUpdate = petUpdate,
        )
    }

    private fun rollZoneItem(zone: StarterZone): ItemKey {
        val totalWeight = zone.woodWeight + zone.stoneWeight + zone.berryWeight
        val roll = random.nextInt(totalWeight)
        return when {
            roll < zone.woodWeight -> ItemKey.OAK_WOOD
            roll < zone.woodWeight + zone.stoneWeight -> ItemKey.RIVER_STONE
            else -> ItemKey.SUNBERRY
        }
    }

    private fun activePartnerBonusDropChance(pet: Pet?): Double {
        if (pet == null || pet.stage == PetStage.EGG) return 0.0
        val stageBase = when (pet.stage) {
            PetStage.EGG -> 0.0
            PetStage.HATCHLING -> 0.08
            PetStage.JUVENILE -> 0.16
            PetStage.GUARDIAN -> 0.25
        }
        val bondBonus = (PetProgression.bondLevel(pet.bondXp) - 1) * 0.01
        return (stageBase + bondBonus).coerceAtMost(0.40)
    }

    companion object {
        fun stepsPerAction(bootsTier: Int): Int =
            max(10, 50 - (bootsTier.coerceAtLeast(1) - 1) * 2)

        fun xpPerAction(weaponTier: Int): Long =
            15L + (weaponTier.coerceAtLeast(1) - 1) * 4L
    }
}

data class StepResolutionResult(
    val stepsProcessed: Long,
    val stepsPerAction: Int,
    val actionsResolved: Int,
    val remainderSteps: Long,
    val xpGained: Long,
    val updatedPlayer: Player,
    val leveledUp: Boolean,
    val resourceDrops: Map<ItemKey, Long>,
    val scoutingPointsEarned: Long,
    val petUpdate: PetStepUpdate?,
)
