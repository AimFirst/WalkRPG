package com.kinhearth.domain.catalog

import com.aimfirststudios.walkrpg.domain.engine.HexMasteryRules
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.PlayerLoadout
import com.aimfirststudios.walkrpg.domain.model.TribeFusionCodexEntry
import com.aimfirststudios.walkrpg.domain.model.TribePetWithCustody

enum class CollectionCategory(
    val key: String,
    val displayName: String,
    val icon: String,
    val totalTarget: Int,
) {
    HEX_MASTERY(
        key = "hex_mastery",
        displayName = "Hex Mastery (T1–T5)",
        icon = "🗺️",
        totalTarget = 5,
    ),
    ARMORY_SETS(
        key = "armory_sets",
        displayName = "Armory Sets (T1–T5)",
        icon = "🛡️",
        totalTarget = 5,
    ),
    STANDARD_PETS(
        key = "standard_pets",
        displayName = "Standard Pets",
        icon = "🐾",
        totalTarget = 30,
    ),
    ASCENDED_PETS(
        key = "ascended_pets",
        displayName = "Ascended Pets",
        icon = "👑",
        totalTarget = 30,
    );
}

data class CollectionLogBonuses(
    val mightBonusPct: Double = 0.0,
    val foragingFlatBonus: Int = 0,
    val spiritFlatBonus: Int = 0,
    val petBondXpBonusPct: Double = 0.0,
    val resourceYieldBonusPct: Double = 0.0,
    val critRareDropBonusPct: Double = 0.0,
    val stepsPerActionReduction: Int = 0,
    val maxStaminaFlatBonus: Int = 0,
    val activeMilestones: List<Pair<CollectionCategory, CollectionPerkMilestone>> = emptyList(),
) {
    operator fun plus(other: CollectionLogBonuses): CollectionLogBonuses = CollectionLogBonuses(
        mightBonusPct = mightBonusPct + other.mightBonusPct,
        foragingFlatBonus = foragingFlatBonus + other.foragingFlatBonus,
        spiritFlatBonus = spiritFlatBonus + other.spiritFlatBonus,
        petBondXpBonusPct = petBondXpBonusPct + other.petBondXpBonusPct,
        resourceYieldBonusPct = resourceYieldBonusPct + other.resourceYieldBonusPct,
        critRareDropBonusPct = critRareDropBonusPct + other.critRareDropBonusPct,
        stepsPerActionReduction = stepsPerActionReduction + other.stepsPerActionReduction,
        maxStaminaFlatBonus = maxStaminaFlatBonus + other.maxStaminaFlatBonus,
        activeMilestones = activeMilestones + other.activeMilestones,
    )

    companion object {
        val NONE = CollectionLogBonuses()
    }
}

data class CollectionPerkMilestone(
    val requiredCount: Int,
    val label: String,
    val bonuses: CollectionLogBonuses,
)

data class CollectionCategoryProgress(
    val category: CollectionCategory,
    val completedCount: Int,
    val targetCount: Int,
    val milestones: List<CollectionPerkMilestone>,
    val activeMilestone: CollectionPerkMilestone?,
    val nextMilestone: CollectionPerkMilestone?,
) {
    val progressFraction: Float
        get() = if (targetCount <= 0) 1f else (completedCount.toFloat() / targetCount.toFloat()).coerceIn(0f, 1f)
}

data class ArmoryTierStatus(
    val tier: Int,
    val itemsInTier: List<EquipmentItem>,
    val ownedItemIds: Set<String>,
    val coveredSlots: Set<EquipmentSlot>,
) {
    val isSetComplete: Boolean
        get() = coveredSlots.containsAll(EquipmentSlot.entries)
}

data class CollectionLogSnapshot(
    val hexMastery: CollectionCategoryProgress,
    val armorySets: CollectionCategoryProgress,
    val standardPets: CollectionCategoryProgress,
    val ascendedPets: CollectionCategoryProgress,
    val masteredHexTiers: Set<Int>,
    val armoryTierStatuses: List<ArmoryTierStatus>,
    val discoveredStandardSpeciesKeys: Set<String>,
    val discoveredAscendedSpeciesKeys: Set<String>,
    val totalBonuses: CollectionLogBonuses,
) {
    val allCategories: List<CollectionCategoryProgress> = listOf(
        hexMastery,
        armorySets,
        standardPets,
        ascendedPets,
    )

    val totalEntriesCompleted: Int
        get() = allCategories.sumOf { it.completedCount }

    val totalEntriesTarget: Int
        get() = allCategories.sumOf { it.targetCount }

    val overallFraction: Float
        get() = if (totalEntriesTarget <= 0) 1f else (totalEntriesCompleted.toFloat() / totalEntriesTarget.toFloat()).coerceIn(0f, 1f)
}

object CollectionLogCatalog {
    private val hexMasteryMilestones: List<CollectionPerkMilestone> = listOf(
        CollectionPerkMilestone(
            requiredCount = 2,
            label = "+3% Resource Yield",
            bonuses = CollectionLogBonuses(resourceYieldBonusPct = 0.03),
        ),
        CollectionPerkMilestone(
            requiredCount = 4,
            label = "+5% Resource Yield, +5 Max Stamina",
            bonuses = CollectionLogBonuses(resourceYieldBonusPct = 0.05, maxStaminaFlatBonus = 5),
        ),
        CollectionPerkMilestone(
            requiredCount = 5,
            label = "+10% Resource Yield, +15 Max Stamina, -2 Steps/Act",
            bonuses = CollectionLogBonuses(
                resourceYieldBonusPct = 0.10,
                maxStaminaFlatBonus = 15,
                stepsPerActionReduction = 2,
            ),
        ),
    )

    private val armorySetMilestones: List<CollectionPerkMilestone> = listOf(
        CollectionPerkMilestone(
            requiredCount = 2,
            label = "+4% Might",
            bonuses = CollectionLogBonuses(mightBonusPct = 0.04),
        ),
        CollectionPerkMilestone(
            requiredCount = 4,
            label = "+8% Might, +10 Spirit",
            bonuses = CollectionLogBonuses(mightBonusPct = 0.08, spiritFlatBonus = 10),
        ),
        CollectionPerkMilestone(
            requiredCount = 5,
            label = "+12% Might, +15 Spirit, +5% Crit/Rare",
            bonuses = CollectionLogBonuses(
                mightBonusPct = 0.12,
                spiritFlatBonus = 15,
                critRareDropBonusPct = 0.05,
            ),
        ),
    )

    private val standardPetsMilestones: List<CollectionPerkMilestone> = listOf(
        CollectionPerkMilestone(
            requiredCount = 5,
            label = "+5% Pet Bond Rate",
            bonuses = CollectionLogBonuses(petBondXpBonusPct = 0.05),
        ),
        CollectionPerkMilestone(
            requiredCount = 15,
            label = "+10% Pet Bond Rate, +5 Foraging",
            bonuses = CollectionLogBonuses(petBondXpBonusPct = 0.10, foragingFlatBonus = 5),
        ),
        CollectionPerkMilestone(
            requiredCount = 30,
            label = "+18% Pet Bond Rate, +12 Foraging, +5% Resource Yield",
            bonuses = CollectionLogBonuses(
                petBondXpBonusPct = 0.18,
                foragingFlatBonus = 12,
                resourceYieldBonusPct = 0.05,
            ),
        ),
    )

    private val ascendedPetsMilestones: List<CollectionPerkMilestone> = listOf(
        CollectionPerkMilestone(
            requiredCount = 5,
            label = "+5% Might, +5% Pet Bond Rate",
            bonuses = CollectionLogBonuses(mightBonusPct = 0.05, petBondXpBonusPct = 0.05),
        ),
        CollectionPerkMilestone(
            requiredCount = 15,
            label = "+10% Might, +10% Pet Bond Rate, +10 Max Stamina",
            bonuses = CollectionLogBonuses(
                mightBonusPct = 0.10,
                petBondXpBonusPct = 0.10,
                maxStaminaFlatBonus = 10,
            ),
        ),
        CollectionPerkMilestone(
            requiredCount = 30,
            label = "+15% Might, +15% Pet Bond Rate, +20 Max Stamina, +15 Spirit",
            bonuses = CollectionLogBonuses(
                mightBonusPct = 0.15,
                petBondXpBonusPct = 0.15,
                maxStaminaFlatBonus = 20,
                spiritFlatBonus = 15,
            ),
        ),
    )

    fun evaluate(
        exploredHexes: List<ExploredHex> = emptyList(),
        personalInventory: InventoryMap = InventoryMap(),
        playerLoadout: PlayerLoadout = PlayerLoadout.empty(),
        tribePets: List<TribePetWithCustody> = emptyList(),
        fusionCodex: List<TribeFusionCodexEntry> = emptyList(),
    ): CollectionLogSnapshot {
        val masteredHexTiers = exploredHexes
            .filter { !it.isCitadel && it.tier in 1..5 && it.effectiveMasteryStars >= HexMasteryRules.MAX_STARS }
            .map { it.tier }
            .toSet()

        val ownedGearIds = buildSet {
            EquipmentCatalog.all.forEach { gear ->
                if (personalInventory.quantityOf(gear.id) > 0L) add(gear.id)
            }
            EquipmentSlot.entries.forEach { slot ->
                playerLoadout.itemIn(slot)?.let { add(it.id) }
            }
        }

        val armoryStatuses = (1..5).map { tier ->
            val tierGear = EquipmentCatalog.all.filter { it.tier == tier }
            val ownedInTier = tierGear.filter { it.id in ownedGearIds }.map { it.id }.toSet()
            val coveredSlots = tierGear.filter { it.id in ownedGearIds }.map { it.slot }.toSet()
            ArmoryTierStatus(
                tier = tier,
                itemsInTier = tierGear,
                ownedItemIds = ownedInTier,
                coveredSlots = coveredSlots,
            )
        }
        val completedArmoryTiers = armoryStatuses.count { it.isSetComplete }

        val discoveredStandard = buildSet {
            fusionCodex.forEach { entry ->
                add(PetSpeciesCatalog.infoFor(entry.resultSpecies).speciesKey)
            }
            tribePets.filter { !it.pet.isEgg }.forEach { entry ->
                add(entry.pet.speciesInfo.speciesKey)
            }
        }

        val discoveredAscended = buildSet {
            fusionCodex.filter { it.ascendedDiscovered }.forEach { entry ->
                add(PetSpeciesCatalog.infoFor(entry.resultSpecies).speciesKey)
            }
            tribePets.filter { !it.pet.isEgg && it.pet.isAscended }.forEach { entry ->
                add(entry.pet.speciesInfo.speciesKey)
            }
        }

        val hexProgress = buildCategoryProgress(
            category = CollectionCategory.HEX_MASTERY,
            completedCount = masteredHexTiers.size.coerceIn(0, 5),
            milestones = hexMasteryMilestones,
        )
        val armoryProgress = buildCategoryProgress(
            category = CollectionCategory.ARMORY_SETS,
            completedCount = completedArmoryTiers.coerceIn(0, 5),
            milestones = armorySetMilestones,
        )
        val standardProgress = buildCategoryProgress(
            category = CollectionCategory.STANDARD_PETS,
            completedCount = discoveredStandard.size.coerceIn(0, PetSpeciesCatalog.allSpecies.size),
            milestones = standardPetsMilestones,
        )
        val ascendedProgress = buildCategoryProgress(
            category = CollectionCategory.ASCENDED_PETS,
            completedCount = discoveredAscended.size.coerceIn(0, PetSpeciesCatalog.allSpecies.size),
            milestones = ascendedPetsMilestones,
        )

        val totalBonuses = listOf(hexProgress, armoryProgress, standardProgress, ascendedProgress)
            .fold(CollectionLogBonuses.NONE) { acc, progress ->
                val active = progress.activeMilestone
                if (active != null) {
                    acc + active.bonuses.copy(
                        activeMilestones = listOf(progress.category to active)
                    )
                } else {
                    acc
                }
            }

        return CollectionLogSnapshot(
            hexMastery = hexProgress,
            armorySets = armoryProgress,
            standardPets = standardProgress,
            ascendedPets = ascendedProgress,
            masteredHexTiers = masteredHexTiers,
            armoryTierStatuses = armoryStatuses,
            discoveredStandardSpeciesKeys = discoveredStandard,
            discoveredAscendedSpeciesKeys = discoveredAscended,
            totalBonuses = totalBonuses,
        )
    }

    private fun buildCategoryProgress(
        category: CollectionCategory,
        completedCount: Int,
        milestones: List<CollectionPerkMilestone>,
    ): CollectionCategoryProgress {
        val active = milestones.lastOrNull { completedCount >= it.requiredCount }
        val next = milestones.firstOrNull { completedCount < it.requiredCount }
        return CollectionCategoryProgress(
            category = category,
            completedCount = completedCount,
            targetCount = category.totalTarget,
            milestones = milestones,
            activeMilestone = active,
            nextMilestone = next,
        )
    }
}
