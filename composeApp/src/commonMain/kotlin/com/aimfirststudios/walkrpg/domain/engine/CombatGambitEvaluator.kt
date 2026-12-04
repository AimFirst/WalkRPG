package com.aimfirststudios.walkrpg.domain.engine

import com.aimfirststudios.walkrpg.domain.model.CombatGambit
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.kinhearth.domain.catalog.PetElement
import kotlin.math.roundToInt

data class ElementalRuneResult(
    val activeElement: PetElement?,
    val isAdvantageActive: Boolean,
    val hasPartnerSynergy: Boolean,
    val powerMultiplier: Double,
)

data class TierWinRateSimulation(
    val tier: Int,
    val sampleBiome: HexBiome,
    val monsterPower: Int,
    val baseWinRatePct: Int,
    val tacticalWinRatePct: Int,
    val activeRuneElement: PetElement?,
    val hasPartnerSynergy: Boolean,
)

object CombatGambitEvaluator {
    private const val ELEMENTAL_ADVANTAGE_BONUS: Double = 0.15
    private const val PARTNER_SYNERGY_BONUS: Double = 0.15
    private const val NEUTRAL_RUNE_BONUS: Double = 0.05

    fun evaluateElementalBonus(
        gambit: CombatGambit,
        biome: HexBiome,
        activePartnerPet: Pet?,
    ): ElementalRuneResult {
        val favored = biome.favoredElement
        if (!gambit.prioritizeElementalAdvantage || favored == null) {
            return ElementalRuneResult(
                activeElement = null,
                isAdvantageActive = false,
                hasPartnerSynergy = false,
                powerMultiplier = 1.0,
            )
        }

        val chosen = gambit.preferredRuneElement ?: favored
        val hasPartnerSynergy = activePartnerPet != null &&
            !activePartnerPet.isEgg &&
            chosen in activePartnerPet.speciesInfo.elements

        return if (chosen == favored) {
            val bonus = ELEMENTAL_ADVANTAGE_BONUS + if (hasPartnerSynergy) PARTNER_SYNERGY_BONUS else 0.0
            ElementalRuneResult(
                activeElement = chosen,
                isAdvantageActive = true,
                hasPartnerSynergy = hasPartnerSynergy,
                powerMultiplier = 1.0 + bonus,
            )
        } else {
            ElementalRuneResult(
                activeElement = chosen,
                isAdvantageActive = false,
                hasPartnerSynergy = hasPartnerSynergy,
                powerMultiplier = 1.0 + NEUTRAL_RUNE_BONUS,
            )
        }
    }

    fun combatWinProbability(
        attack: Int,
        defense: Int,
        monsterPower: Int,
        tier: Int,
        elementalMultiplier: Double = 1.0,
    ): Double {
        val basePlayerPower = (attack.toDouble() + (defense.toDouble() * 0.65)) *
            elementalMultiplier.coerceAtLeast(1.0)
        val raw = basePlayerPower / (basePlayerPower + monsterPower.toDouble())
        val minFloor = if (tier <= 1) 0.35 else 0.15
        return raw.coerceIn(minFloor, 0.96)
    }

    fun simulateUnlockedTierWinRates(
        stats: EffectivePlayerStats,
        gambit: CombatGambit,
        activePartnerPet: Pet?,
        exploredHexes: List<ExploredHex>,
    ): List<TierWinRateSimulation> {
        val sanitized = gambit.sanitized()
        val wildHexes = exploredHexes.filter { !it.isCitadel && it.biome.baseMonsterPower > 0 }
        val groupedByTier = if (wildHexes.isEmpty()) {
            mapOf(1 to listOf(HexBiome.WHISPERING_WOODS))
        } else {
            wildHexes.groupBy { it.tier.coerceAtLeast(1) }
                .mapValues { (_, list) -> list.map { it.biome } }
        }

        return groupedByTier.entries
            .sortedBy { it.key }
            .map { (tier, biomes) ->
                val sampleBiome = biomes.maxByOrNull { WorldMapGenerator.scaledMonsterPower(it, tier) }
                    ?: HexBiome.WHISPERING_WOODS
                val monsterPower = WorldMapGenerator.scaledMonsterPower(sampleBiome, tier)
                val attack = stats.effectiveAttack(sampleBiome)
                val defense = stats.effectiveDefenseInMonsterEncounter

                val baseProb = combatWinProbability(
                    attack = attack,
                    defense = defense,
                    monsterPower = monsterPower,
                    tier = tier,
                )

                val runeEval = evaluateElementalBonus(sanitized, sampleBiome, activePartnerPet)
                val tacticalProb = combatWinProbability(
                    attack = attack,
                    defense = defense,
                    monsterPower = monsterPower,
                    tier = tier,
                    elementalMultiplier = runeEval.powerMultiplier,
                )

                TierWinRateSimulation(
                    tier = tier,
                    sampleBiome = sampleBiome,
                    monsterPower = monsterPower,
                    baseWinRatePct = (baseProb * 100.0).roundToInt(),
                    tacticalWinRatePct = (tacticalProb * 100.0).roundToInt(),
                    activeRuneElement = runeEval.activeElement,
                    hasPartnerSynergy = runeEval.hasPartnerSynergy,
                )
            }
    }
}
