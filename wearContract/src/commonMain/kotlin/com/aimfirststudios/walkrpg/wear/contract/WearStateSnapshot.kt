package com.aimfirststudios.walkrpg.wear.contract

import kotlinx.serialization.Serializable

/**
 * Compact status snapshot pushed from `:composeApp` to `:wearApp` via `/kinhearth/status`.
 */
@Serializable
data class WearStateSnapshot(
    val todaySteps: Int = 0,
    val stepGoal: Int = DEFAULT_STEP_GOAL,
    val activeHexName: String = "Whispering Woods",
    val partnerPetName: String = "No Partner",
    val partnerPetSpecies: String = "Mosskit",
    val partnerPetStage: String = "Sanctuary",
    val currentStamina: Int = DEFAULT_MAX_STAMINA,
    val maxStamina: Int = DEFAULT_MAX_STAMINA,
    val bountiesReady: Int = currentStamina.coerceAtLeast(0) / STAMINA_PER_BOUNTY,
    val masteryStars: Int = 0,
    val overdriveRemaining: Int = 0,
    val updatedAtEpochMillis: Long = 0L,
) {
    val hasActiveOverdrive: Boolean
        get() = overdriveRemaining > 0

    val clampedMasteryStars: Int
        get() = masteryStars.coerceIn(0, MAX_MASTERY_STARS)

    val masteryStarTrack: String
        get() = "★".repeat(clampedMasteryStars) + "☆".repeat(MAX_MASTERY_STARS - clampedMasteryStars)

    val hexTitleWithStars: String
        get() = "$activeHexName $masteryStarTrack"

    val stepProgressFraction: Float
        get() = if (stepGoal <= 0) 0f else (todaySteps.toFloat() / stepGoal.toFloat()).coerceIn(0f, 1f)

    companion object {
        const val DEFAULT_STEP_GOAL: Int = 6_000
        const val DEFAULT_MAX_STAMINA: Int = 100
        const val STAMINA_PER_BOUNTY: Int = 25
        const val MAX_MASTERY_STARS: Int = 3
    }
}
