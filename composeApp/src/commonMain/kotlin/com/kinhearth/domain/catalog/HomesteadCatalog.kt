package com.kinhearth.domain.catalog

import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.PlayerHomestead
import com.kinhearth.ui.sprites.HasSprite
import com.kinhearth.ui.sprites.SpriteSpec
import com.kinhearth.ui.sprites.VillagePropSprites
import kotlin.math.roundToInt

data class CabinTierInfo(
    val tier: Int,
    val title: String,
    val description: String,
    val upgradeCosts: Map<ItemKey, Long>,
    val starlightShardCost: Long = 0L,
    val cabinStaminaCapBonus: Int = 0,
) : HasSprite {
    override val sprite: SpriteSpec
        get() = VillagePropSprites.homesteadCabin(tier)

    val allUpgradeCosts: Map<String, Long>
        get() = buildMap {
            upgradeCosts.forEach { (key, qty) ->
                if (qty > 0L) put(key.dbKey, qty)
            }
            if (starlightShardCost > 0L) {
                put(ArenaRewardItem.StarlightShard.id, starlightShardCost)
            }
        }
}

enum class HomesteadFurnitureType(
    val dbKey: String,
    val displayName: String,
    val shortLabel: String,
    val icon: String,
) {
    COZY_BED(
        dbKey = "cozy_bed",
        displayName = "Cozy Bed",
        shortLabel = "Bed",
        icon = "🛏️",
    ),
    ALCHEMIST_SHELF(
        dbKey = "alchemist_shelf",
        displayName = "Alchemist's Shelf",
        shortLabel = "Shelf",
        icon = "⚗️",
    ),
    EXPLORERS_DESK(
        dbKey = "explorers_desk",
        displayName = "Explorer's Desk",
        shortLabel = "Desk",
        icon = "🗺️",
    ),
    PET_CUSHION(
        dbKey = "pet_cushion",
        displayName = "Pet Cushion",
        shortLabel = "Cushion",
        icon = "🐾",
    );

    companion object {
        fun fromDbKey(raw: String): HomesteadFurnitureType? =
            entries.firstOrNull { it.dbKey == raw }
    }
}

data class HomesteadFurnitureDefinition(
    val type: HomesteadFurnitureType,
    val description: String,
    val maxLevel: Int = HomesteadCatalog.MAX_FURNITURE_LEVEL,
) : HasSprite {
    override val sprite: SpriteSpec
        get() = SpriteSpec(
            resourceKey = "homestead_furniture_${type.dbKey}",
            frameCount = 2,
            frameWidthPx = 32,
            frameHeightPx = 32,
            fps = 2,
        )

    fun upgradePointCost(currentLevel: Int): Int? =
        if (currentLevel >= maxLevel) null else currentLevel.coerceAtLeast(1)

    fun activePerkSummary(level: Int): String {
        val safeLv = level.coerceIn(1, maxLevel)
        return when (type) {
            HomesteadFurnitureType.COZY_BED -> {
                val capBonus = (safeLv - 1) * 25
                val regenPct = (safeLv - 1) * 10
                "+$capBonus Max Campfire Stamina • +$regenPct% Rest Regen"
            }

            HomesteadFurnitureType.ALCHEMIST_SHELF -> {
                val speedPct = (safeLv - 1) * 5
                val treatPct = (safeLv - 1) * 8
                "-$speedPct% Alchemy Craft Time • +$treatPct% Treat Bond XP"
            }

            HomesteadFurnitureType.EXPLORERS_DESK -> {
                val scoutingPct = (safeLv - 1) * 6
                "+$scoutingPct% Scouting Point Gain • Displays Achievement Badges"
            }

            HomesteadFurnitureType.PET_CUSHION -> {
                val bondXp = safeLv * 15L
                val bondRatePct = (safeLv - 1) * 5
                "+$bondXp Passive Bond XP/Sync • +$bondRatePct% Pet Bond Rate"
            }
        }
    }

    fun nextLevelPreview(level: Int): String? {
        val safeLv = level.coerceIn(1, maxLevel)
        if (safeLv >= maxLevel) return null
        return activePerkSummary(safeLv + 1)
    }
}

data class HomesteadPerkBonuses(
    val maxCampfireStaminaBonus: Int = 0,
    val cabinStaminaCapBonus: Int = 0,
    val campfireRestRegenBonusPct: Double = 0.0,
    val alchemyCraftSpeedReductionPct: Double = 0.0,
    val alchemyTreatBonusPct: Double = 0.0,
    val scoutingGainBonusPct: Double = 0.0,
    val passivePartnerBondXpPerSync: Long = 0L,
    val petBondRateBonusPct: Double = 0.0,
) {
    fun summaryBadges(): List<String> = buildList {
        if (maxCampfireStaminaBonus > 0) {
            add("+$maxCampfireStaminaBonus Stamina Cap")
        }
        if (campfireRestRegenBonusPct > 0.0) {
            add("+${(campfireRestRegenBonusPct * 100.0).roundToInt()}% Rest Regen")
        }
        if (alchemyCraftSpeedReductionPct > 0.0) {
            add("-${(alchemyCraftSpeedReductionPct * 100.0).roundToInt()}% Alchemy Time")
        }
        if (alchemyTreatBonusPct > 0.0) {
            add("+${(alchemyTreatBonusPct * 100.0).roundToInt()}% Treat Bond XP")
        }
        if (scoutingGainBonusPct > 0.0) {
            add("+${(scoutingGainBonusPct * 100.0).roundToInt()}% Scouting Gain")
        }
        if (passivePartnerBondXpPerSync > 0L) {
            add("+$passivePartnerBondXpPerSync Partner Bond/Sync")
        }
        if (petBondRateBonusPct > 0.0) {
            add("+${(petBondRateBonusPct * 100.0).roundToInt()}% Pet Bond Rate")
        }
    }

    companion object {
        val NONE = HomesteadPerkBonuses()
    }
}

object HomesteadCatalog {
    const val MAX_CABIN_TIER: Int = 5
    const val MAX_FURNITURE_LEVEL: Int = 5

    val cabinTiers: List<CabinTierInfo> = listOf(
        CabinTierInfo(
            tier = 1,
            title = "Trailblazer Tent",
            description = "A cozy canvas camp beside the Citadel hearth sheltering your core cabin furnishings.",
            upgradeCosts = emptyMap(),
            starlightShardCost = 0L,
            cabinStaminaCapBonus = 0,
        ),
        CabinTierInfo(
            tier = 2,
            title = "Timber Cabin",
            description = "Hand-hewn oak walls and a porch lantern giving your workshop and resting nook room to breathe.",
            upgradeCosts = mapOf(
                ItemKey.OAK_WOOD to 25L,
                ItemKey.RIVER_STONE to 20L,
                ItemKey.IRON_ORE to 12L,
                ItemKey.SUNBERRY to 10L,
            ),
            starlightShardCost = 0L,
            cabinStaminaCapBonus = 0,
        ),
        CabinTierInfo(
            tier = 3,
            title = "Hearthstone Lodge",
            description = "Warm stone chimney lodge with curling hearth smoke and +15 Max Campfire Stamina.",
            upgradeCosts = mapOf(
                ItemKey.OAK_WOOD to 60L,
                ItemKey.RIVER_STONE to 50L,
                ItemKey.IRON_ORE to 35L,
                ItemKey.SUNBERRY to 25L,
            ),
            starlightShardCost = 3L,
            cabinStaminaCapBonus = 15,
        ),
        CabinTierInfo(
            tier = 4,
            title = "Elderwood Manor",
            description = "Twin-gabled woodland hall flying Tribe banners over an expanded craft loft (+30 Max Stamina).",
            upgradeCosts = mapOf(
                ItemKey.OAK_WOOD to 110L,
                ItemKey.RIVER_STONE to 95L,
                ItemKey.IRON_ORE to 70L,
                ItemKey.SUNBERRY to 45L,
            ),
            starlightShardCost = 6L,
            cabinStaminaCapBonus = 30,
        ),
        CabinTierInfo(
            tier = 5,
            title = "Starlit Sanctuary Hall",
            description = "Astral-roofed homestead sanctuary filled with glowing hearth warmth (+50 Max Stamina).",
            upgradeCosts = mapOf(
                ItemKey.OAK_WOOD to 180L,
                ItemKey.RIVER_STONE to 150L,
                ItemKey.IRON_ORE to 120L,
                ItemKey.SUNBERRY to 75L,
            ),
            starlightShardCost = 10L,
            cabinStaminaCapBonus = 50,
        ),
    )

    val allFurniture: List<HomesteadFurnitureDefinition> = listOf(
        HomesteadFurnitureDefinition(
            type = HomesteadFurnitureType.COZY_BED,
            description = "Soft quilted bunk by the hearth. Expands your Campfire Stamina cap and overnight rest recovery.",
        ),
        HomesteadFurnitureDefinition(
            type = HomesteadFurnitureType.ALCHEMIST_SHELF,
            description = "Rack of simmering vials and dried sun-herbs. Speeds up Alchemy crafting and boosts Pet Treat Bond XP.",
        ),
        HomesteadFurnitureDefinition(
            type = HomesteadFurnitureType.EXPLORERS_DESK,
            description = "Oak cartographer's desk displaying your Personal Achievement badges and boosting Scouting Points.",
        ),
        HomesteadFurnitureDefinition(
            type = HomesteadFurnitureType.PET_CUSHION,
            description = "Plush fireside cushion where your active Partner Pet naps, earning passive Bond XP every sync.",
        ),
    )

    private val furnitureByType: Map<HomesteadFurnitureType, HomesteadFurnitureDefinition> =
        allFurniture.associateBy { it.type }

    fun tierInfo(tier: Int): CabinTierInfo =
        cabinTiers.firstOrNull { it.tier == tier.coerceIn(1, MAX_CABIN_TIER) } ?: cabinTiers.first()

    fun upgradeCost(currentTier: Int): Map<ItemKey, Long>? {
        val nextTier = currentTier + 1
        if (nextTier > MAX_CABIN_TIER) return null
        return tierInfo(nextTier).upgradeCosts
    }

    fun allUpgradeCosts(currentTier: Int): Map<String, Long>? {
        val nextTier = currentTier + 1
        if (nextTier > MAX_CABIN_TIER) return null
        return tierInfo(nextTier).allUpgradeCosts
    }

    fun furnitureFor(type: HomesteadFurnitureType): HomesteadFurnitureDefinition =
        furnitureByType.getValue(type)

    fun computePerkBonuses(homestead: PlayerHomestead?): HomesteadPerkBonuses {
        val safe = homestead ?: return HomesteadPerkBonuses.NONE
        val bedLv = safe.cozyBedLevel.coerceIn(1, MAX_FURNITURE_LEVEL)
        val shelfLv = safe.alchemistShelfLevel.coerceIn(1, MAX_FURNITURE_LEVEL)
        val deskLv = safe.explorersDeskLevel.coerceIn(1, MAX_FURNITURE_LEVEL)
        val cushionLv = safe.petCushionLevel.coerceIn(1, MAX_FURNITURE_LEVEL)
        val cabinBonus = tierInfo(safe.cabinTier).cabinStaminaCapBonus
        return HomesteadPerkBonuses(
            maxCampfireStaminaBonus = (bedLv - 1) * 25 + cabinBonus,
            cabinStaminaCapBonus = cabinBonus,
            campfireRestRegenBonusPct = (bedLv - 1) * 0.10,
            alchemyCraftSpeedReductionPct = (shelfLv - 1) * 0.05,
            alchemyTreatBonusPct = (shelfLv - 1) * 0.08,
            scoutingGainBonusPct = (deskLv - 1) * 0.06,
            passivePartnerBondXpPerSync = cushionLv.toLong() * 15L,
            petBondRateBonusPct = (cushionLv - 1) * 0.05,
        )
    }
}
