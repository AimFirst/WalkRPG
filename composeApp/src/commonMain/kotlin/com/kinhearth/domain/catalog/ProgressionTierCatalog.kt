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
 * Central, data-driven progression tier registry spanning Tiers 1–5.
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
        apexWardenAffinity = PetElement.TERRA,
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
        apexWardenAffinity = PetElement.EMBER,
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

    val Tier4 = ProgressionTier(
        tierNumber = 4,
        title = "Ember Caldera",
        hexBiomes = setOf(
            HexBiome.EMBER_CALDERA,
            HexBiome.FROSTPEAK_RIDGE,
        ),
        threeStarMasteryPerks = listOf(
            TierMasteryPerk(
                type = MasteryGlobalPerkType.MIGHT_PCT,
                value = 0.06,
                label = "+6% Might",
            ),
            TierMasteryPerk(
                type = MasteryGlobalPerkType.MAX_STAMINA_FLAT,
                value = 12.0,
                label = "+12 Max Stamina",
            ),
            TierMasteryPerk(
                type = MasteryGlobalPerkType.STRIDE_PCT,
                value = 0.04,
                label = "+4% Stride",
            ),
        ),
        apexWardenKey = WorldBossCatalog.ObsidianColossus.bossKey,
        apexWardenAffinity = PetElement.EMBER,
        requiredBlacksmithLevel = 4,
        requiredAlchemyLabLevel = 4,
        craftingCostMultiplier = 5.75,
        baseMaterialDropMultiplier = 2.6,
        essenceItemId = ProgressionMaterialItem.Tier4Essence.id,
        essenceDropChancePerAction = 0.28,
        monsterTrophyItemId = ArenaRewardItem.Tier4MonsterTrophy.id,
        wildRareEggChanceBonus = 0.06,
        unlocksTierWildRareEggs = true,
        buildingUpgradeRequiresStarlightShards = true,
        buildingStarlightShardCost = 6L,
    )

    val Tier5 = ProgressionTier(
        tierNumber = 5,
        title = "Astral Sanctum",
        hexBiomes = setOf(
            HexBiome.ASTRAL_SANCTUM,
            HexBiome.EMBER_CALDERA,
        ),
        threeStarMasteryPerks = listOf(
            TierMasteryPerk(
                type = MasteryGlobalPerkType.MIGHT_PCT,
                value = 0.08,
                label = "+8% Might",
            ),
            TierMasteryPerk(
                type = MasteryGlobalPerkType.PET_BOND_XP_PCT,
                value = 0.08,
                label = "+8% Pet Bond XP",
            ),
            TierMasteryPerk(
                type = MasteryGlobalPerkType.MAX_STAMINA_FLAT,
                value = 15.0,
                label = "+15 Max Stamina",
            ),
            TierMasteryPerk(
                type = MasteryGlobalPerkType.STRIDE_PCT,
                value = 0.05,
                label = "+5% Stride",
            ),
        ),
        apexWardenKey = WorldBossCatalog.AstralEclipseOwl.bossKey,
        apexWardenAffinity = PetElement.ASTRAL,
        requiredBlacksmithLevel = 5,
        requiredAlchemyLabLevel = 5,
        craftingCostMultiplier = 7.75,
        baseMaterialDropMultiplier = 3.25,
        essenceItemId = ProgressionMaterialItem.Tier5Essence.id,
        essenceDropChancePerAction = 0.34,
        monsterTrophyItemId = ArenaRewardItem.Tier5MonsterTrophy.id,
        wildRareEggChanceBonus = 0.08,
        unlocksTierWildRareEggs = true,
        buildingUpgradeRequiresStarlightShards = true,
        buildingStarlightShardCost = 9L,
    )

    val all: List<ProgressionTier> = listOf(Tier1, Tier2, Tier3, Tier4, Tier5)

    private val byNumber: Map<Int, ProgressionTier> = all.associateBy { it.tierNumber }

    fun forTier(tier: Int): ProgressionTier {
        val safeTier = tier.coerceAtLeast(1)
        byNumber[safeTier]?.let { return it }
        val extraTiers = safeTier - all.size
        val rotatedWarden = ArenaCatalog.apexWardens.firstOrNull { it.tier == safeTier }
            ?: ArenaCatalog.apexWardens[(safeTier - 1) % ArenaCatalog.apexWardens.size]
        return ProgressionTier(
            tierNumber = safeTier,
            title = "Astral Expanse $safeTier",
            hexBiomes = setOf(HexBiome.ASTRAL_SANCTUM, HexBiome.EMBER_CALDERA),
            threeStarMasteryPerks = listOf(
                TierMasteryPerk(
                    type = MasteryGlobalPerkType.MIGHT_PCT,
                    value = 0.08,
                    label = "+8% Might",
                ),
                TierMasteryPerk(
                    type = MasteryGlobalPerkType.MAX_STAMINA_FLAT,
                    value = 15.0,
                    label = "+15 Max Stamina",
                ),
            ),
            apexWardenKey = rotatedWarden.wardenKey,
            apexWardenAffinity = rotatedWarden.element,
            requiredBlacksmithLevel = safeTier,
            requiredAlchemyLabLevel = safeTier,
            craftingCostMultiplier = 7.75 + extraTiers * 2.0,
            baseMaterialDropMultiplier = 3.25 + extraTiers * 0.65,
            essenceItemId = ProgressionMaterialCatalog.essenceForTier(safeTier)?.id,
            essenceDropChancePerAction = (0.34 + extraTiers * 0.04).coerceAtMost(0.45),
            monsterTrophyItemId = ArenaRewardCatalog.trophyForTier(safeTier).id,
            wildRareEggChanceBonus = (0.08 + extraTiers * 0.01).coerceAtMost(0.10),
            unlocksTierWildRareEggs = true,
            buildingUpgradeRequiresStarlightShards = true,
            buildingStarlightShardCost = 3L * (extraTiers + 3).toLong(),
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
