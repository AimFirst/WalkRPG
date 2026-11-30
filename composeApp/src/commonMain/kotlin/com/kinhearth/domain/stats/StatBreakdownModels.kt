package com.kinhearth.domain.stats

import com.aimfirststudios.walkrpg.domain.engine.EffectivePlayerStats

/**
 * Single contributing bonus or penalty line item inside a [StatBreakdown].
 */
data class StatModifierSource(
    val sourceName: String,
    val bonusDisplay: String,
    val numericDelta: Int = 0,
)

/**
 * Transparent calculation trace for a derived hero stat, separating base value from every
 * contributing equipment, skill, homestead, building, achievement, pet, and overdrive source.
 */
data class StatBreakdown(
    val statKey: String,
    val label: String,
    val totalDisplay: String,
    val baseDisplay: String,
    val modifiers: List<StatModifierSource>,
    val icon: String = "",
    val shortDescription: String = "",
    val baseValue: Int = 0,
    val totalValue: Int = 0,
    val unitSuffix: String = "",
    val lowerIsBetter: Boolean = false,
)

/**
 * Full derived stat snapshot combining raw combat/engine stats with transparent [StatBreakdown]s.
 */
data class HeroStatSummary(
    val effectiveStats: EffectivePlayerStats,
    val might: StatBreakdown,
    val foraging: StatBreakdown,
    val spirit: StatBreakdown,
    val petBondRate: StatBreakdown,
    val resourceYield: StatBreakdown,
    val stepStride: StatBreakdown,
    val maxCampfireStamina: StatBreakdown,
) {
    val allBreakdowns: List<StatBreakdown> = listOf(
        might,
        foraging,
        spirit,
        petBondRate,
        resourceYield,
        stepStride,
        maxCampfireStamina,
    )

    fun byKey(statKey: String): StatBreakdown? =
        allBreakdowns.firstOrNull { it.statKey == statKey }
}
