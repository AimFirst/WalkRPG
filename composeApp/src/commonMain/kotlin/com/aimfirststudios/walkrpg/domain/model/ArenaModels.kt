package com.aimfirststudios.walkrpg.domain.model

import com.kinhearth.domain.catalog.ApexWardenDefinition
import kotlinx.serialization.Serializable

@Serializable
data class ApexWardenProgress(
    val wardenKey: String,
    val level: Int = 1,
    val currentHp: Int,
    val maxHp: Int,
    val defeatsCount: Int = 0,
) {
    val hpFraction: Float
        get() = if (maxHp <= 0) 0f else (currentHp.toFloat() / maxHp.toFloat()).coerceIn(0f, 1f)
}

@Serializable
data class PlayerArenaProgress(
    val bountyMaxUnlockedLevels: Map<String, Int> = emptyMap(),
    val wardenStates: Map<String, ApexWardenProgress> = emptyMap(),
    val totalBountiesWon: Int = 0,
    val totalWardensDefeated: Int = 0,
) {
    fun maxUnlockedLevelFor(contractId: String): Int =
        (bountyMaxUnlockedLevels[contractId] ?: 1).coerceAtLeast(1)

    fun stateForWarden(definition: ApexWardenDefinition): ApexWardenProgress {
        val existing = wardenStates[definition.wardenKey]
        if (existing != null) {
            val safeLevel = existing.level.coerceAtLeast(1)
            val expectedMaxHp = definition.maxHpAtLevel(safeLevel)
            return existing.copy(
                level = safeLevel,
                maxHp = expectedMaxHp,
                currentHp = existing.currentHp.coerceIn(1, expectedMaxHp),
            )
        }
        val initialMaxHp = definition.maxHpAtLevel(1)
        return ApexWardenProgress(
            wardenKey = definition.wardenKey,
            level = 1,
            currentHp = initialMaxHp,
            maxHp = initialMaxHp,
            defeatsCount = 0,
        )
    }

    fun withBountyVictory(
        contractId: String,
        defeatedLevel: Int,
    ): PlayerArenaProgress {
        val currentMax = maxUnlockedLevelFor(contractId)
        val nextMax = if (defeatedLevel >= currentMax) currentMax + 1 else currentMax
        return copy(
            bountyMaxUnlockedLevels = bountyMaxUnlockedLevels + (contractId to nextMax),
            totalBountiesWon = totalBountiesWon + 1,
        )
    }

    fun withWardenSkirmishResult(
        definition: ApexWardenDefinition,
        remainingHpAfterSkirmish: Int,
    ): PlayerArenaProgress {
        val current = stateForWarden(definition)
        val clampedRemaining = remainingHpAfterSkirmish.coerceAtLeast(0)
        val nextState = if (clampedRemaining <= 0) {
            val nextLevel = current.level + 1
            val respawnMaxHp = definition.maxHpAtLevel(nextLevel)
            ApexWardenProgress(
                wardenKey = definition.wardenKey,
                level = nextLevel,
                currentHp = respawnMaxHp,
                maxHp = respawnMaxHp,
                defeatsCount = current.defeatsCount + 1,
            )
        } else {
            current.copy(currentHp = clampedRemaining)
        }
        return copy(
            wardenStates = wardenStates + (definition.wardenKey to nextState),
            totalWardensDefeated = if (clampedRemaining <= 0) totalWardensDefeated + 1 else totalWardensDefeated,
        )
    }
}
