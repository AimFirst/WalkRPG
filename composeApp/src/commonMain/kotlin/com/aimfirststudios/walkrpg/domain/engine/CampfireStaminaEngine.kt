package com.aimfirststudios.walkrpg.domain.engine

import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PlayerLoadout
import com.kinhearth.domain.catalog.EquipmentSlot
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

data class CampfireStaminaSnapshot(
    val currentStamina: Int,
    val maxStamina: Int,
    val secondsUntilNextPoint: Long?,
    val regenMultiplier: Double,
)

data class AutoMarchStepBatch(
    val virtualSteps: Long,
    val effectiveWindowEndMillis: Long,
    val isCompleted: Boolean,
    val remainingMillis: Long,
)

/**
 * Deterministic Campfire Stamina regeneration & Couch-Mode Auto-March virtual step engine.
 */
object CampfireStaminaEngine {
    const val BASE_MAX_STAMINA: Int = 100
    const val STAMINA_PER_COZY_BED_LEVEL: Int = 25
    const val COZY_BED_REGEN_BONUS_PER_LEVEL: Double = 0.10
    const val BASE_REGEN_SECONDS_PER_POINT: Long = 360L
    const val BASE_VIRTUAL_STEPS_PER_MINUTE: Double = 60.0
    const val MAX_AUTO_MARCH_DURATION_MILLIS: Long = 30L * 60_000L
    const val TRAILBLAZERS_STEW_RESTORE: Int = 50

    fun maxStaminaForCozyBed(cozyBedLevel: Int): Int {
        val safeLevel = cozyBedLevel.coerceIn(1, 5)
        return BASE_MAX_STAMINA + (safeLevel - 1) * STAMINA_PER_COZY_BED_LEVEL
    }

    fun regenMultiplierForCozyBed(cozyBedLevel: Int): Double {
        val safeLevel = cozyBedLevel.coerceIn(1, 5)
        return 1.0 + (safeLevel - 1) * COZY_BED_REGEN_BONUS_PER_LEVEL
    }

    fun computeCurrentStamina(
        storedStamina: Int,
        staminaUpdatedAtEpochMillis: Long,
        nowEpochMillis: Long,
        cozyBedLevel: Int = 1,
    ): CampfireStaminaSnapshot {
        val maxStamina = maxStaminaForCozyBed(cozyBedLevel)
        val regenMult = regenMultiplierForCozyBed(cozyBedLevel)
        val baseStored = storedStamina.coerceIn(0, maxStamina)

        if (baseStored >= maxStamina) {
            return CampfireStaminaSnapshot(
                currentStamina = maxStamina,
                maxStamina = maxStamina,
                secondsUntilNextPoint = null,
                regenMultiplier = regenMult,
            )
        }

        val elapsedMillis = (nowEpochMillis - staminaUpdatedAtEpochMillis).coerceAtLeast(0L)
        val baseIntervalMillis = BASE_REGEN_SECONDS_PER_POINT * 1_000.0
        val regeneratedPoints = floor((elapsedMillis.toDouble() * regenMult) / baseIntervalMillis).toInt()
        val current = (baseStored + regeneratedPoints).coerceAtMost(maxStamina)

        val secondsUntilNext = if (current >= maxStamina) {
            null
        } else {
            val exactMillisPerPoint = baseIntervalMillis / regenMult
            val nextPointAtMillis = (regeneratedPoints + 1).toDouble() * exactMillisPerPoint
            val remainingMillis = (nextPointAtMillis - elapsedMillis.toDouble()).coerceAtLeast(0.0)
            ceil(remainingMillis / 1_000.0).toLong().coerceAtLeast(1L)
        }

        return CampfireStaminaSnapshot(
            currentStamina = current,
            maxStamina = maxStamina,
            secondsUntilNextPoint = secondsUntilNext,
            regenMultiplier = regenMult,
        )
    }

    fun virtualStepsPerMinute(
        loadout: PlayerLoadout = PlayerLoadout.empty(),
        activePartnerPet: Pet? = null,
    ): Int {
        val bootsReduction = loadout.itemIn(EquipmentSlot.BOOTS)?.stats?.stepsPerActionReduction ?: 0
        val bootsBonusPct = bootsReduction.coerceAtLeast(0) * 0.02
        val petSpiritBonusPct = if (activePartnerPet != null && !activePartnerPet.isEgg) {
            (activePartnerPet.currentStats.spirit * 0.015).coerceAtMost(0.45)
        } else {
            0.0
        }
        return (BASE_VIRTUAL_STEPS_PER_MINUTE * (1.0 + bootsBonusPct + petSpiritBonusPct))
            .roundToInt()
            .coerceAtLeast(BASE_VIRTUAL_STEPS_PER_MINUTE.roundToInt())
    }

    fun computeAutoMarchSteps(
        lastSyncEpochMillis: Long,
        autoMarchEndsAtEpochMillis: Long,
        nowEpochMillis: Long,
        loadout: PlayerLoadout = PlayerLoadout.empty(),
        activePartnerPet: Pet? = null,
    ): AutoMarchStepBatch {
        val earliestPossibleStart = autoMarchEndsAtEpochMillis - MAX_AUTO_MARCH_DURATION_MILLIS
        val windowStart = maxOf(lastSyncEpochMillis, earliestPossibleStart)
        val windowEnd = minOf(nowEpochMillis, autoMarchEndsAtEpochMillis)
        val elapsedMillis = (windowEnd - windowStart).coerceAtLeast(0L)
        val stepsPerMinute = virtualStepsPerMinute(
            loadout = loadout,
            activePartnerPet = activePartnerPet,
        )
        val virtualSteps = floor(stepsPerMinute.toDouble() * (elapsedMillis.toDouble() / 60_000.0)).toLong()

        return AutoMarchStepBatch(
            virtualSteps = virtualSteps.coerceAtLeast(0L),
            effectiveWindowEndMillis = windowEnd.coerceAtLeast(windowStart),
            isCompleted = nowEpochMillis >= autoMarchEndsAtEpochMillis,
            remainingMillis = (autoMarchEndsAtEpochMillis - nowEpochMillis).coerceAtLeast(0L),
        )
    }
}
