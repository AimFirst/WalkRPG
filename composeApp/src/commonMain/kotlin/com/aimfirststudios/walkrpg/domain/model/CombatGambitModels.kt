package com.aimfirststudios.walkrpg.domain.model

import com.kinhearth.domain.catalog.PetElement
import kotlinx.serialization.Serializable

@Serializable
data class CombatGambit(
    val healThresholdPercent: Int = 40,
    val prioritizeElementalAdvantage: Boolean = true,
    val autoDrinkPotion: Boolean = true,
    val preferredRuneElement: PetElement? = null,
) {
    fun sanitized(): CombatGambit = copy(
        healThresholdPercent = healThresholdPercent.coerceIn(MIN_THRESHOLD_PERCENT, MAX_THRESHOLD_PERCENT),
    )

    companion object {
        const val MIN_THRESHOLD_PERCENT: Int = 10
        const val MAX_THRESHOLD_PERCENT: Int = 90
        val DEFAULT = CombatGambit()
    }
}
