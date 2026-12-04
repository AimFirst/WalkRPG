package com.aimfirststudios.walkrpg.domain.model

import com.kinhearth.domain.catalog.PetElement
import kotlinx.serialization.Serializable

@Serializable
data class CombatGambit(
    val prioritizeElementalAdvantage: Boolean = true,
    val preferredRuneElement: PetElement? = null,
) {
    fun sanitized(): CombatGambit = this

    companion object {
        val DEFAULT = CombatGambit()
    }
}
