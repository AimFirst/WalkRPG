package com.kinhearth.domain.catalog

import com.aimfirststudios.walkrpg.domain.model.ItemKey
import kotlin.math.max
import kotlin.math.roundToLong

enum class CraftingStation(
    val displayName: String,
    val buildingType: BuildingType,
) {
    BLACKSMITH("Blacksmith", BuildingType.BLACKSMITH),
    ALCHEMY_LAB("Alchemy Lab", BuildingType.ALCHEMY_LAB),
}

enum class RecipeCategory(val label: String) {
    ALL("All"),
    WEAPON("Weapons"),
    ARMOR("Armor"),
    BOOTS("Boots"),
    RELIC("Relics"),
    TREAT("Treats"),
    POTION("Potions"),
}

sealed class CraftRecipe(
    val id: String,
    val outputItemId: String,
    val outputQuantity: Long,
    val displayName: String,
    val description: String,
    val category: RecipeCategory,
    val station: CraftingStation,
    val requiredBuildingLevel: Int,
    val materialCosts: Map<ItemKey, Long>,
    val baseDurationSeconds: Long,
    val craftingXpReward: Long,
) {
    sealed class EquipmentRecipe(
        val equipment: EquipmentItem,
        requiredBuildingLevel: Int,
        materialCosts: Map<ItemKey, Long>,
        baseDurationSeconds: Long,
        craftingXpReward: Long,
    ) : CraftRecipe(
        id = equipment.id,
        outputItemId = equipment.id,
        outputQuantity = 1L,
        displayName = equipment.displayName,
        description = equipment.description,
        category = when (equipment.slot) {
            EquipmentSlot.WEAPON -> RecipeCategory.WEAPON
            EquipmentSlot.ARMOR -> RecipeCategory.ARMOR
            EquipmentSlot.BOOTS -> RecipeCategory.BOOTS
            EquipmentSlot.RELIC -> RecipeCategory.RELIC
        },
        station = CraftingStation.BLACKSMITH,
        requiredBuildingLevel = requiredBuildingLevel,
        materialCosts = materialCosts,
        baseDurationSeconds = baseDurationSeconds,
        craftingXpReward = craftingXpReward,
    )

    sealed class TreatRecipe(
        val treat: PetTreatItem,
        outputQuantity: Long,
        requiredBuildingLevel: Int,
        materialCosts: Map<ItemKey, Long>,
        baseDurationSeconds: Long,
        craftingXpReward: Long,
    ) : CraftRecipe(
        id = treat.id,
        outputItemId = treat.id,
        outputQuantity = outputQuantity,
        displayName = treat.displayName,
        description = treat.description,
        category = RecipeCategory.TREAT,
        station = CraftingStation.ALCHEMY_LAB,
        requiredBuildingLevel = requiredBuildingLevel,
        materialCosts = materialCosts,
        baseDurationSeconds = baseDurationSeconds,
        craftingXpReward = craftingXpReward,
    )

    sealed class PotionRecipe(
        val potion: HealingPotionItem,
        outputQuantity: Long,
        requiredBuildingLevel: Int,
        materialCosts: Map<ItemKey, Long>,
        baseDurationSeconds: Long,
        craftingXpReward: Long,
    ) : CraftRecipe(
        id = potion.id,
        outputItemId = potion.id,
        outputQuantity = outputQuantity,
        displayName = potion.displayName,
        description = potion.description,
        category = RecipeCategory.POTION,
        station = CraftingStation.ALCHEMY_LAB,
        requiredBuildingLevel = requiredBuildingLevel,
        materialCosts = materialCosts,
        baseDurationSeconds = baseDurationSeconds,
        craftingXpReward = craftingXpReward,
    )

    sealed class StaminaRecipe(
        val consumable: StaminaConsumableItem,
        outputQuantity: Long,
        requiredBuildingLevel: Int,
        materialCosts: Map<ItemKey, Long>,
        baseDurationSeconds: Long,
        craftingXpReward: Long,
    ) : CraftRecipe(
        id = consumable.id,
        outputItemId = consumable.id,
        outputQuantity = outputQuantity,
        displayName = consumable.displayName,
        description = consumable.description,
        category = RecipeCategory.POTION,
        station = CraftingStation.ALCHEMY_LAB,
        requiredBuildingLevel = requiredBuildingLevel,
        materialCosts = materialCosts,
        baseDurationSeconds = baseDurationSeconds,
        craftingXpReward = craftingXpReward,
    )

    // Tier 1 Blacksmith Equipment
    data object CraftOakClub : EquipmentRecipe(
        equipment = EquipmentItem.OakClub,
        requiredBuildingLevel = 1,
        materialCosts = mapOf(ItemKey.OAK_WOOD to 10L, ItemKey.RIVER_STONE to 4L),
        baseDurationSeconds = 30L,
        craftingXpReward = 40L,
    )

    data object CraftFlintDagger : EquipmentRecipe(
        equipment = EquipmentItem.FlintDagger,
        requiredBuildingLevel = 1,
        materialCosts = mapOf(ItemKey.OAK_WOOD to 4L, ItemKey.RIVER_STONE to 10L),
        baseDurationSeconds = 35L,
        craftingXpReward = 40L,
    )

    data object CraftSwiftleafBoots : EquipmentRecipe(
        equipment = EquipmentItem.SwiftleafBoots,
        requiredBuildingLevel = 1,
        materialCosts = mapOf(ItemKey.OAK_WOOD to 8L, ItemKey.SUNBERRY to 6L),
        baseDurationSeconds = 30L,
        craftingXpReward = 40L,
    )

    data object CraftBarkskinVest : EquipmentRecipe(
        equipment = EquipmentItem.BarkskinVest,
        requiredBuildingLevel = 1,
        materialCosts = mapOf(ItemKey.OAK_WOOD to 12L, ItemKey.RIVER_STONE to 6L),
        baseDurationSeconds = 40L,
        craftingXpReward = 45L,
    )

    data object CraftPackweaverCloak : EquipmentRecipe(
        equipment = EquipmentItem.PackweaverCloak,
        requiredBuildingLevel = 1,
        materialCosts = mapOf(ItemKey.OAK_WOOD to 10L, ItemKey.SUNBERRY to 8L),
        baseDurationSeconds = 40L,
        craftingXpReward = 45L,
    )

    data object CraftBeastcallerBell : EquipmentRecipe(
        equipment = EquipmentItem.BeastcallerBell,
        requiredBuildingLevel = 1,
        materialCosts = mapOf(ItemKey.RIVER_STONE to 8L, ItemKey.SUNBERRY to 8L),
        baseDurationSeconds = 45L,
        craftingXpReward = 45L,
    )

    data object CraftWayfinderLantern : EquipmentRecipe(
        equipment = EquipmentItem.WayfinderLantern,
        requiredBuildingLevel = 1,
        materialCosts = mapOf(ItemKey.OAK_WOOD to 6L, ItemKey.RIVER_STONE to 6L, ItemKey.SUNBERRY to 6L),
        baseDurationSeconds = 45L,
        craftingXpReward = 45L,
    )

    // Tier 2 Blacksmith Equipment
    data object CraftSunfireBlade : EquipmentRecipe(
        equipment = EquipmentItem.SunfireBlade,
        requiredBuildingLevel = 2,
        materialCosts = mapOf(ItemKey.OAK_WOOD to 14L, ItemKey.RIVER_STONE to 18L, ItemKey.SUNBERRY to 8L),
        baseDurationSeconds = 105L,
        craftingXpReward = 95L,
    )

    data object CraftIronshodGreaves : EquipmentRecipe(
        equipment = EquipmentItem.IronshodGreaves,
        requiredBuildingLevel = 2,
        materialCosts = mapOf(ItemKey.OAK_WOOD to 8L, ItemKey.RIVER_STONE to 20L),
        baseDurationSeconds = 90L,
        craftingXpReward = 95L,
    )

    data object CraftStoneguardPlate : EquipmentRecipe(
        equipment = EquipmentItem.StoneguardPlate,
        requiredBuildingLevel = 2,
        materialCosts = mapOf(ItemKey.OAK_WOOD to 10L, ItemKey.RIVER_STONE to 26L),
        baseDurationSeconds = 120L,
        craftingXpReward = 105L,
    )

    data object CraftHearthstoneCharm : EquipmentRecipe(
        equipment = EquipmentItem.HearthstoneCharm,
        requiredBuildingLevel = 2,
        materialCosts = mapOf(ItemKey.OAK_WOOD to 12L, ItemKey.RIVER_STONE to 12L, ItemKey.SUNBERRY to 12L),
        baseDurationSeconds = 110L,
        craftingXpReward = 100L,
    )

    // Tier 3 Blacksmith Equipment
    data object CraftWindstriderSandals : EquipmentRecipe(
        equipment = EquipmentItem.WindstriderSandals,
        requiredBuildingLevel = 3,
        materialCosts = mapOf(ItemKey.OAK_WOOD to 24L, ItemKey.RIVER_STONE to 14L, ItemKey.SUNBERRY to 18L),
        baseDurationSeconds = 180L,
        craftingXpReward = 160L,
    )

    // Alchemy Lab Pet Treats
    data object CraftSunberryTart : TreatRecipe(
        treat = PetTreatItem.SunberryTart,
        outputQuantity = 2L,
        requiredBuildingLevel = 1,
        materialCosts = mapOf(ItemKey.OAK_WOOD to 2L, ItemKey.SUNBERRY to 4L),
        baseDurationSeconds = 20L,
        craftingXpReward = 30L,
    )

    data object CraftAmberNectarTreat : TreatRecipe(
        treat = PetTreatItem.AmberNectarTreat,
        outputQuantity = 2L,
        requiredBuildingLevel = 2,
        materialCosts = mapOf(ItemKey.RIVER_STONE to 4L, ItemKey.SUNBERRY to 8L),
        baseDurationSeconds = 60L,
        craftingXpReward = 70L,
    )

    data object CraftEmberSpiceBiscuit : TreatRecipe(
        treat = PetTreatItem.EmberSpiceBiscuit,
        outputQuantity = 2L,
        requiredBuildingLevel = 1,
        materialCosts = mapOf(ItemKey.OAK_WOOD to 4L, ItemKey.SUNBERRY to 3L),
        baseDurationSeconds = 25L,
        craftingXpReward = 35L,
    )

    data object CraftFrostmintWafer : TreatRecipe(
        treat = PetTreatItem.FrostmintWafer,
        outputQuantity = 2L,
        requiredBuildingLevel = 1,
        materialCosts = mapOf(ItemKey.RIVER_STONE to 3L, ItemKey.SUNBERRY to 4L),
        baseDurationSeconds = 25L,
        craftingXpReward = 35L,
    )

    data object CraftStarlightHoneyDrop : TreatRecipe(
        treat = PetTreatItem.StarlightHoneyDrop,
        outputQuantity = 2L,
        requiredBuildingLevel = 2,
        materialCosts = mapOf(ItemKey.OAK_WOOD to 3L, ItemKey.RIVER_STONE to 3L, ItemKey.SUNBERRY to 6L),
        baseDurationSeconds = 50L,
        craftingXpReward = 60L,
    )

    // Alchemy Lab Combat Potions
    data object CraftHealingDraught : PotionRecipe(
        potion = HealingPotionItem.HealingDraught,
        outputQuantity = 2L,
        requiredBuildingLevel = 1,
        materialCosts = mapOf(ItemKey.SUNBERRY to 3L, ItemKey.OAK_WOOD to 2L),
        baseDurationSeconds = 20L,
        craftingXpReward = 30L,
    )

    data object CraftGreaterElixir : PotionRecipe(
        potion = HealingPotionItem.GreaterElixir,
        outputQuantity = 2L,
        requiredBuildingLevel = 2,
        materialCosts = mapOf(ItemKey.SUNBERRY to 6L, ItemKey.RIVER_STONE to 4L),
        baseDurationSeconds = 50L,
        craftingXpReward = 65L,
    )

    data object CraftTrailblazersStew : StaminaRecipe(
        consumable = StaminaConsumableItem.TrailblazersStew,
        outputQuantity = 2L,
        requiredBuildingLevel = 1,
        materialCosts = mapOf(ItemKey.SUNBERRY to 4L, ItemKey.OAK_WOOD to 3L),
        baseDurationSeconds = 25L,
        craftingXpReward = 35L,
    )
}

object RecipeCatalog {
    val all: List<CraftRecipe> = listOf(
        CraftRecipe.CraftOakClub,
        CraftRecipe.CraftFlintDagger,
        CraftRecipe.CraftSunfireBlade,
        CraftRecipe.CraftSwiftleafBoots,
        CraftRecipe.CraftIronshodGreaves,
        CraftRecipe.CraftWindstriderSandals,
        CraftRecipe.CraftBarkskinVest,
        CraftRecipe.CraftPackweaverCloak,
        CraftRecipe.CraftStoneguardPlate,
        CraftRecipe.CraftBeastcallerBell,
        CraftRecipe.CraftWayfinderLantern,
        CraftRecipe.CraftHearthstoneCharm,
        CraftRecipe.CraftSunberryTart,
        CraftRecipe.CraftEmberSpiceBiscuit,
        CraftRecipe.CraftFrostmintWafer,
        CraftRecipe.CraftStarlightHoneyDrop,
        CraftRecipe.CraftAmberNectarTreat,
        CraftRecipe.CraftHealingDraught,
        CraftRecipe.CraftGreaterElixir,
        CraftRecipe.CraftTrailblazersStew,
    )

    private val byIdMap: Map<String, CraftRecipe> = all.associateBy { it.id }

    fun byId(id: String): CraftRecipe? = byIdMap[id]

    fun byCategory(category: RecipeCategory): List<CraftRecipe> =
        if (category == RecipeCategory.ALL) all else all.filter { it.category == category }

    fun byStation(station: CraftingStation): List<CraftRecipe> =
        all.filter { it.station == station }
}

object CraftingCalculator {
    fun effectiveDurationSeconds(
        recipe: CraftRecipe,
        craftingSkillLevel: Int,
        stationBuildingLevel: Int,
        achievementCraftReductionPct: Double = 0.0,
        homesteadAlchemyReductionPct: Double = 0.0,
    ): Long {
        val skillReduction = SkillCatalog.craftingSpeedReductionPct(craftingSkillLevel)
        val buildingReduction = when (recipe.station) {
            CraftingStation.BLACKSMITH -> BuildingCatalog.blacksmithCraftSpeedReductionPct(stationBuildingLevel)
            CraftingStation.ALCHEMY_LAB -> BuildingCatalog.alchemyCraftSpeedReductionPct(stationBuildingLevel)
        }
        val furnitureReduction = if (recipe.station == CraftingStation.ALCHEMY_LAB) {
            homesteadAlchemyReductionPct.coerceAtLeast(0.0)
        } else {
            0.0
        }
        val multiplier = (1.0 - skillReduction - buildingReduction - achievementCraftReductionPct - furnitureReduction)
            .coerceAtLeast(0.25)
        return max(5L, (recipe.baseDurationSeconds * multiplier).roundToLong())
    }

    fun formatCountdown(remainingSeconds: Long): String {
        val safe = remainingSeconds.coerceAtLeast(0L)
        val hours = safe / 3600L
        val minutes = (safe % 3600L) / 60L
        val seconds = safe % 60L
        return if (hours > 0L) {
            "${hours}h ${twoDigits(minutes)}m ${twoDigits(seconds)}s"
        } else {
            "${twoDigits(minutes)}:${twoDigits(seconds)}"
        }
    }

    private fun twoDigits(value: Long): String =
        if (value < 10L) "0$value" else value.toString()
}
