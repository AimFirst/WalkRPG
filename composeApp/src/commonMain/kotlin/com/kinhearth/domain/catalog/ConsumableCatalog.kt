package com.kinhearth.domain.catalog

sealed class PetTreatItem(
    val id: String,
    val displayName: String,
    val description: String,
    val baseBondXp: Long,
    val beastTamingXp: Long,
) {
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
}

sealed class HealingPotionItem(
    val id: String,
    val displayName: String,
    val description: String,
    val healPercent: Int,
    val tier: Int,
) {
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

object ConsumableCatalog {
    val allTreats: List<PetTreatItem> = listOf(
        PetTreatItem.RawSunberry,
        PetTreatItem.SunberryTart,
        PetTreatItem.AmberNectarTreat,
    )

    val craftedTreats: List<PetTreatItem> = listOf(
        PetTreatItem.SunberryTart,
        PetTreatItem.AmberNectarTreat,
    )

    val allPotions: List<HealingPotionItem> = listOf(
        HealingPotionItem.HealingDraught,
        HealingPotionItem.GreaterElixir,
    )

    private val treatsById: Map<String, PetTreatItem> = allTreats.associateBy { it.id }
    private val potionsById: Map<String, HealingPotionItem> = allPotions.associateBy { it.id }

    fun byId(id: String): PetTreatItem? = treatsById[id]

    fun potionById(id: String): HealingPotionItem? = potionsById[id]

    fun nextAvailablePotion(quantities: Map<String, Long>): HealingPotionItem? =
        allPotions.firstOrNull { (quantities[it.id] ?: 0L) > 0L }
}
