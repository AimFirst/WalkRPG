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
        baseBondXp = 600L,
        beastTamingXp = 45L,
    )

    data object AmberNectarTreat : PetTreatItem(
        id = "amber_nectar_treat",
        displayName = "Amber Nectar Treat",
        description = "Concentrated hearth-nectar delicacy prized by evolving companions.",
        baseBondXp = 1_800L,
        beastTamingXp = 95L,
    )

    data object EmberSpiceBiscuit : PetTreatItem(
        id = "ember_spice_biscuit",
        displayName = "Ember-Spice Biscuit",
        description = "Crisp hearth-baked biscuit dusted with warm sun-cinder spices.",
        baseBondXp = 650L,
        beastTamingXp = 48L,
    )

    data object FrostmintWafer : PetTreatItem(
        id = "frostmint_wafer",
        displayName = "Frostmint Wafer",
        description = "Chilled alpine wafer infused with crisp mountain mint and dew.",
        baseBondXp = 650L,
        beastTamingXp = 48L,
    )

    data object StarlightHoneyDrop : PetTreatItem(
        id = "starlight_honey_drop",
        displayName = "Starlight Honey Drop",
        description = "Luminous crystal-glazed sweet brewed for star-attuned companions.",
        baseBondXp = 1_400L,
        beastTamingXp = 80L,
    )

    data object CalderaCinderCake : PetTreatItem(
        id = "caldera_cinder_cake",
        displayName = "Caldera Cinder Cake",
        description = "Tier 4 Alchemy delicacy infused with Ember Caldera essence for rapid companion growth.",
        baseBondXp = 3_200L,
        beastTamingXp = 150L,
    )

    data object AstralAmbrosia : PetTreatItem(
        id = "astral_ambrosia",
        displayName = "Astral Ambrosia",
        description = "Tier 5 celestial elixir-confection distilled from Astral Sanctum essence.",
        baseBondXp = 5_500L,
        beastTamingXp = 220L,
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
        description = "Hearty fireside stew that immediately restores +50 Campfire Stamina for Arena skirmishes.",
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
        PetTreatItem.CalderaCinderCake,
        PetTreatItem.AstralAmbrosia,
    )

    val craftedTreats: List<PetTreatItem> = listOf(
        PetTreatItem.SunberryTart,
        PetTreatItem.EmberSpiceBiscuit,
        PetTreatItem.FrostmintWafer,
        PetTreatItem.StarlightHoneyDrop,
        PetTreatItem.AmberNectarTreat,
        PetTreatItem.CalderaCinderCake,
        PetTreatItem.AstralAmbrosia,
    )

    val allStaminaConsumables: List<StaminaConsumableItem> = listOf(
        StaminaConsumableItem.TrailblazersStew,
    )

    private val treatsById: Map<String, PetTreatItem> = allTreats.associateBy { it.id }
    private val staminaById: Map<String, StaminaConsumableItem> = allStaminaConsumables.associateBy { it.id }

    fun byId(id: String): PetTreatItem? = treatsById[id]

    fun staminaConsumableById(id: String): StaminaConsumableItem? = staminaById[id]
}
