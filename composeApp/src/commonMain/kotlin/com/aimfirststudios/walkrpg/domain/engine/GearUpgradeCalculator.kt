package com.aimfirststudios.walkrpg.domain.engine

import com.aimfirststudios.walkrpg.domain.model.GearSlot
import com.aimfirststudios.walkrpg.domain.model.GearUpgradeCost
import com.aimfirststudios.walkrpg.domain.model.ItemKey

object GearUpgradeCalculator {

    fun bootsUpgradeCost(currentTier: Int): GearUpgradeCost {
        val safeTier = currentTier.coerceAtLeast(1)
        val nextTier = safeTier + 1
        val currentSteps = StepResolver.stepsPerAction(safeTier)
        val nextSteps = StepResolver.stepsPerAction(nextTier)
        return GearUpgradeCost(
            slot = GearSlot.BOOTS,
            fromTier = safeTier,
            toTier = nextTier,
            costs = mapOf(
                ItemKey.OAK_WOOD to 10L * safeTier,
                ItemKey.RIVER_STONE to 6L * safeTier,
            ),
            effectSummary = "$currentSteps -> $nextSteps steps per action",
        )
    }

    fun weaponUpgradeCost(currentTier: Int): GearUpgradeCost {
        val safeTier = currentTier.coerceAtLeast(1)
        val nextTier = safeTier + 1
        val currentXp = StepResolver.xpPerAction(safeTier)
        val nextXp = StepResolver.xpPerAction(nextTier)
        return GearUpgradeCost(
            slot = GearSlot.WEAPON,
            fromTier = safeTier,
            toTier = nextTier,
            costs = mapOf(
                ItemKey.OAK_WOOD to 6L * safeTier,
                ItemKey.RIVER_STONE to 10L * safeTier,
            ),
            effectSummary = "$currentXp -> $nextXp XP/action + stronger harvest crits",
        )
    }
}
