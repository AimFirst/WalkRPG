package com.aimfirststudios.walkrpg.domain.engine

import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.kinhearth.domain.catalog.ArenaRewardItem
import com.kinhearth.domain.catalog.PetRarity
import com.kinhearth.domain.catalog.PetSpeciesCatalog
import com.kinhearth.domain.catalog.PetSpeciesInfo
import com.kinhearth.domain.catalog.PetTraitCatalog
import com.kinhearth.domain.catalog.PetTraitEffects
import com.kinhearth.domain.catalog.PetTreatItem
import com.kinhearth.domain.catalog.ProgressionMaterialItem
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.math.roundToLong

object PetProgression {
    const val STARTER_EGG_HATCH_STEPS: Int = 2000
    const val RARE_EGG_HATCH_STEPS: Int = 3500
    const val MYTHIC_EGG_HATCH_STEPS: Int = 5000
    const val HYBRID_EGG_HATCH_STEPS: Int = RARE_EGG_HATCH_STEPS
    const val SUNBERRY_BOND_XP: Long = 150L
    const val BASE_LEVEL_XP: Long = 450L
    const val LEVEL_XP_STEP_INCREMENT: Long = 150L
    const val TEEN_LEVEL: Int = 10
    const val ADULT_LEVEL: Int = 20
    const val MAX_PET_LEVEL: Int = 50
    const val FAVORITE_TREAT_MULTIPLIER: Double = 2.0

    fun eggHatchTargetSteps(pet: Pet): Int =
        pet.speciesInfo.rarity.hatchSteps

    fun xpRequiredForLevelStep(currentLevel: Int): Long {
        val safeLv = currentLevel.coerceAtLeast(1)
        return BASE_LEVEL_XP + (safeLv - 1).toLong() * LEVEL_XP_STEP_INCREMENT
    }

    fun totalBondXpForLevel(level: Int): Long {
        val n = (level.coerceIn(1, MAX_PET_LEVEL) - 1).toLong()
        return n * BASE_LEVEL_XP + (n * (n - 1L) / 2L) * LEVEL_XP_STEP_INCREMENT
    }

    fun levelForBondXp(bondXp: Long): Int {
        val safeXp = bondXp.coerceAtLeast(0L)
        var level = 1
        while (level < MAX_PET_LEVEL && safeXp >= totalBondXpForLevel(level + 1)) {
            level += 1
        }
        return level
    }

    fun stageForHatchedLevel(level: Int): PetStage = when {
        level >= ADULT_LEVEL -> PetStage.ADULT
        level >= TEEN_LEVEL -> PetStage.TEEN
        else -> PetStage.ADOLESCENT
    }

    fun stageForHatchedBondXp(bondXp: Long): PetStage =
        stageForHatchedLevel(levelForBondXp(bondXp))

    fun bondLevel(bondXp: Long): Int =
        levelForBondXp(bondXp)

    fun xpIntoCurrentLevel(bondXp: Long): Long {
        val safeXp = bondXp.coerceAtLeast(0L)
        val level = levelForBondXp(safeXp)
        return (safeXp - totalBondXpForLevel(level)).coerceAtLeast(0L)
    }

    fun xpNeededInCurrentLevel(bondXp: Long): Long {
        val level = levelForBondXp(bondXp)
        return if (level >= MAX_PET_LEVEL) 0L else xpRequiredForLevelStep(level)
    }

    fun levelProgressFraction(bondXp: Long): Float {
        val level = levelForBondXp(bondXp)
        if (level >= MAX_PET_LEVEL) return 1f
        val needed = xpRequiredForLevelStep(level).coerceAtLeast(1L)
        return (xpIntoCurrentLevel(bondXp).toFloat() / needed.toFloat()).coerceIn(0f, 1f)
    }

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
        val resolvedTraits = PetTraitCatalog.resolvedTraitKeys(pet)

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
            val newLevel = levelForBondXp(newBondXp)
            val evolvedStage = stageForHatchedLevel(newLevel)
            val hatchedName = if (pet.name == "Mystery Egg" || pet.name.endsWith(" Egg")) {
                defaultHatchedNameForSpecies(pet.species)
            } else {
                pet.name
            }
            return PetStepUpdate(
                updatedPet = pet.copy(
                    name = hatchedName,
                    stage = evolvedStage,
                    level = newLevel,
                    rarity = pet.speciesInfo.rarity,
                    traits = resolvedTraits,
                    hatchStepsRemaining = 0,
                    bondXp = newBondXp,
                ),
                didHatch = true,
                didEvolve = evolvedStage != PetStage.ADOLESCENT,
                bondXpGained = overflowBondXp,
                hatchStepsApplied = remainingBefore,
            )
        }

        val gainedBondXp = (stepDelta.toDouble() * safeBondMult).roundToLong()
        val newBondXp = pet.bondXp + gainedBondXp
        val nextLevel = maxOf(pet.level, levelForBondXp(newBondXp))
        val nextStage = stageForHatchedLevel(nextLevel)
        return PetStepUpdate(
            updatedPet = pet.copy(
                stage = nextStage,
                level = nextLevel,
                rarity = pet.speciesInfo.rarity,
                traits = resolvedTraits,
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
        val isFavorite = pet.isFavoriteTreat(treat.id)
        val favoriteMult = if (isFavorite) FAVORITE_TREAT_MULTIPLIER else 1.0
        val gainedBondXp = (treat.baseBondXp.toDouble() * bondXpMultiplier.coerceAtLeast(1.0) * favoriteMult).roundToLong()
        val newBondXp = pet.bondXp + gainedBondXp
        val nextLevel = maxOf(pet.level, levelForBondXp(newBondXp))
        val nextStage = stageForHatchedLevel(nextLevel)
        return PetFeedResult(
            updatedPet = pet.copy(
                stage = nextStage,
                level = nextLevel,
                rarity = pet.speciesInfo.rarity,
                traits = PetTraitCatalog.resolvedTraitKeys(pet),
                bondXp = newBondXp,
            ),
            bondXpGained = gainedBondXp,
            beastTamingXpGained = treat.beastTamingXp,
            didEvolve = nextStage != pet.stage,
            didLevelUp = nextLevel > pet.level,
            isFavoriteTreat = isFavorite,
        )
    }

    fun feedSunberry(pet: Pet, bondXpMultiplier: Double = 1.0): PetFeedResult =
        feedTreat(pet = pet, treat = PetTreatItem.RawSunberry, bondXpMultiplier = bondXpMultiplier)

    fun canAscend(pet: Pet): Boolean =
        !pet.isAscended && pet.stage == PetStage.ADULT && pet.level >= MAX_PET_LEVEL

    fun ascensionCost(species: PetSpeciesInfo): Map<String, Long> = when (species.rarity) {
        PetRarity.COMMON -> mapOf(
            ArenaRewardItem.StarlightShard.id to 3L,
            ProgressionMaterialItem.Tier3Essence.id to 6L,
        )
        PetRarity.RARE -> mapOf(
            ArenaRewardItem.StarlightShard.id to 5L,
            ProgressionMaterialItem.Tier4Essence.id to 8L,
        )
        PetRarity.MYTHIC -> mapOf(
            ArenaRewardItem.StarlightShard.id to 8L,
            ProgressionMaterialItem.Tier5Essence.id to 10L,
        )
    }

    fun ascend(pet: Pet): Pet {
        require(!pet.isAscended) { "${pet.name} has already Ascended!" }
        require(pet.stage == PetStage.ADULT && pet.level >= MAX_PET_LEVEL) {
            "${pet.name} must reach Adult stage and Max Bond (Lv. $MAX_PET_LEVEL) before Ascending."
        }
        return pet.copy(isAscended = true)
    }

    private fun defaultHatchedNameForSpecies(species: String): String =
        PetSpeciesCatalog.infoFor(species).defaultHatchedName
}

data class PetActiveModifiers(
    val elementMatched: Boolean,
    val isDualElementMatch: Boolean,
    val elementYieldBonusPct: Double,
    val elementBondBonusPct: Double,
    val attackFlatBonus: Int,
    val attackBonusPct: Double,
    val defenseBonusPct: Double,
    val worldBossDamageMultiplier: Double,
    val foragingYieldBonusPct: Double,
    val foragingRareDropBonus: Double,
    val spiritStepsReduction: Int,
    val traitEffects: PetTraitEffects,
) {
    companion object {
        const val SINGLE_ELEMENT_YIELD_BONUS: Double = 0.25
        const val DUAL_ELEMENT_YIELD_BONUS: Double = 0.35
        const val ELEMENT_BOND_XP_BONUS: Double = 0.20

        val NONE = PetActiveModifiers(
            elementMatched = false,
            isDualElementMatch = false,
            elementYieldBonusPct = 0.0,
            elementBondBonusPct = 0.0,
            attackFlatBonus = 0,
            attackBonusPct = 0.0,
            defenseBonusPct = 0.0,
            worldBossDamageMultiplier = 1.0,
            foragingYieldBonusPct = 0.0,
            foragingRareDropBonus = 0.0,
            spiritStepsReduction = 0,
            traitEffects = PetTraitEffects.NONE,
        )

        fun from(pet: Pet?, biome: HexBiome?): PetActiveModifiers {
            if (pet == null || pet.isEgg) return NONE
            val preferred = biome?.preferredElement
            val elementMatched = preferred != null && preferred in pet.speciesInfo.elements
            val isDualMatch = elementMatched && pet.speciesInfo.elements.size > 1
            val elementYieldBonusPct = when {
                isDualMatch -> DUAL_ELEMENT_YIELD_BONUS
                elementMatched -> SINGLE_ELEMENT_YIELD_BONUS
                else -> 0.0
            }
            val elementBondBonusPct = if (elementMatched) ELEMENT_BOND_XP_BONUS else 0.0

            val stats = pet.currentStats
            val traits = PetTraitCatalog.aggregateActiveEffects(pet)

            val attackFlat = (stats.might * 0.5).roundToInt()
            val bossDamageMult = 1.0 + (stats.might * 0.01) + traits.worldBossDamageBonusPct
            val foragingYieldBonus = stats.foraging * 0.01
            val foragingRareBonus = (stats.foraging * 0.0025).coerceAtMost(0.20)
            val spiritStepsRed = (stats.spirit / 8).coerceAtMost(8)

            return PetActiveModifiers(
                elementMatched = elementMatched,
                isDualElementMatch = isDualMatch,
                elementYieldBonusPct = elementYieldBonusPct,
                elementBondBonusPct = elementBondBonusPct,
                attackFlatBonus = attackFlat,
                attackBonusPct = traits.attackBonusPct,
                defenseBonusPct = traits.defenseBonusPct,
                worldBossDamageMultiplier = bossDamageMult,
                foragingYieldBonusPct = foragingYieldBonus,
                foragingRareDropBonus = foragingRareBonus,
                spiritStepsReduction = spiritStepsRed,
                traitEffects = traits,
            )
        }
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
    val beastTamingXpGained: Long,
    val didEvolve: Boolean,
    val didLevelUp: Boolean = false,
    val isFavoriteTreat: Boolean = false,
)
