package com.kinhearth.domain.catalog

import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.kinhearth.ui.sprites.HasSprite
import com.kinhearth.ui.sprites.SpriteSpec

/**
 * Data-driven definition for a harvestable biome resource node.
 * Frame 0 represents the intact node; Frame 1 represents the harvested/wobble state.
 */
data class ResourceNodeDefinition(
    val nodeKey: String,
    val displayName: String,
    val shortBadge: String,
    val biome: HexBiome,
    val primaryItem: ItemKey,
    val dropLabel: String,
    val description: String,
    override val sprite: SpriteSpec = SpriteSpec(
        resourceKey = nodeKey,
        frameCount = 2,
        frameWidthPx = 32,
        frameHeightPx = 32,
        fps = 2,
    ),
) : HasSprite

/**
 * Catalog of biome harvest nodes rendered along the Adventure Strip.
 */
object ResourceNodeCatalog {
    val OakTree = ResourceNodeDefinition(
        nodeKey = "node_oak_tree",
        displayName = "Oak Tree",
        shortBadge = "WOOD",
        biome = HexBiome.WHISPERING_WOODS,
        primaryItem = ItemKey.OAK_WOOD,
        dropLabel = "Oak Wood",
        description = "Sturdy woodland oak ready to be felled for Tribe timber.",
    )

    val RiverBoulder = ResourceNodeDefinition(
        nodeKey = "node_river_boulder",
        displayName = "River Boulder",
        shortBadge = "ORE",
        biome = HexBiome.MOSSY_QUARRY,
        primaryItem = ItemKey.RIVER_STONE,
        dropLabel = "River Stone",
        description = "Moss-draped quarry stone yielding dense building rock.",
    )

    val SunberryBush = ResourceNodeDefinition(
        nodeKey = "node_sunberry_bush",
        displayName = "Sunberry Bush",
        shortBadge = "BERRY",
        biome = HexBiome.MISTY_BOG,
        primaryItem = ItemKey.SUNBERRY,
        dropLabel = "Sunberry",
        description = "Marshland shrub bursting with sweet golden Sunberries.",
    )

    val CrystalVein = ResourceNodeDefinition(
        nodeKey = "node_crystal_vein",
        displayName = "Crystal Vein",
        shortBadge = "GEM",
        biome = HexBiome.CRYSTAL_CAVERN,
        primaryItem = ItemKey.RIVER_STONE,
        dropLabel = "River Stone",
        description = "Luminous subterranean mineral seam pulsing with starlight.",
    )

    val FrostHerb = ResourceNodeDefinition(
        nodeKey = "node_frost_herb",
        displayName = "Frost Herb",
        shortBadge = "HERB",
        biome = HexBiome.FROSTPEAK_RIDGE,
        primaryItem = ItemKey.SUNBERRY,
        dropLabel = "Sunberry",
        description = "Resilient alpine flora thriving along frozen ridge crags.",
    )

    val IronVein = ResourceNodeDefinition(
        nodeKey = "node_iron_vein",
        displayName = "Iron Ore Vein",
        shortBadge = "IRON",
        biome = HexBiome.MOSSY_QUARRY,
        primaryItem = ItemKey.IRON_ORE,
        dropLabel = "Iron Ore",
        description = "Metallic ore seam rich in forgeable iron.",
    )

    val MagmaVent = ResourceNodeDefinition(
        nodeKey = "node_magma_vent",
        displayName = "Magma Slag Vent",
        shortBadge = "EMBER",
        biome = HexBiome.EMBER_CALDERA,
        primaryItem = ItemKey.IRON_ORE,
        dropLabel = "Iron Ore",
        description = "Smoldering volcanic fissure crusted with tempered caldera iron and obsidian.",
    )

    val AstralObelisk = ResourceNodeDefinition(
        nodeKey = "node_astral_obelisk",
        displayName = "Astral Obelisk",
        shortBadge = "ASTRAL",
        biome = HexBiome.ASTRAL_SANCTUM,
        primaryItem = ItemKey.SUNBERRY,
        dropLabel = "Sunberry",
        description = "Starlit monolith radiating celestial dew and rare astral blossoms.",
    )

    val all: List<ResourceNodeDefinition> = listOf(
        OakTree,
        RiverBoulder,
        SunberryBush,
        CrystalVein,
        FrostHerb,
        IronVein,
        MagmaVent,
        AstralObelisk,
    )

    fun byBiome(biome: HexBiome): ResourceNodeDefinition? =
        all.firstOrNull { it.biome == biome }

    fun forItem(item: ItemKey, biome: HexBiome): ResourceNodeDefinition? =
        all.firstOrNull { it.biome == biome && it.primaryItem == item }
            ?: all.firstOrNull { it.primaryItem == item }

    fun byKey(nodeKey: String): ResourceNodeDefinition? =
        all.firstOrNull { it.nodeKey.equals(nodeKey.trim(), ignoreCase = true) }

    fun bySpriteKey(resourceKey: String): ResourceNodeDefinition? =
        all.firstOrNull { it.sprite.resourceKey.equals(resourceKey.trim(), ignoreCase = true) }
}
