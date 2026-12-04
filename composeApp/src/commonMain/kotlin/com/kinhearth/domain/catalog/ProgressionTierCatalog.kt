package com.kinhearth.domain.catalog

import com.aimfirststudios.walkrpg.domain.engine.HexMasteryRules
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.HexBiome
import kotlin.math.roundToInt

enum class MasteryGlobalPerkType {
    MIGHT_PCT,
    PET_BOND_XP_PCT,
    MAX_STAMINA_FLAT,
    STRIDE_PCT,
}

data class TierMasteryPerk(
    val type: MasteryGlobalPerkType,
    val value: Double,
    val label: String,
)

data class TierMasteryGlobalBonuses(
    val mightBonusPct: Double = 0.0,
    val petBondXpBonusPct: Double = 0.0,
    val maxStaminaFlatBonus: Int = 0,
    val strideReductionPct: Double = 0.0,
    val activePerks: List<Pair<ProgressionTier, TierMasteryPerk>> = emptyList(),
) {
    companion object {
        val NONE = TierMasteryGlobalBonuses()
    }
}

/**
 * Central, data-driven progression tier registry.
 * Adding Tier 4+ later requires appending a new [ProgressionTier] entry to [ProgressionTierCatalog.all].
 */
data class ProgressionTier(
    val tierNumber: Int,
    val title: String,
    val hexBiomes: Set<HexBiome>,
    val threeStarMasteryPerks: List<TierMasteryPerk>,
    val apexWardenKey: String,
    val apexWardenAffinity: PetElement,
    val requiredBlacksmithLevel: Int,
    val requiredAlchemyLabLevel: Int,
    val craftingCostMultiplier: Double,
    val baseMaterialDropMultiplier: Double,
    val essenceItemId: String?,
    val essenceDropChancePerAction: Double,
    val monsterTrophyItemId: String,
    val wildRareEggChanceBonus: Double,
    val unlocksTierWildRareEggs: Boolean,
    val buildingUpgradeRequiresStarlightShards: Boolean,
    val buildingStarlightShardCost: Long,
) {
    val apexWarden: ApexWardenDefinition?
        get() = ArenaCatalog.wardenByKey(apexWardenKey)
}

object ProgressionTierCatalog {
    val Tier1 = ProgressionTier(
        tierNumber = 1,
        title = "Hearthlands",
        hexBiomes = setOf(
            HexBiome.WHISPERING_WOODS,
            HexBiome.MOSSY_QUARRY,
            HexBiome.MISTY_BOG,
        ),
        threeStarMasteryPerks = listOf(
            TierMasteryPerk(
                type = MasteryGlobalPerkType.MIGHT_PCT,
                value = 0.03,
                label = "+3% Might",
            ),
            TierMasteryPerk(
                type = MasteryGlobalPerkType.PET_BOND_XP_PCT,
                value = 0.03,
                label = "+3% Pet Bond XP",
            ),
        ),
        apexWardenKey = WorldBossCatalog.BlightbarkTreant.bossKey,
        apexWardenAffinity = PetElement.MOSS,
        requiredBlacksmithLevel = 1,
        requiredAlchemyLabLevel = 1,
        craftingCostMultiplier = 1.0,
        baseMaterialDropMultiplier = 1.0,
        essenceItemId = null,
        essenceDropChancePerAction = 0.0,
        monsterTrophyItemId = ArenaRewardItem.Tier1MonsterTrophy.id,
        wildRareEggChanceBonus = 0.0,
        unlocksTierWildRareEggs = false,
        buildingUpgradeRequiresStarlightShards = false,
        buildingStarlightShardCost = 0L,
    )

    val Tier2 = ProgressionTier(
        tierNumber = 2,
        title = "Ironspire Frontier",
        hexBiomes = setOf(
            HexBiome.MOSSY_QUARRY,
            HexBiome.MISTY_BOG,
            HexBiome.CRYSTAL_CAVERN,
        ),
        threeStarMasteryPerks = listOf(
            TierMasteryPerk(
                type = MasteryGlobalPerkType.MAX_STAMINA_FLAT,
                value = 5.0,
                label = "+5 Max Stamina",
            ),
            TierMasteryPerk(
                type = MasteryGlobalPerkType.STRIDE_PCT,
                value = 0.03,
                label = "+3% Stride",
            ),
        ),
        apexWardenKey = WorldBossCatalog.MagmaWyrm.bossKey,
        apexWardenAffinity = PetElement.FLAME,
        requiredBlacksmithLevel = 2,
        requiredAlchemyLabLevel = 2,
        craftingCostMultiplier = 2.25,
        baseMaterialDropMultiplier = 1.45,
        essenceItemId = ProgressionMaterialItem.Tier2Essence.id,
        essenceDropChancePerAction = 0.18,
        monsterTrophyItemId = ArenaRewardItem.Tier2MonsterTrophy.id,
        wildRareEggChanceBonus = 0.02,
        unlocksTierWildRareEggs = true,
        buildingUpgradeRequiresStarlightShards = false,
        buildingStarlightShardCost = 0L,
    )

    val Tier3 = ProgressionTier(
        tierNumber = 3,
        title = "Starfrost Reaches",
        hexBiomes = setOf(
            HexBiome.CRYSTAL_CAVERN,
            HexBiome.FROSTPEAK_RIDGE,
        ),
        threeStarMasteryPerks = listOf(
            TierMasteryPerk(
                type = MasteryGlobalPerkType.MIGHT_PCT,
                value = 0.05,
                label = "+5% Might",
            ),
            TierMasteryPerk(
                type = MasteryGlobalPerkType.PET_BOND_XP_PCT,
                value = 0.05,
                label = "+5% Pet Bond XP",
            ),
            TierMasteryPerk(
                type = MasteryGlobalPerkType.MAX_STAMINA_FLAT,
                value = 10.0,
                label = "+10 Max Stamina",
            ),
            TierMasteryPerk(
                type = MasteryGlobalPerkType.STRIDE_PCT,
                value = 0.04,
                label = "+4% Stride",
            ),
        ),
        apexWardenKey = WorldBossCatalog.FrostboundLeviathan.bossKey,
        apexWardenAffinity = PetElement.FROST,
        requiredBlacksmithLevel = 3,
        requiredAlchemyLabLevel = 3,
        craftingCostMultiplier = 4.0,
        baseMaterialDropMultiplier = 2.0,
        essenceItemId = ProgressionMaterialItem.Tier3Essence.id,
        essenceDropChancePerAction = 0.24,
        monsterTrophyItemId = ArenaRewardItem.Tier3MonsterTrophy.id,
        wildRareEggChanceBonus = 0.04,
        unlocksTierWildRareEggs = true,
        buildingUpgradeRequiresStarlightShards = true,
        buildingStarlightShardCost = 3L,
    )

    val all: List<ProgressionTier> = listOf(Tier1, Tier2, Tier3)

    private val byNumber: Map<Int, ProgressionTier> = all.associateBy { it.tierNumber }

    fun forTier(tier: Int): ProgressionTier {
        val safeTier = tier.coerceAtLeast(1)
        byNumber[safeTier]?.let { return it }
        // Clean extrapolation for Tier 4+ until explicit tier entries are appended
        val extraTiers = safeTier - all.size
        val rotatedWarden = ArenaCatalog.apexWardens.firstOrNull { it.tier == safeTier }
            ?: ArenaCatalog.apexWardens[(safeTier - 1) % ArenaCatalog.apexWardens.size]
        return ProgressionTier(
            tierNumber = safeTier,
            title = "Astral Expanse $safeTier",
            hexBiomes = setOf(HexBiome.CRYSTAL_CAVERN, HexBiome.FROSTPEAK_RIDGE),
            threeStarMasteryPerks = listOf(
                TierMasteryPerk(
                    type = MasteryGlobalPerkType.MIGHT_PCT,
                    value = 0.05,
                    label = "+5% Might",
                ),
                TierMasteryPerk(
                    type = MasteryGlobalPerkType.MAX_STAMINA_FLAT,
                    value = 10.0,
                    label = "+10 Max Stamina",
                ),
            ),
            apexWardenKey = rotatedWarden.wardenKey,
            apexWardenAffinity = rotatedWarden.element,
            requiredBlacksmithLevel = safeTier,
            requiredAlchemyLabLevel = safeTier,
            craftingCostMultiplier = 4.0 + extraTiers * 1.75,
            baseMaterialDropMultiplier = 2.0 + extraTiers * 0.55,
            essenceItemId = ProgressionMaterialCatalog.essenceForTier(safeTier)?.id,
            essenceDropChancePerAction = (0.24 + extraTiers * 0.04).coerceAtMost(0.45),
            monsterTrophyItemId = ArenaRewardCatalog.trophyForTier(safeTier).id,
            wildRareEggChanceBonus = (0.04 + extraTiers * 0.015).coerceAtMost(0.10),
            unlocksTierWildRareEggs = true,
            buildingUpgradeRequiresStarlightShards = true,
            buildingStarlightShardCost = 3L * (extraTiers + 1).toLong(),
        )
    }

    fun aggregateMasteryPerks(exploredHexes: List<ExploredHex>): TierMasteryGlobalBonuses {
        val masteredTiers = exploredHexes
            .filter { !it.isCitadel && it.effectiveMasteryStars >= HexMasteryRules.MAX_STARS }
            .map { it.tier.coerceAtLeast(1) }
            .distinct()
            .sorted()

        if (masteredTiers.isEmpty()) return TierMasteryGlobalBonuses.NONE

        var mightPct = 0.0
        var petBondPct = 0.0
        var staminaFlat = 0
        var stridePct = 0.0
        val activePerks = mutableListOf<Pair<ProgressionTier, TierMasteryPerk>>()

        for (tierNum in masteredTiers) {
            val tierDef = forTier(tierNum)
            for (perk in tierDef.threeStarMasteryPerks) {
                activePerks += tierDef to perk
                when (perk.type) {
                    MasteryGlobalPerkType.MIGHT_PCT -> mightPct += perk.value
                    MasteryGlobalPerkType.PET_BOND_XP_PCT -> petBondPct += perk.value
                    MasteryGlobalPerkType.MAX_STAMINA_FLAT -> staminaFlat += perk.value.roundToInt()
                    MasteryGlobalPerkType.STRIDE_PCT -> stridePct += perk.value
                }
            }
        }

        return TierMasteryGlobalBonuses(
            mightBonusPct = mightPct,
            petBondXpBonusPct = petBondPct,
            maxStaminaFlatBonus = staminaFlat,
            strideReductionPct = stridePct.coerceIn(0.0, 0.35),
            activePerks = activePerks,
        )
    }
}
