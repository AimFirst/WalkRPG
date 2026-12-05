package com.kinhearth.domain.combat

import com.aimfirststudios.walkrpg.domain.model.CombatGambit
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.kinhearth.domain.catalog.PetElement
import kotlin.math.roundToInt

data class ElementalMatchupPreview(
    val enemyElement: PetElement,
    val counterElement: PetElement,
    val hasPetCounter: Boolean,
    val hasRuneFocus: Boolean,
    val totalMultiplier: Double,
    val matchedPetElement: PetElement? = null,
    val previewPillText: String,
) {
    val isAdvantageActive: Boolean
        get() = hasPetCounter || hasRuneFocus

    val bonusPercent: Int
        get() = ((totalMultiplier - 1.0) * 100.0).roundToInt()
}

/**
 * 5-Element tactical counter cycle for Arena Bounties & Apex Wardens:
 * Ember -> Frost -> Gale -> Terra -> Astral -> Ember.
 */
object ElementalAffinityRules {
    const val PET_COUNTER_BONUS_PCT: Double = 0.30
    const val RUNE_FOCUS_BONUS_PCT: Double = 0.10

    fun counterFor(enemyElement: PetElement): PetElement = when (enemyElement) {
        PetElement.FROST -> PetElement.EMBER
        PetElement.GALE -> PetElement.FROST
        PetElement.TERRA -> PetElement.GALE
        PetElement.ASTRAL -> PetElement.TERRA
        PetElement.EMBER -> PetElement.ASTRAL
    }

    fun evaluateMatchup(
        enemyElement: PetElement,
        activePartnerPet: Pet?,
        gambit: CombatGambit,
    ): ElementalMatchupPreview {
        val counter = counterFor(enemyElement)
        val hatchedPet = activePartnerPet?.takeIf { !it.isEgg }
        val petElements = hatchedPet?.speciesInfo?.elements.orEmpty()
        val hasPetCounter = counter in petElements
        val matchedPetElement = if (hasPetCounter) counter else null

        val hasRuneFocus = gambit.prioritizeElementalAdvantage &&
            (gambit.preferredRuneElement == null || gambit.preferredRuneElement == counter)

        val bonus = (if (hasPetCounter) PET_COUNTER_BONUS_PCT else 0.0) +
            (if (hasRuneFocus) RUNE_FOCUS_BONUS_PCT else 0.0)
        val totalMultiplier = 1.0 + bonus
        val pct = (bonus * 100.0).roundToInt()

        val pillText = when {
            hasPetCounter && hasRuneFocus ->
                "${counter.icon} ${counter.displayName} Counter +${pct}% (Pet + Rune)"
            hasPetCounter ->
                "${counter.icon} ${counter.displayName} Pet Counter +${pct}%"
            hasRuneFocus ->
                "${counter.icon} ${counter.displayName} Rune Focus +${pct}% (Equip ${counter.displayName} Pet for +40%)"
            else ->
                "Weak to ${counter.icon} ${counter.displayName} (0% bonus)"
        }

        return ElementalMatchupPreview(
            enemyElement = enemyElement,
            counterElement = counter,
            hasPetCounter = hasPetCounter,
            hasRuneFocus = hasRuneFocus,
            totalMultiplier = totalMultiplier,
            matchedPetElement = matchedPetElement,
            previewPillText = pillText,
        )
    }
}
