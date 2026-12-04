package com.kinhearth.domain.catalog

import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.kinhearth.ui.sprites.HasSprite
import com.kinhearth.ui.sprites.SpriteSpec
import kotlin.math.roundToInt
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class BuildingType(
    val dbKey: String,
    val displayName: String,
    val icon: String,
    val description: String,
) {
    @SerialName("blacksmith")
    BLACKSMITH(
        dbKey = "blacksmith",
        displayName = "Blacksmith",
        icon = "⚒️",
        description = "Unlocks higher-tier weapons, armor, boots, and relics while accelerating Forge timers.",
    ),

    @SerialName("alchemy_lab")
    ALCHEMY_LAB(
        dbKey = "alchemy_lab",
        displayName = "Alchemy Lab",
        icon = "⚗️",
        description = "Unlocks potent pet treats and boosts Alchemy craft speed and treat potency.",
    ),

    @SerialName("pet_sanctuary")
    PET_SANCTUARY(
        dbKey = "pet_sanctuary",
        displayName = "Pet Sanctuary",
        icon = "🥚",
        description = "Accelerates egg hatching and boosts companion Bond XP for every Tribe member.",
    ),

    @SerialName("watchtower")
    WATCHTOWER(
        dbKey = "watchtower",
        displayName = "Watchtower",
        icon = "🗼",
        description = "Scouts rich caches across all zones, increasing Tribe-wide rare drop & crit chance.",
    ),

    @SerialName("storehouse")
    STOREHOUSE(
        dbKey = "storehouse",
        displayName = "Storehouse",
        icon = "🏚️",
        description = "Expands Tribe supply logistics, multiplying Wood, Stone, Ore, and Sunberry yields.",
    ),

    @SerialName("central_campfire")
    CENTRAL_CAMPFIRE(
        dbKey = "central_campfire",
        displayName = "Central Campfire",
        icon = "🔥",
        description = "Expands Tribe-wide Max Campfire Stamina capacity for Arena skirmishes.",
    );

    companion object {
        val perimeterBuildings: List<BuildingType> = listOf(
            BLACKSMITH,
            ALCHEMY_LAB,
            PET_SANCTUARY,
            WATCHTOWER,
            STOREHOUSE,
        )

        fun fromDbKey(raw: String): BuildingType? = entries.firstOrNull { it.dbKey == raw }
    }
}

data class BuildingUpgradeCost(
    val building: BuildingType,
    val fromLevel: Int,
    val toLevel: Int,
    val oakWood: Long,
    val riverStone: Long,
    val ironOre: Long = 0L,
    val sunberry: Long,
    val starlightShards: Long = 0L,
) {
    val costsByItem: Map<ItemKey, Long>
        get() = buildMap {
            if (oakWood > 0L) put(ItemKey.OAK_WOOD, oakWood)
            if (riverStone > 0L) put(ItemKey.RIVER_STONE, riverStone)
            if (ironOre > 0L) put(ItemKey.IRON_ORE, ironOre)
            if (sunberry > 0L) put(ItemKey.SUNBERRY, sunberry)
        }

    val allItemCosts: Map<String, Long>
        get() = buildMap {
            costsByItem.forEach { (key, qty) -> put(key.dbKey, qty) }
            if (starlightShards > 0L) put(ArenaRewardItem.StarlightShard.id, starlightShards)
        }
}

sealed class BuildingDefinition(
    val type: BuildingType,
) : HasSprite {
    override val sprite: SpriteSpec
        get() = SpriteSpec(
            resourceKey = "building_${type.dbKey}",
            frameCount = 4,
            frameWidthPx = 48,
            frameHeightPx = 48,
            fps = 4,
        )

    fun spriteForTier(tierKey: String): SpriteSpec = SpriteSpec(
        resourceKey = "building_${type.dbKey}_${tierKey.lowercase()}",
        frameCount = 4,
        frameWidthPx = 48,
        frameHeightPx = 48,
        fps = 4,
    )

    abstract fun upgradeCost(currentLevel: Int): BuildingUpgradeCost
    abstract fun currentBuffSummary(level: Int): String
    abstract fun nextLevelPreview(currentLevel: Int): String

    data object Blacksmith : BuildingDefinition(BuildingType.BLACKSMITH) {
        override fun upgradeCost(currentLevel: Int): BuildingUpgradeCost {
            val lv = currentLevel.coerceAtLeast(1)
            val next = lv + 1
            return BuildingUpgradeCost(
                building = type,
                fromLevel = lv,
                toLevel = next,
                oakWood = 16L * lv,
                riverStone = 22L * lv,
                ironOre = 14L * lv,
                sunberry = 6L * lv,
                starlightShards = BuildingCatalog.starlightShardCostForNextLevel(next),
            )
        }

        override fun currentBuffSummary(level: Int): String {
            val speedPct = (BuildingCatalog.blacksmithCraftSpeedReductionPct(level) * 100.0).roundToInt()
            return "Unlocks T$level Forge gear • -$speedPct% Forge craft time"
        }

        override fun nextLevelPreview(currentLevel: Int): String {
            val next = currentLevel + 1
            val nextPct = (BuildingCatalog.blacksmithCraftSpeedReductionPct(next) * 100.0).roundToInt()
            return "Unlocks T$next Forge recipes & -$nextPct% craft time"
        }
    }

    data object AlchemyLab : BuildingDefinition(BuildingType.ALCHEMY_LAB) {
        override fun upgradeCost(currentLevel: Int): BuildingUpgradeCost {
            val lv = currentLevel.coerceAtLeast(1)
            val next = lv + 1
            return BuildingUpgradeCost(
                building = type,
                fromLevel = lv,
                toLevel = next,
                oakWood = 14L * lv,
                riverStone = 10L * lv,
                ironOre = 8L * lv,
                sunberry = 20L * lv,
                starlightShards = BuildingCatalog.starlightShardCostForNextLevel(next),
            )
        }

        override fun currentBuffSummary(level: Int): String {
            val speedPct = (BuildingCatalog.alchemyCraftSpeedReductionPct(level) * 100.0).roundToInt()
            val potencyPct = (BuildingCatalog.alchemyTreatBonusPct(level) * 100.0).roundToInt()
            return "-$speedPct% Alchemy craft time • +$potencyPct% Treat Bond XP"
        }

        override fun nextLevelPreview(currentLevel: Int): String {
            val next = currentLevel + 1
            val nextSpeed = (BuildingCatalog.alchemyCraftSpeedReductionPct(next) * 100.0).roundToInt()
            val nextPotency = (BuildingCatalog.alchemyTreatBonusPct(next) * 100.0).roundToInt()
            return "Unlocks T$next treats, -$nextSpeed% craft time, +$nextPotency% potency"
        }
    }

    data object PetSanctuary : BuildingDefinition(BuildingType.PET_SANCTUARY) {
        override fun upgradeCost(currentLevel: Int): BuildingUpgradeCost {
            val lv = currentLevel.coerceAtLeast(1)
            val next = lv + 1
            return BuildingUpgradeCost(
                building = type,
                fromLevel = lv,
                toLevel = next,
                oakWood = 18L * lv,
                riverStone = 10L * lv,
                ironOre = 8L * lv,
                sunberry = 18L * lv,
                starlightShards = BuildingCatalog.starlightShardCostForNextLevel(next),
            )
        }

        override fun currentBuffSummary(level: Int): String {
            val hatchPct = (BuildingCatalog.petSanctuaryHatchSpeedPct(level) * 100.0).roundToInt()
            val bondPct = (BuildingCatalog.petSanctuaryBondXpPct(level) * 100.0).roundToInt()
            val slots = BuildingCatalog.campForagingSlotsForSanctuary(level)
            return "+$hatchPct% Hatch • +$bondPct% Bond XP • $slots Camp Foraging Slots"
        }

        override fun nextLevelPreview(currentLevel: Int): String {
            val next = currentLevel + 1
            val hatchPct = (BuildingCatalog.petSanctuaryHatchSpeedPct(next) * 100.0).roundToInt()
            val bondPct = (BuildingCatalog.petSanctuaryBondXpPct(next) * 100.0).roundToInt()
            val nextSlots = BuildingCatalog.campForagingSlotsForSanctuary(next)
            return "+$hatchPct% Hatch, +$bondPct% Bond XP & $nextSlots Foraging Slots"
        }
    }

    data object Watchtower : BuildingDefinition(BuildingType.WATCHTOWER) {
        override fun upgradeCost(currentLevel: Int): BuildingUpgradeCost {
            val lv = currentLevel.coerceAtLeast(1)
            val next = lv + 1
            return BuildingUpgradeCost(
                building = type,
                fromLevel = lv,
                toLevel = next,
                oakWood = 20L * lv,
                riverStone = 16L * lv,
                ironOre = 10L * lv,
                sunberry = 6L * lv,
                starlightShards = BuildingCatalog.starlightShardCostForNextLevel(next),
            )
        }

        override fun currentBuffSummary(level: Int): String {
            val rarePct = (BuildingCatalog.watchtowerRareDropBonusPct(level) * 100.0).roundToInt()
            return "+$rarePct% Tribe-wide Crit & Rare Drop chance"
        }

        override fun nextLevelPreview(currentLevel: Int): String {
            val next = currentLevel + 1
            val rarePct = (BuildingCatalog.watchtowerRareDropBonusPct(next) * 100.0).roundToInt()
            return "+$rarePct% Tribe-wide Crit & Rare Drop chance"
        }
    }

    data object Storehouse : BuildingDefinition(BuildingType.STOREHOUSE) {
        override fun upgradeCost(currentLevel: Int): BuildingUpgradeCost {
            val lv = currentLevel.coerceAtLeast(1)
            val next = lv + 1
            return BuildingUpgradeCost(
                building = type,
                fromLevel = lv,
                toLevel = next,
                oakWood = 18L * lv,
                riverStone = 18L * lv,
                ironOre = 12L * lv,
                sunberry = 10L * lv,
                starlightShards = BuildingCatalog.starlightShardCostForNextLevel(next),
            )
        }

        override fun currentBuffSummary(level: Int): String {
            val yieldPct = (BuildingCatalog.storehouseYieldBonusPct(level) * 100.0).roundToInt()
            return "+$yieldPct% Resource gather yield multiplier"
        }

        override fun nextLevelPreview(currentLevel: Int): String {
            val next = currentLevel + 1
            val yieldPct = (BuildingCatalog.storehouseYieldBonusPct(next) * 100.0).roundToInt()
            return "+$yieldPct% Resource gather yield multiplier"
        }
    }

    data object CentralCampfire : BuildingDefinition(BuildingType.CENTRAL_CAMPFIRE) {
        override fun upgradeCost(currentLevel: Int): BuildingUpgradeCost {
            val lv = currentLevel.coerceAtLeast(1)
            val next = lv + 1
            return BuildingUpgradeCost(
                building = type,
                fromLevel = lv,
                toLevel = next,
                oakWood = 20L * lv,
                riverStone = 16L * lv,
                ironOre = 10L * lv,
                sunberry = 12L * lv,
                starlightShards = BuildingCatalog.starlightShardCostForNextLevel(next),
            )
        }

        override fun currentBuffSummary(level: Int): String {
            val staminaBonus = BuildingCatalog.centralCampfireStaminaBonus(level)
            return "+$staminaBonus Tribe-wide Max Campfire Stamina"
        }

        override fun nextLevelPreview(currentLevel: Int): String {
            val next = currentLevel + 1
            val staminaBonus = BuildingCatalog.centralCampfireStaminaBonus(next)
            return "+$staminaBonus Tribe-wide Max Campfire Stamina"
        }
    }
}

object BuildingCatalog {
    const val MAX_LEVEL: Int = 10

    val definitions: List<BuildingDefinition> = listOf(
        BuildingDefinition.Blacksmith,
        BuildingDefinition.AlchemyLab,
        BuildingDefinition.PetSanctuary,
        BuildingDefinition.Watchtower,
        BuildingDefinition.Storehouse,
        BuildingDefinition.CentralCampfire,
    )

    private val byType: Map<BuildingType, BuildingDefinition> = definitions.associateBy { it.type }

    fun starlightShardCostForNextLevel(targetLevel: Int): Long =
        if (targetLevel >= 3) (targetLevel - 2).toLong() * 3L else 0L

    fun definitionFor(building: BuildingType): BuildingDefinition =
        byType.getValue(building)

    fun upgradeCost(building: BuildingType, currentLevel: Int): BuildingUpgradeCost =
        byType.getValue(building).upgradeCost(currentLevel)

    fun blacksmithCraftSpeedReductionPct(level: Int): Double =
        ((level - 1).coerceAtLeast(0) * 0.06).coerceAtMost(0.48)

    fun alchemyCraftSpeedReductionPct(level: Int): Double =
        ((level - 1).coerceAtLeast(0) * 0.06).coerceAtMost(0.48)

    fun alchemyTreatBonusPct(level: Int): Double =
        (level - 1).coerceAtLeast(0) * 0.05

    fun petSanctuaryHatchSpeedPct(level: Int): Double =
        (level - 1).coerceAtLeast(0) * 0.10

    fun petSanctuaryBondXpPct(level: Int): Double =
        (level - 1).coerceAtLeast(0) * 0.08

    fun campForagingSlotsForSanctuary(level: Int): Int = when {
        level >= 5 -> 4
        level >= 3 -> 3
        else -> 2
    }

    fun centralCampfireStaminaBonus(level: Int): Int =
        (level - 1).coerceAtLeast(0) * 10

    fun watchtowerRareDropBonusPct(level: Int): Double =
        (level - 1).coerceAtLeast(0) * 0.03

    fun storehouseYieldBonusPct(level: Int): Double =
        (level - 1).coerceAtLeast(0) * 0.06

    fun currentBuffSummary(building: BuildingType, level: Int): String =
        byType.getValue(building).currentBuffSummary(level)

    fun nextLevelPreview(building: BuildingType, currentLevel: Int): String =
        if (currentLevel >= MAX_LEVEL) {
            "Maximum building level reached"
        } else {
            byType.getValue(building).nextLevelPreview(currentLevel)
        }
}
