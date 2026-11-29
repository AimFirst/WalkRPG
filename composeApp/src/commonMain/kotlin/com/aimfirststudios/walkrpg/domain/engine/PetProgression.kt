package com.aimfirststudios.walkrpg.domain.engine

import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.kinhearth.domain.catalog.PetSpeciesCatalog
import com.kinhearth.domain.catalog.PetTreatItem
import kotlin.math.ceil
import kotlin.math.roundToLong

object PetProgression {
    const val STARTER_EGG_HATCH_STEPS: Int = 2000
    const val HYBRID_EGG_HATCH_STEPS: Int = 3000
    const val SUNBERRY_BOND_XP: Long = 150L
    const val JUVENILE_BOND_XP_THRESHOLD: Long = 1000L
    const val GUARDIAN_BOND_XP_THRESHOLD: Long = 3000L
    private const val BOND_XP_PER_BOND_LEVEL: Long = 250L

    fun eggHatchTargetSteps(pet: Pet): Int =
        if (pet.speciesInfo.isHybrid) HYBRID_EGG_HATCH_STEPS else STARTER_EGG_HATCH_STEPS

    fun stageForHatchedBondXp(bondXp: Long): PetStage = when {
        bondXp >= GUARDIAN_BOND_XP_THRESHOLD -> PetStage.GUARDIAN
        bondXp >= JUVENILE_BOND_XP_THRESHOLD -> PetStage.JUVENILE
        else -> PetStage.HATCHLING
    }

    fun bondLevel(bondXp: Long): Int =
        1 + (bondXp.coerceAtLeast(0L) / BOND_XP_PER_BOND_LEVEL).toInt()

    fun applyWalkSteps(
        pet: Pet,
        stepDelta: Long,
        hatchSpeedMultiplier: Double = 1.0,
        bondXpMultiplier: Double = 1.0,
    ): PetStepUpdate {
        if (stepDelta <= 0L) {
            return PetStepUpdate(
                updatedPet = pet,
                didHatch = false,
                didEvolve = false,
                bondXpGained = 0L,
                hatchStepsApplied = 0,
            )
        }

        val safeHatchMult = hatchSpeedMultiplier.coerceAtLeast(1.0)
        val safeBondMult = bondXpMultiplier.coerceAtLeast(1.0)

        if (pet.stage == PetStage.EGG) {
            val remainingBefore = pet.hatchStepsRemaining.coerceAtLeast(0)
            val effectiveHatchProgress = (stepDelta.toDouble() * safeHatchMult).roundToLong()

            if (effectiveHatchProgress < remainingBefore) {
                val applied = effectiveHatchProgress.toInt()
                return PetStepUpdate(
                    updatedPet = pet.copy(hatchStepsRemaining = remainingBefore - applied),
                    didHatch = false,
                    didEvolve = false,
                    bondXpGained = 0L,
                    hatchStepsApplied = applied,
                )
            }

            val rawStepsNeededToHatch = ceil(remainingBefore.toDouble() / safeHatchMult).toLong()
                .coerceIn(0L, stepDelta)
            val overflowRawSteps = (stepDelta - rawStepsNeededToHatch).coerceAtLeast(0L)
            val overflowBondXp = (overflowRawSteps.toDouble() * safeBondMult).roundToLong()
            val newBondXp = pet.bondXp + overflowBondXp
            val evolvedStage = stageForHatchedBondXp(newBondXp)
            val hatchedName = if (pet.name == "Mystery Egg" || pet.name.endsWith(" Egg")) {
                defaultHatchedNameForSpecies(pet.species)
            } else {
                pet.name
            }
            return PetStepUpdate(
                updatedPet = pet.copy(
                    name = hatchedName,
                    stage = evolvedStage,
                    hatchStepsRemaining = 0,
                    bondXp = newBondXp,
                ),
                didHatch = true,
                didEvolve = evolvedStage != PetStage.HATCHLING,
                bondXpGained = overflowBondXp,
                hatchStepsApplied = remainingBefore,
            )
        }

        val gainedBondXp = (stepDelta.toDouble() * safeBondMult).roundToLong()
        val newBondXp = pet.bondXp + gainedBondXp
        val nextStage = stageForHatchedBondXp(newBondXp)
        return PetStepUpdate(
            updatedPet = pet.copy(
                stage = nextStage,
                hatchStepsRemaining = 0,
                bondXp = newBondXp,
            ),
            didHatch = false,
            didEvolve = nextStage != pet.stage,
            bondXpGained = gainedBondXp,
            hatchStepsApplied = 0,
        )
    }

    fun feedTreat(
        pet: Pet,
        treat: PetTreatItem,
        bondXpMultiplier: Double = 1.0,
    ): PetFeedResult {
        require(pet.stage != PetStage.EGG) {
            "Walk ${pet.hatchStepsRemaining} more steps to hatch this egg before feeding treats."
        }
        val gainedBondXp = (treat.baseBondXp.toDouble() * bondXpMultiplier.coerceAtLeast(1.0)).roundToLong()
        val newBondXp = pet.bondXp + gainedBondXp
        val nextStage = stageForHatchedBondXp(newBondXp)
        return PetFeedResult(
            updatedPet = pet.copy(
                stage = nextStage,
                bondXp = newBondXp,
            ),
            bondXpGained = gainedBondXp,
            beastTamingXpGained = treat.beastTamingXp,
            didEvolve = nextStage != pet.stage,
        )
    }

    fun feedSunberry(pet: Pet, bondXpMultiplier: Double = 1.0): PetFeedResult =
        feedTreat(pet = pet, treat = PetTreatItem.RawSunberry, bondXpMultiplier = bondXpMultiplier)

    private fun defaultHatchedNameForSpecies(species: String): String =
        PetSpeciesCatalog.infoFor(species).defaultHatchedName
}

data class PetStepUpdate(
    val updatedPet: Pet,
    val didHatch: Boolean,
    val didEvolve: Boolean,
    val bondXpGained: Long,
    val hatchStepsApplied: Int,
)

data class PetFeedResult(
    val updatedPet: Pet,
    val bondXpGained: Long,
    val beastTamingXpGained: Long,
    val didEvolve: Boolean,
)
