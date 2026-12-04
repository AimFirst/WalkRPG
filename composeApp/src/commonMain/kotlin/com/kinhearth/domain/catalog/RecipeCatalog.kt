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
    MEAL("Meals"),
}

sealed class CraftRecipe(
    val id: String,
    val outputItemId: String,
    val outputQuantity: Long,
    val displayName: String,
    val description: String,
    val category: RecipeCategory,
    val station: CraftingStation,
    val tier: Int,
    val requiredBuildingLevel: Int,
    val materialCosts: Map<ItemKey, Long>,
    val catalystCosts: Map<String, Long> = emptyMap(),
    val baseDurationSeconds: Long,
    val craftingXpReward: Long,
) {
    val allItemCosts: Map<String, Long>
        get() = buildMap {
            materialCosts.forEach { (key, qty) ->
                if (qty > 0L) put(key.dbKey, (this[key.dbKey] ?: 0L) + qty)
            }
            catalystCosts.forEach { (itemId, qty) ->
                if (qty > 0L) put(itemId, (this[itemId] ?: 0L) + qty)
            }
        }

    sealed class EquipmentRecipe(
        val equipment: EquipmentItem,
        materialCosts: Map<ItemKey, Long>,
        catalystCosts: Map<String, Long> = emptyMap(),
        baseDurationSeconds: Long,
        craftingXpReward: Long,
        requiredBuildingLevel: Int = ProgressionTierCatalog.forTier(equipment.tier).requiredBlacksmithLevel,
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
        tier = equipment.tier,
        requiredBuildingLevel = requiredBuildingLevel,
        materialCosts = materialCosts,
        catalystCosts = catalystCosts,
        baseDurationSeconds = baseDurationSeconds,
        craftingXpReward = craftingXpReward,
    )

    sealed class TreatRecipe(
        val treat: PetTreatItem,
        outputQuantity: Long,
        tier: Int,
        materialCosts: Map<ItemKey, Long>,
        catalystCosts: Map<String, Long> = emptyMap(),
        baseDurationSeconds: Long,
        craftingXpReward: Long,
        requiredBuildingLevel: Int = ProgressionTierCatalog.forTier(tier).requiredAlchemyLabLevel,
    ) : CraftRecipe(
        id = treat.id,
        outputItemId = treat.id,
        outputQuantity = outputQuantity,
        displayName = treat.displayName,
        description = treat.description,
        category = RecipeCategory.TREAT,
        station = CraftingStation.ALCHEMY_LAB,
        tier = tier,
        requiredBuildingLevel = requiredBuildingLevel,
        materialCosts = materialCosts,
        catalystCosts = catalystCosts,
        baseDurationSeconds = baseDurationSeconds,
        craftingXpReward = craftingXpReward,
    )

    sealed class StaminaRecipe(
        val consumable: StaminaConsumableItem,
        outputQuantity: Long,
        tier: Int,
        materialCosts: Map<ItemKey, Long>,
        catalystCosts: Map<String, Long> = emptyMap(),
        baseDurationSeconds: Long,
        craftingXpReward: Long,
        requiredBuildingLevel: Int = ProgressionTierCatalog.forTier(tier).requiredAlchemyLabLevel,
    ) : CraftRecipe(
        id = consumable.id,
        outputItemId = consumable.id,
        outputQuantity = outputQuantity,
        displayName = consumable.displayName,
        description = consumable.description,
        category = RecipeCategory.MEAL,
        station = CraftingStation.ALCHEMY_LAB,
        tier = tier,
        requiredBuildingLevel = requiredBuildingLevel,
        materialCosts = materialCosts,
        catalystCosts = catalystCosts,
        baseDurationSeconds = baseDurationSeconds,
        craftingXpReward = craftingXpReward,
    )

    // Tier 1 Starter Blacksmith Equipment (Day-1 Onboarding Gear)
    data object CraftOakClub : EquipmentRecipe(
        equipment = EquipmentItem.OakClub,
        materialCosts = mapOf(ItemKey.OAK_WOOD to 18L, ItemKey.RIVER_STONE to 8L, ItemKey.IRON_ORE to 6L),
        baseDurationSeconds = 30L,
        craftingXpReward = 40L,
    )

    data object CraftSwiftleafBoots : EquipmentRecipe(
        equipment = EquipmentItem.SwiftleafBoots,
        materialCosts = mapOf(ItemKey.OAK_WOOD to 14L, ItemKey.SUNBERRY to 10L),
        baseDurationSeconds = 30L,
        craftingXpReward = 40L,
    )

    // Tier 1 Bounty Blacksmith Equipment (Bulk Materials + T1 Monster Trophies)
    data object CraftFlintDagger : EquipmentRecipe(
        equipment = EquipmentItem.FlintDagger,
        materialCosts = mapOf(ItemKey.OAK_WOOD to 14L, ItemKey.RIVER_STONE to 18L, ItemKey.IRON_ORE to 12L),
        catalystCosts = mapOf(ArenaRewardItem.Tier1MonsterTrophy.id to 2L),
        baseDurationSeconds = 40L,
        craftingXpReward = 45L,
    )

    data object CraftBarkskinVest : EquipmentRecipe(
        equipment = EquipmentItem.BarkskinVest,
        materialCosts = mapOf(ItemKey.OAK_WOOD to 24L, ItemKey.RIVER_STONE to 14L, ItemKey.IRON_ORE to 10L),
        catalystCosts = mapOf(ArenaRewardItem.Tier1MonsterTrophy.id to 2L),
        baseDurationSeconds = 45L,
        craftingXpReward = 50L,
    )

    data object CraftPackweaverCloak : EquipmentRecipe(
        equipment = EquipmentItem.PackweaverCloak,
        materialCosts = mapOf(ItemKey.OAK_WOOD to 22L, ItemKey.SUNBERRY to 16L, ItemKey.IRON_ORE to 8L),
        catalystCosts = mapOf(ArenaRewardItem.Tier1MonsterTrophy.id to 2L),
        baseDurationSeconds = 45L,
        craftingXpReward = 50L,
    )

    // Tier 2 Blacksmith Equipment (Bulk Materials + Tier 2 Essence + T2 Monster Trophies)
    data object CraftSunfireBlade : EquipmentRecipe(
        equipment = EquipmentItem.SunfireBlade,
        materialCosts = mapOf(ItemKey.OAK_WOOD to 65L, ItemKey.RIVER_STONE to 80L, ItemKey.IRON_ORE to 55L),
        catalystCosts = mapOf(
            ProgressionMaterialItem.Tier2Essence.id to 12L,
            ArenaRewardItem.Tier2MonsterTrophy.id to 6L,
        ),
        baseDurationSeconds = 105L,
        craftingXpReward = 115L,
    )

    data object CraftIronshodGreaves : EquipmentRecipe(
        equipment = EquipmentItem.IronshodGreaves,
        materialCosts = mapOf(ItemKey.OAK_WOOD to 45L, ItemKey.RIVER_STONE to 75L, ItemKey.IRON_ORE to 60L),
        catalystCosts = mapOf(
            ProgressionMaterialItem.Tier2Essence.id to 10L,
            ArenaRewardItem.Tier2MonsterTrophy.id to 5L,
        ),
        baseDurationSeconds = 95L,
        craftingXpReward = 110L,
    )

    data object CraftStoneguardPlate : EquipmentRecipe(
        equipment = EquipmentItem.StoneguardPlate,
        materialCosts = mapOf(ItemKey.OAK_WOOD to 50L, ItemKey.RIVER_STONE to 95L, ItemKey.IRON_ORE to 75L),
        catalystCosts = mapOf(
            ProgressionMaterialItem.Tier2Essence.id to 14L,
            ArenaRewardItem.Tier2MonsterTrophy.id to 7L,
        ),
        baseDurationSeconds = 120L,
        craftingXpReward = 125L,
    )

    // Tier 3 Blacksmith Equipment (Bulk Materials + Tier 3 Essence + T3 Monster Trophies)
    data object CraftWindstriderSandals : EquipmentRecipe(
        equipment = EquipmentItem.WindstriderSandals,
        materialCosts = mapOf(ItemKey.OAK_WOOD to 120L, ItemKey.RIVER_STONE to 95L, ItemKey.IRON_ORE to 110L),
        catalystCosts = mapOf(
            ProgressionMaterialItem.Tier3Essence.id to 20L,
            ArenaRewardItem.Tier3MonsterTrophy.id to 10L,
        ),
        baseDurationSeconds = 180L,
        craftingXpReward = 190L,
    )

    data object CraftStarfrostBlade : EquipmentRecipe(
        equipment = EquipmentItem.StarfrostBlade,
        materialCosts = mapOf(ItemKey.OAK_WOOD to 110L, ItemKey.RIVER_STONE to 130L, ItemKey.IRON_ORE to 150L),
        catalystCosts = mapOf(
            ProgressionMaterialItem.Tier3Essence.id to 24L,
            ArenaRewardItem.Tier3MonsterTrophy.id to 12L,
        ),
        baseDurationSeconds = 210L,
        craftingXpReward = 220L,
    )

    data object CraftGlacierforgedMail : EquipmentRecipe(
        equipment = EquipmentItem.GlacierforgedMail,
        materialCosts = mapOf(ItemKey.OAK_WOOD to 100L, ItemKey.RIVER_STONE to 160L, ItemKey.IRON_ORE to 145L),
        catalystCosts = mapOf(
            ProgressionMaterialItem.Tier3Essence.id to 24L,
            ArenaRewardItem.Tier3MonsterTrophy.id to 12L,
        ),
        baseDurationSeconds = 220L,
        craftingXpReward = 230L,
    )

    // Relics / Runes (Starlight Shards + Essence)
    data object CraftBeastcallerBell : EquipmentRecipe(
        equipment = EquipmentItem.BeastcallerBell,
        materialCosts = mapOf(ItemKey.RIVER_STONE to 18L, ItemKey.IRON_ORE to 12L, ItemKey.SUNBERRY to 16L),
        catalystCosts = mapOf(ArenaRewardItem.StarlightShard.id to 2L),
        baseDurationSeconds = 50L,
        craftingXpReward = 55L,
    )

    data object CraftWayfinderLantern : EquipmentRecipe(
        equipment = EquipmentItem.WayfinderLantern,
        materialCosts = mapOf(ItemKey.OAK_WOOD to 16L, ItemKey.RIVER_STONE to 16L, ItemKey.IRON_ORE to 12L),
        catalystCosts = mapOf(ArenaRewardItem.StarlightShard.id to 2L),
        baseDurationSeconds = 50L,
        craftingXpReward = 55L,
    )

    data object CraftHearthstoneCharm : EquipmentRecipe(
        equipment = EquipmentItem.HearthstoneCharm,
        materialCosts = mapOf(ItemKey.OAK_WOOD to 30L, ItemKey.RIVER_STONE to 35L, ItemKey.IRON_ORE to 30L),
        catalystCosts = mapOf(
            ProgressionMaterialItem.Tier2Essence.id to 8L,
            ArenaRewardItem.StarlightShard.id to 5L,
        ),
        baseDurationSeconds = 110L,
        craftingXpReward = 120L,
    )

    data object CraftStarlightAegisRune : EquipmentRecipe(
        equipment = EquipmentItem.StarlightAegisRune,
        materialCosts = mapOf(ItemKey.OAK_WOOD to 45L, ItemKey.RIVER_STONE to 55L, ItemKey.IRON_ORE to 60L),
        catalystCosts = mapOf(
            ProgressionMaterialItem.Tier3Essence.id to 16L,
            ArenaRewardItem.StarlightShard.id to 10L,
        ),
        baseDurationSeconds = 190L,
        craftingXpReward = 210L,
    )

    // Alchemy Lab Pet Treats (Herbs + Essence for T2+)
    data object CraftSunberryTart : TreatRecipe(
        treat = PetTreatItem.SunberryTart,
        outputQuantity = 2L,
        tier = 1,
        materialCosts = mapOf(ItemKey.SUNBERRY to 6L, ItemKey.OAK_WOOD to 3L),
        baseDurationSeconds = 20L,
        craftingXpReward = 30L,
    )

    data object CraftEmberSpiceBiscuit : TreatRecipe(
        treat = PetTreatItem.EmberSpiceBiscuit,
        outputQuantity = 2L,
        tier = 1,
        materialCosts = mapOf(ItemKey.SUNBERRY to 5L, ItemKey.IRON_ORE to 3L, ItemKey.OAK_WOOD to 4L),
        baseDurationSeconds = 25L,
        craftingXpReward = 35L,
    )

    data object CraftFrostmintWafer : TreatRecipe(
        treat = PetTreatItem.FrostmintWafer,
        outputQuantity = 2L,
        tier = 1,
        materialCosts = mapOf(ItemKey.SUNBERRY to 6L, ItemKey.RIVER_STONE to 4L),
        baseDurationSeconds = 25L,
        craftingXpReward = 35L,
    )

    data object CraftStarlightHoneyDrop : TreatRecipe(
        treat = PetTreatItem.StarlightHoneyDrop,
        outputQuantity = 2L,
        tier = 2,
        materialCosts = mapOf(ItemKey.SUNBERRY to 12L, ItemKey.OAK_WOOD to 4L),
        catalystCosts = mapOf(ProgressionMaterialItem.Tier2Essence.id to 3L),
        baseDurationSeconds = 50L,
        craftingXpReward = 65L,
    )

    data object CraftAmberNectarTreat : TreatRecipe(
        treat = PetTreatItem.AmberNectarTreat,
        outputQuantity = 2L,
        tier = 2,
        materialCosts = mapOf(ItemKey.SUNBERRY to 14L, ItemKey.RIVER_STONE to 5L),
        catalystCosts = mapOf(ProgressionMaterialItem.Tier2Essence.id to 4L),
        baseDurationSeconds = 60L,
        craftingXpReward = 75L,
    )

    // Alchemy Lab Campfire Meals
    data object CraftTrailblazersStew : StaminaRecipe(
        consumable = StaminaConsumableItem.TrailblazersStew,
        outputQuantity = 2L,
        tier = 1,
        materialCosts = mapOf(ItemKey.SUNBERRY to 6L, ItemKey.OAK_WOOD to 4L, ItemKey.RIVER_STONE to 2L),
        baseDurationSeconds = 25L,
        craftingXpReward = 35L,
    )
}

object RecipeCatalog {
    val all: List<CraftRecipe> = listOf(
        CraftRecipe.CraftOakClub,
        CraftRecipe.CraftFlintDagger,
        CraftRecipe.CraftSunfireBlade,
        CraftRecipe.CraftStarfrostBlade,
        CraftRecipe.CraftSwiftleafBoots,
        CraftRecipe.CraftIronshodGreaves,
        CraftRecipe.CraftWindstriderSandals,
        CraftRecipe.CraftBarkskinVest,
        CraftRecipe.CraftPackweaverCloak,
        CraftRecipe.CraftStoneguardPlate,
        CraftRecipe.CraftGlacierforgedMail,
        CraftRecipe.CraftBeastcallerBell,
        CraftRecipe.CraftWayfinderLantern,
        CraftRecipe.CraftHearthstoneCharm,
        CraftRecipe.CraftStarlightAegisRune,
        CraftRecipe.CraftSunberryTart,
        CraftRecipe.CraftEmberSpiceBiscuit,
        CraftRecipe.CraftFrostmintWafer,
        CraftRecipe.CraftStarlightHoneyDrop,
        CraftRecipe.CraftAmberNectarTreat,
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
