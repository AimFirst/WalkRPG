package com.kinhearth.domain.catalog

import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.kinhearth.ui.sprites.HasSprite
import com.kinhearth.ui.sprites.SpriteSpec

data class MonsterDefinition(
    val monsterKey: String,
    val displayName: String,
    val biome: HexBiome,
    val element: PetElement,
    val basePower: Int,
    val description: String,
    override val sprite: SpriteSpec = SpriteSpec(
        resourceKey = "monster_$monsterKey",
        frameCount = 4,
        frameWidthPx = 32,
        frameHeightPx = 32,
        fps = 6,
    ),
) : HasSprite

object MonsterCatalog {
    val TimberWolf = MonsterDefinition(
        monsterKey = "timber_wolf",
        displayName = "Timber Wolf",
        biome = HexBiome.WHISPERING_WOODS,
        element = PetElement.MOSS,
        basePower = 14,
        description = "Swift woodland pack-hunter prowling sunlit oak clearings.",
    )

    val BrambleSprite = MonsterDefinition(
        monsterKey = "bramble_sprite",
        displayName = "Bramble Sprite",
        biome = HexBiome.WHISPERING_WOODS,
        element = PetElement.MOSS,
        basePower = 12,
        description = "Thorny forest spirit guarding dense Sunberry thickets.",
    )

    val PebbleGolem = MonsterDefinition(
        monsterKey = "pebble_golem",
        displayName = "Pebble Golem",
        biome = HexBiome.MOSSY_QUARRY,
        element = PetElement.STONE,
        basePower = 18,
        description = "Animated river-stone construct lumbering across quarry ledges.",
    )

    val BogfangHound = MonsterDefinition(
        monsterKey = "bogfang_hound",
        displayName = "Bogfang Hound",
        biome = HexBiome.MISTY_BOG,
        element = PetElement.FLAME,
        basePower = 22,
        description = "Mist-prowling marsh stalker weak to hearth-flame companions.",
    )

    val PrismGolem = MonsterDefinition(
        monsterKey = "prism_golem",
        displayName = "Prism Golem",
        biome = HexBiome.CRYSTAL_CAVERN,
        element = PetElement.ASTRAL,
        basePower = 28,
        description = "Subterranean geode sentinel refracting cavern starlight.",
    )

    val FrostfangStalker = MonsterDefinition(
        monsterKey = "frostfang_stalker",
        displayName = "Frostfang Stalker",
        biome = HexBiome.FROSTPEAK_RIDGE,
        element = PetElement.FROST,
        basePower = 32,
        description = "Glacial ridge predator clad in jagged rime-ice.",
    )

    val all: List<MonsterDefinition> = listOf(
        TimberWolf,
        BrambleSprite,
        PebbleGolem,
        BogfangHound,
        PrismGolem,
        FrostfangStalker,
    )

    fun byBiome(biome: HexBiome): List<MonsterDefinition> =
        all.filter { it.biome == biome }
}
