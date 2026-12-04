package com.aimfirststudios.walkrpg.domain.engine

import kotlin.math.ceil

data class StaminaSnapshot(
    val currentStamina: Int,
    val maxStamina: Int,
    val bountiesReady: Int,
    val secondsUntilNextPoint: Long?,
    val regenMultiplier: Double,
    val effectiveUpdatedAtEpochMillis: Long,
    val stepRemainder: Int = 0,
)

data class StaminaUpdateResult(
    val staminaBefore: Int,
    val staminaAfter: Int,
    val maxStamina: Int,
    val timeRegenGained: Int,
    val stepRechargeGained: Int,
    val updatedAtEpochMillis: Long,
    val nextStepRemainder: Int,
) {
    val bountiesReadyAfter: Int
        get() = StaminaCalculator.bountiesReadyFor(staminaAfter)
}

/**
 * Deterministic Campfire Stamina engine featuring dual regeneration:
 * - Passive time regen: +1 Stamina every 6 minutes (10/hr) scaled by Cozy Bed level.
 * - Real-world step recharge: +1 Stamina per 75 steps synced (+25 per 1,875 steps).
 */
object StaminaCalculator {
    const val BASE_MAX_STAMINA: Int = 100
    const val STAMINA_PER_COZY_BED_LEVEL: Int = 25
    const val COZY_BED_REGEN_BONUS_PER_LEVEL: Double = 0.10
    const val BASE_REGEN_SECONDS_PER_POINT: Long = 360L
    const val STEPS_PER_STAMINA: Long = 75L
    const val SKIRMISH_STAMINA_COST: Int = 25
    const val TRAILBLAZERS_STEW_RESTORE: Int = 50

    fun maxStaminaForCozyBed(
        cozyBedLevel: Int,
        bonusMaxStamina: Int = 0,
    ): Int {
        val safeLevel = cozyBedLevel.coerceIn(1, 5)
        return BASE_MAX_STAMINA + (safeLevel - 1) * STAMINA_PER_COZY_BED_LEVEL + bonusMaxStamina.coerceAtLeast(0)
    }

    fun regenMultiplierForCozyBed(cozyBedLevel: Int): Double {
        val safeLevel = cozyBedLevel.coerceIn(1, 5)
        return 1.0 + (safeLevel - 1) * COZY_BED_REGEN_BONUS_PER_LEVEL
    }

    fun bountiesReadyFor(currentStamina: Int): Int =
        currentStamina.coerceAtLeast(0) / SKIRMISH_STAMINA_COST

    fun computeCurrentStamina(
        storedStamina: Int,
        staminaUpdatedAtEpochMillis: Long,
        nowEpochMillis: Long,
        cozyBedLevel: Int = 1,
        stepRemainder: Int = 0,
        bonusMaxStamina: Int = 0,
    ): StaminaSnapshot {
        val maxStamina = maxStaminaForCozyBed(cozyBedLevel, bonusMaxStamina)
        val regenMult = regenMultiplierForCozyBed(cozyBedLevel)
        val baseStored = storedStamina.coerceIn(0, maxStamina)
        val safeRemainder = stepRemainder.coerceIn(0, (STEPS_PER_STAMINA - 1L).toInt())

        if (baseStored >= maxStamina) {
            return StaminaSnapshot(
                currentStamina = maxStamina,
                maxStamina = maxStamina,
                bountiesReady = bountiesReadyFor(maxStamina),
                secondsUntilNextPoint = null,
                regenMultiplier = regenMult,
                effectiveUpdatedAtEpochMillis = maxOf(staminaUpdatedAtEpochMillis, nowEpochMillis),
                stepRemainder = 0,
            )
        }

        val elapsedMillis = (nowEpochMillis - staminaUpdatedAtEpochMillis).coerceAtLeast(0L)
        val safeLevel = cozyBedLevel.coerceIn(1, 5)
        val regenPercent = 100L + (safeLevel - 1) * 10L
        val baseIntervalMillis = BASE_REGEN_SECONDS_PER_POINT * 1_000L
        val denominatorScaled = baseIntervalMillis * 100L
        val regeneratedPoints = ((elapsedMillis * regenPercent) / denominatorScaled)
            .coerceAtMost(maxStamina.toLong())
            .toInt()
        val current = (baseStored + regeneratedPoints).coerceAtMost(maxStamina)

        val effectiveUpdatedAt = if (current >= maxStamina) {
            maxOf(staminaUpdatedAtEpochMillis, nowEpochMillis)
        } else {
            val consumedMillis = (regeneratedPoints.toLong() * denominatorScaled) / regenPercent
            staminaUpdatedAtEpochMillis + consumedMillis
        }

        val secondsUntilNext = if (current >= maxStamina) {
            null
        } else {
            val nextThresholdScaled = (regeneratedPoints.toLong() + 1L) * denominatorScaled
            val remainingScaled = (nextThresholdScaled - elapsedMillis * regenPercent).coerceAtLeast(0L)
            val remainingMillis = ceil(remainingScaled.toDouble() / regenPercent.toDouble())
            ceil(remainingMillis / 1_000.0).toLong().coerceAtLeast(1L)
        }

        return StaminaSnapshot(
            currentStamina = current,
            maxStamina = maxStamina,
            bountiesReady = bountiesReadyFor(current),
            secondsUntilNextPoint = secondsUntilNext,
            regenMultiplier = regenMult,
            effectiveUpdatedAtEpochMillis = effectiveUpdatedAt,
            stepRemainder = safeRemainder,
        )
    }

    fun applyStepSync(
        storedStamina: Int,
        staminaUpdatedAtEpochMillis: Long,
        nowEpochMillis: Long,
        stepsSynced: Long,
        cozyBedLevel: Int = 1,
        stepRemainder: Int = 0,
        bonusMaxStamina: Int = 0,
    ): StaminaUpdateResult {
        val snap = computeCurrentStamina(
            storedStamina = storedStamina,
            staminaUpdatedAtEpochMillis = staminaUpdatedAtEpochMillis,
            nowEpochMillis = nowEpochMillis,
            cozyBedLevel = cozyBedLevel,
            stepRemainder = stepRemainder,
            bonusMaxStamina = bonusMaxStamina,
        )
        val baseStored = storedStamina.coerceIn(0, snap.maxStamina)
        val timeGained = (snap.currentStamina - baseStored).coerceAtLeast(0)

        val safeSteps = stepsSynced.coerceAtLeast(0L)
        val totalStepBank = snap.stepRemainder.toLong() + safeSteps
        val rawStepStamina = (totalStepBank / STEPS_PER_STAMINA).toInt()
        val finalStamina = (snap.currentStamina + rawStepStamina).coerceAtMost(snap.maxStamina)
        val stepGained = (finalStamina - snap.currentStamina).coerceAtLeast(0)
        val nextRemainder = if (finalStamina >= snap.maxStamina) {
            0
        } else {
            (totalStepBank % STEPS_PER_STAMINA).toInt()
        }
        val updatedAt = if (finalStamina >= snap.maxStamina) {
            maxOf(snap.effectiveUpdatedAtEpochMillis, nowEpochMillis)
        } else {
            snap.effectiveUpdatedAtEpochMillis
        }

        return StaminaUpdateResult(
            staminaBefore = baseStored,
            staminaAfter = finalStamina,
            maxStamina = snap.maxStamina,
            timeRegenGained = timeGained,
            stepRechargeGained = stepGained,
            updatedAtEpochMillis = updatedAt,
            nextStepRemainder = nextRemainder,
        )
    }

    fun spendForSkirmish(
        storedStamina: Int,
        staminaUpdatedAtEpochMillis: Long,
        nowEpochMillis: Long,
        cost: Int = SKIRMISH_STAMINA_COST,
        cozyBedLevel: Int = 1,
        stepRemainder: Int = 0,
        bonusMaxStamina: Int = 0,
    ): StaminaUpdateResult {
        require(cost > 0) { "Skirmish stamina cost must be positive." }
        val snap = computeCurrentStamina(
            storedStamina = storedStamina,
            staminaUpdatedAtEpochMillis = staminaUpdatedAtEpochMillis,
            nowEpochMillis = nowEpochMillis,
            cozyBedLevel = cozyBedLevel,
            stepRemainder = stepRemainder,
            bonusMaxStamina = bonusMaxStamina,
        )
        require(snap.currentStamina >= cost) {
            "Insufficient Campfire Stamina (${snap.currentStamina} / $cost required)."
        }

        val baseStored = storedStamina.coerceIn(0, snap.maxStamina)
        val timeGained = (snap.currentStamina - baseStored).coerceAtLeast(0)
        val after = (snap.currentStamina - cost).coerceAtLeast(0)
        val updatedAt = if (snap.currentStamina >= snap.maxStamina) {
            maxOf(snap.effectiveUpdatedAtEpochMillis, nowEpochMillis)
        } else {
            snap.effectiveUpdatedAtEpochMillis
        }

        return StaminaUpdateResult(
            staminaBefore = baseStored,
            staminaAfter = after,
            maxStamina = snap.maxStamina,
            timeRegenGained = timeGained,
            stepRechargeGained = 0,
            updatedAtEpochMillis = updatedAt,
            nextStepRemainder = snap.stepRemainder,
        )
    }

    fun restoreFromStew(
        storedStamina: Int,
        staminaUpdatedAtEpochMillis: Long,
        nowEpochMillis: Long,
        restoreAmount: Int = TRAILBLAZERS_STEW_RESTORE,
        cozyBedLevel: Int = 1,
        stepRemainder: Int = 0,
        bonusMaxStamina: Int = 0,
    ): StaminaUpdateResult {
        require(restoreAmount > 0) { "Restore amount must be positive." }
        val snap = computeCurrentStamina(
            storedStamina = storedStamina,
            staminaUpdatedAtEpochMillis = staminaUpdatedAtEpochMillis,
            nowEpochMillis = nowEpochMillis,
            cozyBedLevel = cozyBedLevel,
            stepRemainder = stepRemainder,
            bonusMaxStamina = bonusMaxStamina,
        )
        val baseStored = storedStamina.coerceIn(0, snap.maxStamina)
        val timeGained = (snap.currentStamina - baseStored).coerceAtLeast(0)
        val restored = (snap.currentStamina + restoreAmount).coerceAtMost(snap.maxStamina)
        val updatedAt = if (restored >= snap.maxStamina) {
            maxOf(snap.effectiveUpdatedAtEpochMillis, nowEpochMillis)
        } else {
            snap.effectiveUpdatedAtEpochMillis
        }

        return StaminaUpdateResult(
            staminaBefore = baseStored,
            staminaAfter = restored,
            maxStamina = snap.maxStamina,
            timeRegenGained = timeGained,
            stepRechargeGained = 0,
            updatedAtEpochMillis = updatedAt,
            nextStepRemainder = snap.stepRemainder,
        )
    }
}
