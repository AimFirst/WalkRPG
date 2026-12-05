package com.kinhearth.domain.catalog

import com.kinhearth.ui.sprites.SpriteSpec

/**
 * Craftable Elemental Runes that socket into Tier 3–5 equipment (1 socket at T3–T4, 2 sockets at T5).
 */
sealed class ElementalRuneItem(
    override val id: String,
    override val displayName: String,
    override val description: String,
    val element: PetElement,
    val tier: Int,
    val stats: EquipmentStats,
) : ItemDefinition {
    override val sprite: SpriteSpec
        get() = SpriteSpec(
            resourceKey = "item_$id",
            frameCount = 2,
            frameWidthPx = 24,
            frameHeightPx = 24,
            fps = 2,
        )

    data object TerraBastionRune : ElementalRuneItem(
        id = "rune_terra",
        displayName = "Terra Bastion Rune",
        description = "Carved earth-ward rune boosting Defense, Max HP, and Terra gathering.",
        element = PetElement.TERRA,
        tier = 3,
        stats = EquipmentStats(
            defense = 6,
            maxHpBonus = 35,
            woodcuttingYieldBonusPct = 0.08,
            miningYieldBonusPct = 0.08,
        ),
    )

    data object FroststrideRune : ElementalRuneItem(
        id = "rune_frost",
        displayName = "Froststride Rune",
        description = "Glacial sigil accelerating expedition stride, Foraging yield, and Crit chance.",
        element = PetElement.FROST,
        tier = 3,
        stats = EquipmentStats(
            stepsPerActionReduction = 2,
            foragingYieldBonusPct = 0.08,
            critRareDropChanceBonus = 0.05,
        ),
    )

    data object EmberfuryRune : ElementalRuneItem(
        id = "rune_ember",
        displayName = "Emberfury Rune",
        description = "Volcanic caldera rune surging Attack, Beast damage, and Critical strikes.",
        element = PetElement.EMBER,
        tier = 4,
        stats = EquipmentStats(
            attack = 10,
            beastDamageBonusPct = 0.12,
            critRareDropChanceBonus = 0.04,
        ),
    )

    data object GaleflowRune : ElementalRuneItem(
        id = "rune_gale",
        displayName = "Galeflow Rune",
        description = "Tempest-etched rune hastening trail stride, Loot Capacity, and Pet Bond XP.",
        element = PetElement.GALE,
        tier = 4,
        stats = EquipmentStats(
            stepsPerActionReduction = 3,
            lootCapacityBonusPct = 0.10,
            petXpBonusPct = 0.12,
        ),
    )

    data object AstralSovereignRune : ElementalRuneItem(
        id = "rune_astral",
        displayName = "Astral Sovereign Rune",
        description = "Apex starlight rune amplifying Might, Defense, Crit/Rare drops, and Bond XP.",
        element = PetElement.ASTRAL,
        tier = 5,
        stats = EquipmentStats(
            attack = 12,
            defense = 10,
            critRareDropChanceBonus = 0.10,
            petXpBonusPct = 0.15,
        ),
    )
}

object RuneCatalog {
    val all: List<ElementalRuneItem> = listOf(
        ElementalRuneItem.TerraBastionRune,
        ElementalRuneItem.FroststrideRune,
        ElementalRuneItem.EmberfuryRune,
        ElementalRuneItem.GaleflowRune,
        ElementalRuneItem.AstralSovereignRune,
    )

    private val byIdMap: Map<String, ElementalRuneItem> = all.associateBy { it.id }
    private val byElementMap: Map<PetElement, ElementalRuneItem> = all.associateBy { it.element }

    fun byId(id: String): ElementalRuneItem? = byIdMap[id.trim().lowercase()]

    fun byElement(element: PetElement): ElementalRuneItem = byElementMap.getValue(element)
}
