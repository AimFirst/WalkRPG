package com.aimfirststudios.walkrpg.domain.engine

import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetStage

object PetProgression {
    const val STARTER_EGG_HATCH_STEPS: Int = 2000
    const val SUNBERRY_BOND_XP: Long = 150L
    const val JUVENILE_BOND_XP_THRESHOLD: Long = 1000L
    const val GUARDIAN_BOND_XP_THRESHOLD: Long = 3000L
    private const val BOND_XP_PER_BOND_LEVEL: Long = 250L

    fun stageForHatchedBondXp(bondXp: Long): PetStage = when {
        bondXp >= GUARDIAN_BOND_XP_THRESHOLD -> PetStage.GUARDIAN
        bondXp >= JUVENILE_BOND_XP_THRESHOLD -> PetStage.JUVENILE
        else -> PetStage.HATCHLING
    }

    fun bondLevel(bondXp: Long): Int =
        1 + (bondXp.coerceAtLeast(0L) / BOND_XP_PER_BOND_LEVEL).toInt()

    fun applyWalkSteps(pet: Pet, stepDelta: Long): PetStepUpdate {
        if (stepDelta <= 0L) {
            return PetStepUpdate(
                updatedPet = pet,
                didHatch = false,
                didEvolve = false,
                bondXpGained = 0L,
                hatchStepsApplied = 0,
            )
        }

        if (pet.stage == PetStage.EGG) {
            val remainingBefore = pet.hatchStepsRemaining.coerceAtLeast(0)
            if (stepDelta < remainingBefore) {
                val applied = stepDelta.toInt()
                return PetStepUpdate(
                    updatedPet = pet.copy(hatchStepsRemaining = remainingBefore - applied),
                    didHatch = false,
                    didEvolve = false,
                    bondXpGained = 0L,
                    hatchStepsApplied = applied,
                )
            }

            val overflowSteps = (stepDelta - remainingBefore).coerceAtLeast(0L)
            val newBondXp = pet.bondXp + overflowSteps
            val evolvedStage = stageForHatchedBondXp(newBondXp)
            val hatchedName = if (pet.name == "Mystery Egg") {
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
                bondXpGained = overflowSteps,
                hatchStepsApplied = remainingBefore,
            )
        }

        val newBondXp = pet.bondXp + stepDelta
        val nextStage = stageForHatchedBondXp(newBondXp)
        return PetStepUpdate(
            updatedPet = pet.copy(
                stage = nextStage,
                hatchStepsRemaining = 0,
                bondXp = newBondXp,
            ),
            didHatch = false,
            didEvolve = nextStage != pet.stage,
            bondXpGained = stepDelta,
            hatchStepsApplied = 0,
        )
    }

    fun feedSunberry(pet: Pet): PetFeedResult {
        require(pet.stage != PetStage.EGG) {
            "Walk ${pet.hatchStepsRemaining} more steps to hatch this egg before feeding Sunberries."
        }
        val newBondXp = pet.bondXp + SUNBERRY_BOND_XP
        val nextStage = stageForHatchedBondXp(newBondXp)
        return PetFeedResult(
            updatedPet = pet.copy(
                stage = nextStage,
                bondXp = newBondXp,
            ),
            bondXpGained = SUNBERRY_BOND_XP,
            didEvolve = nextStage != pet.stage,
        )
    }

    private fun defaultHatchedNameForSpecies(species: String): String = when (species.lowercase()) {
        "mosskit", "moss_fox" -> "Bramble"
        "emberpup" -> "Cinder"
        else -> "Sprout"
    }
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
    val didEvolve: Boolean,
)
