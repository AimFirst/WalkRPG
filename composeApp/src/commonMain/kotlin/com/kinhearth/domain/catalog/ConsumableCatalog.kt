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

    private val treatsById: Map<String, PetTreatItem> = allTreats.associateBy { it.id }

    fun byId(id: String): PetTreatItem? = treatsById[id]
}
