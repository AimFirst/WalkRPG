package com.aimfirststudios.walkrpg.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class AdventureSource(val label: String) {
    @SerialName("auto_sync")
    AUTO_SYNC("Walking Sync"),

    @SerialName("auto_march")
    AUTO_MARCH("Couch Auto-March"),

    @SerialName("debug")
    DEBUG("Desk Simulation"),
}

@Serializable
data class LootStack(
    val itemKey: String,
    val displayName: String,
    val quantity: Int,
    val spriteKey: String,
)

@Serializable
data class SkillProgressDelta(
    val skillKey: String,
    val displayName: String,
    val xpGained: Int,
    val levelBefore: Int,
    val levelAfter: Int,
    val progressFractionBefore: Float = 0f,
    val progressFractionAfter: Float,
) {
    val leveledUp: Boolean
        get() = levelAfter > levelBefore
}

@Serializable
data class HatchedPetSummary(
    val petId: String = "",
    val petName: String,
    val speciesKey: String,
    val speciesDisplayName: String,
    val spriteKey: String,
    val fromIncubator: Boolean = false,
)

@Serializable
data class AdventureSummary(
    val summaryId: String,
    val source: AdventureSource = AdventureSource.AUTO_SYNC,
    val hexQ: Int = 1,
    val hexR: Int = 0,
    val hexName: String,
    val stepsWalked: Int,
    val overdriveStepsUsed: Int = 0,
    val actionsResolved: Int = 0,
    val xpGained: Long = 0L,
    val leveledUpTo: Int? = null,
    val monstersDefeated: Int = 0,
    val hexMasteryBefore: Float = 0f,
    val hexMasteryAfter: Float = 0f,
    val newMasteryStars: Int = 0,
    val hexMasteryStarsAfter: Int = 0,
    val itemsGathered: List<LootStack> = emptyList(),
    val skillGains: List<SkillProgressDelta> = emptyList(),
    val petName: String? = null,
    val petSpriteKey: String? = null,
    val petXpGained: Int = 0,
    val petLevelBefore: Int? = null,
    val petLevelAfter: Int? = null,
    val petProgressFractionBefore: Float = 0f,
    val petProgressFractionAfter: Float = 0f,
    val hatchedPets: List<HatchedPetSummary> = emptyList(),
    val bonusEggSpecies: String? = null,
    val bonusEggSpeciesKey: String? = null,
    val worldBossDamage: Int = 0,
    val worldBossName: String? = null,
    val worldBossKey: String? = null,
    val worldBossDefeated: Boolean = false,
    val createdAtEpochMillis: Long = 0L,
)

object AdventureSummaryAggregator {
    fun aggregateLootStacks(stacks: List<LootStack>): List<LootStack> {
        if (stacks.isEmpty()) return emptyList()
        val combined = linkedMapOf<String, LootStack>()
        for (stack in stacks) {
            if (stack.quantity <= 0) continue
            val existing = combined[stack.itemKey]
            combined[stack.itemKey] = if (existing == null) {
                stack
            } else {
                existing.copy(quantity = existing.quantity + stack.quantity)
            }
        }
        return combined.values
            .filter { it.quantity > 0 }
            .sortedWith(compareByDescending<LootStack> { it.quantity }.thenBy { it.itemKey })
    }

    fun aggregateSkillDeltas(
        existing: List<SkillProgressDelta>,
        incoming: List<SkillProgressDelta>,
    ): List<SkillProgressDelta> {
        val combined = linkedMapOf<String, SkillProgressDelta>()
        for (delta in existing) {
            if (delta.xpGained <= 0) continue
            val prev = combined[delta.skillKey]
            combined[delta.skillKey] = if (prev == null) {
                delta
            } else {
                prev.copy(
                    xpGained = prev.xpGained + delta.xpGained,
                    levelAfter = delta.levelAfter,
                    progressFractionAfter = delta.progressFractionAfter,
                )
            }
        }
        for (delta in incoming) {
            if (delta.xpGained <= 0) continue
            val prev = combined[delta.skillKey]
            combined[delta.skillKey] = if (prev == null) {
                delta
            } else {
                prev.copy(
                    xpGained = prev.xpGained + delta.xpGained,
                    levelAfter = delta.levelAfter,
                    progressFractionAfter = delta.progressFractionAfter,
                )
            }
        }
        return combined.values
            .filter { it.xpGained > 0 }
            .sortedWith(
                compareByDescending<SkillProgressDelta> { it.leveledUp }
                    .thenByDescending { it.xpGained }
                    .thenBy { it.skillKey }
            )
    }

    fun merge(
        existing: AdventureSummary?,
        next: AdventureSummary,
    ): AdventureSummary {
        if (existing == null) {
            return next.copy(
                itemsGathered = aggregateLootStacks(next.itemsGathered),
                skillGains = aggregateSkillDeltas(emptyList(), next.skillGains),
            )
        }

        val mergedItems = aggregateLootStacks(existing.itemsGathered + next.itemsGathered)
        val mergedSkills = aggregateSkillDeltas(existing.skillGains, next.skillGains)
        val mergedHatched = (existing.hatchedPets + next.hatchedPets)
            .distinctBy { it.petId.ifBlank { "${it.speciesKey}_${it.petName}" } }

        val mergedPetXp = existing.petXpGained + next.petXpGained
        val mergedPetLevelBefore = existing.petLevelBefore ?: next.petLevelBefore
        val mergedPetLevelAfter = next.petLevelAfter ?: existing.petLevelAfter
        val mergedPetProgressBefore = if (existing.petXpGained > 0 || existing.petLevelBefore != null) {
            existing.petProgressFractionBefore
        } else {
            next.petProgressFractionBefore
        }
        val mergedPetProgressAfter = if (next.petXpGained > 0 || next.petLevelAfter != null) {
            next.petProgressFractionAfter
        } else {
            existing.petProgressFractionAfter
        }

        return next.copy(
            stepsWalked = existing.stepsWalked + next.stepsWalked,
            overdriveStepsUsed = existing.overdriveStepsUsed + next.overdriveStepsUsed,
            actionsResolved = existing.actionsResolved + next.actionsResolved,
            xpGained = existing.xpGained + next.xpGained,
            leveledUpTo = next.leveledUpTo ?: existing.leveledUpTo,
            monstersDefeated = existing.monstersDefeated + next.monstersDefeated,
            hexMasteryBefore = existing.hexMasteryBefore,
            hexMasteryAfter = maxOf(existing.hexMasteryAfter, next.hexMasteryAfter),
            newMasteryStars = existing.newMasteryStars + next.newMasteryStars,
            hexMasteryStarsAfter = maxOf(existing.hexMasteryStarsAfter, next.hexMasteryStarsAfter),
            itemsGathered = mergedItems,
            skillGains = mergedSkills,
            petName = next.petName ?: existing.petName,
            petSpriteKey = next.petSpriteKey ?: existing.petSpriteKey,
            petXpGained = mergedPetXp,
            petLevelBefore = mergedPetLevelBefore,
            petLevelAfter = mergedPetLevelAfter,
            petProgressFractionBefore = mergedPetProgressBefore,
            petProgressFractionAfter = mergedPetProgressAfter,
            hatchedPets = mergedHatched,
            bonusEggSpecies = next.bonusEggSpecies ?: existing.bonusEggSpecies,
            bonusEggSpeciesKey = next.bonusEggSpeciesKey ?: existing.bonusEggSpeciesKey,
            worldBossDamage = existing.worldBossDamage + next.worldBossDamage,
            worldBossName = next.worldBossName ?: existing.worldBossName,
            worldBossKey = next.worldBossKey ?: existing.worldBossKey,
            worldBossDefeated = existing.worldBossDefeated || next.worldBossDefeated,
        )
    }
}

enum class AutoMarchOption(
    val durationMinutes: Int,
    val staminaCost: Int,
    val label: String,
) {
    SHORT_15M(
        durationMinutes = 15,
        staminaCost = 40,
        label = "15m Auto-March",
    ),
    LONG_30M(
        durationMinutes = 30,
        staminaCost = 80,
        label = "30m Auto-March",
    ),
}
