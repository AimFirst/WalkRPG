package com.kinhearth.domain.catalog

import com.kinhearth.ui.sprites.SpriteSpec

sealed class PetTreatItem(
    override val id: String,
    override val displayName: String,
    override val description: String,
    val baseBondXp: Long,
    val beastTamingXp: Long,
) : ItemDefinition {
    override val sprite: SpriteSpec
        get() = SpriteSpec(
            resourceKey = "item_$id",
            frameCount = 2,
            frameWidthPx = 24,
            frameHeightPx = 24,
            fps = 2,
        )
    data object RawSunberry : PetTreatItem(
        id = "sunberry",
        displayName = "Sunberry",
        description = "Fresh golden trail berry that warms a companion's spirit.",
        baseBondXp = 150L,
        beastTamingXp = 15L,
    )

    data object SunberryTart : PetTreatItem(
        id = "sunberry_tart",
        displayName = "Sunberry Tart",
        description = "Alchemy-baked pastry infused with sweet Sunberry glaze.",
        baseBondXp = 350L,
        beastTamingXp = 35L,
    )

    data object AmberNectarTreat : PetTreatItem(
        id = "amber_nectar_treat",
        displayName = "Amber Nectar Treat",
        description = "Concentrated hearth-nectar delicacy prized by evolving companions.",
        baseBondXp = 750L,
        beastTamingXp = 70L,
    )

    data object EmberSpiceBiscuit : PetTreatItem(
        id = "ember_spice_biscuit",
        displayName = "Ember-Spice Biscuit",
        description = "Crisp hearth-baked biscuit dusted with warm sun-cinder spices.",
        baseBondXp = 380L,
        beastTamingXp = 38L,
    )

    data object FrostmintWafer : PetTreatItem(
        id = "frostmint_wafer",
        displayName = "Frostmint Wafer",
        description = "Chilled alpine wafer infused with crisp mountain mint and dew.",
        baseBondXp = 380L,
        beastTamingXp = 38L,
    )

    data object StarlightHoneyDrop : PetTreatItem(
        id = "starlight_honey_drop",
        displayName = "Starlight Honey Drop",
        description = "Luminous crystal-glazed sweet brewed for star-attuned companions.",
        baseBondXp = 650L,
        beastTamingXp = 60L,
    )
}

sealed class HealingPotionItem(
    override val id: String,
    override val displayName: String,
    override val description: String,
    val healPercent: Int,
    val tier: Int,
) : ItemDefinition {
    override val sprite: SpriteSpec
        get() = SpriteSpec(
            resourceKey = "item_$id",
            frameCount = 2,
            frameWidthPx = 24,
            frameHeightPx = 24,
            fps = 2,
        )
    data object HealingDraught : HealingPotionItem(
        id = "healing_draught",
        displayName = "Healing Draught",
        description = "Restores 45% Max HP automatically during Tier II+ monster encounters.",
        healPercent = 45,
        tier = 1,
    )

    data object GreaterElixir : HealingPotionItem(
        id = "greater_elixir",
        displayName = "Greater Hearth Elixir",
        description = "Potent amber-herbal tonic restoring 75% Max HP in perilous high-tier combat.",
        healPercent = 75,
        tier = 2,
    )
}

sealed class StaminaConsumableItem(
    override val id: String,
    override val displayName: String,
    override val description: String,
    val staminaRestore: Int,
) : ItemDefinition {
    override val sprite: SpriteSpec
        get() = SpriteSpec(
            resourceKey = "item_$id",
            frameCount = 2,
            frameWidthPx = 24,
            frameHeightPx = 24,
            fps = 2,
        )

    data object TrailblazersStew : StaminaConsumableItem(
        id = "trailblazers_stew",
        displayName = "Trailblazer's Stew",
        description = "Hearty fireside stew that immediately restores +50 Campfire Stamina for Couch Auto-Marches.",
        staminaRestore = 50,
    )
}

object ConsumableCatalog {
    val allTreats: List<PetTreatItem> = listOf(
        PetTreatItem.RawSunberry,
        PetTreatItem.SunberryTart,
        PetTreatItem.EmberSpiceBiscuit,
        PetTreatItem.FrostmintWafer,
        PetTreatItem.StarlightHoneyDrop,
        PetTreatItem.AmberNectarTreat,
    )

    val craftedTreats: List<PetTreatItem> = listOf(
        PetTreatItem.SunberryTart,
        PetTreatItem.EmberSpiceBiscuit,
        PetTreatItem.FrostmintWafer,
        PetTreatItem.StarlightHoneyDrop,
        PetTreatItem.AmberNectarTreat,
    )

    val allPotions: List<HealingPotionItem> = listOf(
        HealingPotionItem.HealingDraught,
        HealingPotionItem.GreaterElixir,
    )

    val allStaminaConsumables: List<StaminaConsumableItem> = listOf(
        StaminaConsumableItem.TrailblazersStew,
    )

    private val treatsById: Map<String, PetTreatItem> = allTreats.associateBy { it.id }
    private val potionsById: Map<String, HealingPotionItem> = allPotions.associateBy { it.id }
    private val staminaById: Map<String, StaminaConsumableItem> = allStaminaConsumables.associateBy { it.id }

    fun byId(id: String): PetTreatItem? = treatsById[id]

    fun potionById(id: String): HealingPotionItem? = potionsById[id]

    fun staminaConsumableById(id: String): StaminaConsumableItem? = staminaById[id]

    fun nextAvailablePotion(quantities: Map<String, Long>): HealingPotionItem? =
        allPotions.firstOrNull { (quantities[it.id] ?: 0L) > 0L }
}
