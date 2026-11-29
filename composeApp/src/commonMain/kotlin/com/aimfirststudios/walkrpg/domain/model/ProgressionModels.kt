package com.aimfirststudios.walkrpg.domain.model

import com.kinhearth.domain.catalog.AchievementMetric
import com.kinhearth.domain.catalog.AchievementScope
import com.kinhearth.domain.catalog.AchievementTier
import com.kinhearth.domain.catalog.DailyChallengeSlot

data class PlayerOnboardingProgress(
    val playerId: String,
    val currentStepIndex: Int = 1,
    val stepProgress: Long = 0L,
    val completed: Boolean = false,
    val updatedAtEpochMillis: Long = 0L,
)

data class PlayerDailyChallenge(
    val id: String,
    val playerId: String,
    val challengeDate: String,
    val slot: DailyChallengeSlot,
    val challengeKey: String,
    val progress: Long = 0L,
    val target: Long,
    val claimed: Boolean = false,
) {
    val isCompleted: Boolean
        get() = progress >= target

    val progressFraction: Float
        get() = if (target <= 0L) 1f else (progress.toFloat() / target.toFloat()).coerceIn(0f, 1f)
}

data class UnlockedAchievement(
    val id: String,
    val scope: AchievementScope,
    val ownerId: String,
    val achievementKey: String,
    val tier: AchievementTier,
    val unlockedAtEpochMillis: Long = 0L,
)

data class ProgressionCounters(
    val totalStepsWalked: Long = 0L,
    val eggsHatched: Long = 0L,
    val itemsCrafted: Long = 0L,
    val monstersDefeated: Long = 0L,
    val hexesUnlocked: Long = 0L,
    val worldBossesDefeated: Long = 0L,
    val fusionSpeciesDiscovered: Long = 0L,
) {
    fun metricValue(metric: AchievementMetric): Long = when (metric) {
        AchievementMetric.STEPS_WALKED -> totalStepsWalked
        AchievementMetric.EGGS_HATCHED -> eggsHatched
        AchievementMetric.ITEMS_CRAFTED -> itemsCrafted
        AchievementMetric.MONSTERS_DEFEATED -> monstersDefeated
        AchievementMetric.HEXES_UNLOCKED -> hexesUnlocked
        AchievementMetric.WORLD_BOSSES_DEFEATED -> worldBossesDefeated
        AchievementMetric.FUSION_SPECIES_DISCOVERED -> fusionSpeciesDiscovered
    }
}
