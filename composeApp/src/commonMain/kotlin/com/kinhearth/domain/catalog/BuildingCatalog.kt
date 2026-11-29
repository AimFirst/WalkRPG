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
        description = "Expands Tribe supply logistics, multiplying Wood, Stone, and Sunberry yields.",
    );

    companion object {
        fun fromDbKey(raw: String): BuildingType? = entries.firstOrNull { it.dbKey == raw }
    }
}

data class BuildingUpgradeCost(
    val building: BuildingType,
    val fromLevel: Int,
    val toLevel: Int,
    val oakWood: Long,
    val riverStone: Long,
    val sunberry: Long,
) {
    val costsByItem: Map<ItemKey, Long>
        get() = buildMap {
            if (oakWood > 0L) put(ItemKey.OAK_WOOD, oakWood)
            if (riverStone > 0L) put(ItemKey.RIVER_STONE, riverStone)
            if (sunberry > 0L) put(ItemKey.SUNBERRY, sunberry)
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
            return BuildingUpgradeCost(
                building = type,
                fromLevel = lv,
                toLevel = lv + 1,
                oakWood = 12L * lv,
                riverStone = 18L * lv,
                sunberry = 4L * lv,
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
            return BuildingUpgradeCost(
                building = type,
                fromLevel = lv,
                toLevel = lv + 1,
                oakWood = 10L * lv,
                riverStone = 8L * lv,
                sunberry = 16L * lv,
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
            return BuildingUpgradeCost(
                building = type,
                fromLevel = lv,
                toLevel = lv + 1,
                oakWood = 14L * lv,
                riverStone = 8L * lv,
                sunberry = 14L * lv,
            )
        }

        override fun currentBuffSummary(level: Int): String {
            val hatchPct = (BuildingCatalog.petSanctuaryHatchSpeedPct(level) * 100.0).roundToInt()
            val bondPct = (BuildingCatalog.petSanctuaryBondXpPct(level) * 100.0).roundToInt()
            return "+$hatchPct% Egg hatch speed • +$bondPct% Companion Bond XP"
        }

        override fun nextLevelPreview(currentLevel: Int): String {
            val next = currentLevel + 1
            val hatchPct = (BuildingCatalog.petSanctuaryHatchSpeedPct(next) * 100.0).roundToInt()
            val bondPct = (BuildingCatalog.petSanctuaryBondXpPct(next) * 100.0).roundToInt()
            return "+$hatchPct% Egg hatch speed & +$bondPct% Bond XP"
        }
    }

    data object Watchtower : BuildingDefinition(BuildingType.WATCHTOWER) {
        override fun upgradeCost(currentLevel: Int): BuildingUpgradeCost {
            val lv = currentLevel.coerceAtLeast(1)
            return BuildingUpgradeCost(
                building = type,
                fromLevel = lv,
                toLevel = lv + 1,
                oakWood = 18L * lv,
                riverStone = 14L * lv,
                sunberry = 4L * lv,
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
            return BuildingUpgradeCost(
                building = type,
                fromLevel = lv,
                toLevel = lv + 1,
                oakWood = 15L * lv,
                riverStone = 15L * lv,
                sunberry = 8L * lv,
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
}

object BuildingCatalog {
    const val MAX_LEVEL: Int = 10

    val definitions: List<BuildingDefinition> = listOf(
        BuildingDefinition.Blacksmith,
        BuildingDefinition.AlchemyLab,
        BuildingDefinition.PetSanctuary,
        BuildingDefinition.Watchtower,
        BuildingDefinition.Storehouse,
    )

    private val byType: Map<BuildingType, BuildingDefinition> = definitions.associateBy { it.type }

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
