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
        resourceKey = "enemy_$monsterKey",
        frameCount = 4,
        frameWidthPx = 32,
        frameHeightPx = 32,
        fps = 6,
    ),
) : HasSprite

object MonsterCatalog {
    val ThornSlime = MonsterDefinition(
        monsterKey = "thorn_slime",
        displayName = "Thorn Slime",
        biome = HexBiome.WHISPERING_WOODS,
        element = PetElement.TERRA,
        basePower = 12,
        description = "Bouncy briar-spined ooze lurking along sunlit forest trails.",
    )

    val TimberWolf = MonsterDefinition(
        monsterKey = "timber_wolf",
        displayName = "Timber Wolf",
        biome = HexBiome.WHISPERING_WOODS,
        element = PetElement.TERRA,
        basePower = 14,
        description = "Swift woodland pack-hunter prowling sunlit oak clearings.",
    )

    val BrambleSprite = MonsterDefinition(
        monsterKey = "bramble_sprite",
        displayName = "Bramble Sprite",
        biome = HexBiome.WHISPERING_WOODS,
        element = PetElement.TERRA,
        basePower = 12,
        description = "Thorny forest spirit guarding dense Sunberry thickets.",
    )

    val StoneGolem = MonsterDefinition(
        monsterKey = "stone_golem",
        displayName = "Stone Golem",
        biome = HexBiome.MOSSY_QUARRY,
        element = PetElement.TERRA,
        basePower = 18,
        description = "Rune-bound granite guardian stomping along mossy quarry terraces.",
    )

    val PebbleGolem = MonsterDefinition(
        monsterKey = "pebble_golem",
        displayName = "Pebble Golem",
        biome = HexBiome.MOSSY_QUARRY,
        element = PetElement.TERRA,
        basePower = 18,
        description = "Animated river-stone construct lumbering across quarry ledges.",
    )

    val BogWisp = MonsterDefinition(
        monsterKey = "bog_wisp",
        displayName = "Bog Wisp",
        biome = HexBiome.MISTY_BOG,
        element = PetElement.GALE,
        basePower = 21,
        description = "Gale-borne marsh phantom drifting above steaming reed beds.",
    )

    val BogfangHound = MonsterDefinition(
        monsterKey = "bogfang_hound",
        displayName = "Bogfang Hound",
        biome = HexBiome.MISTY_BOG,
        element = PetElement.GALE,
        basePower = 22,
        description = "Mist-prowling marsh stalker weak to frost companions.",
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

    val MagmaHound = MonsterDefinition(
        monsterKey = "magma_hound",
        displayName = "Caldera Hellhound",
        biome = HexBiome.EMBER_CALDERA,
        element = PetElement.EMBER,
        basePower = 38,
        description = "Volcanic cinder-beast prowling molten basalt vents in the Ember Caldera.",
    )

    val AstralWraith = MonsterDefinition(
        monsterKey = "astral_wraith",
        displayName = "Astral Wraith",
        biome = HexBiome.ASTRAL_SANCTUM,
        element = PetElement.ASTRAL,
        basePower = 45,
        description = "Star-woven phantom patrolling the high shrines of the Astral Sanctum.",
    )

    val all: List<MonsterDefinition> = listOf(
        ThornSlime,
        TimberWolf,
        BrambleSprite,
        StoneGolem,
        PebbleGolem,
        BogWisp,
        BogfangHound,
        PrismGolem,
        FrostfangStalker,
        MagmaHound,
        AstralWraith,
    )

    fun byBiome(biome: HexBiome): List<MonsterDefinition> =
        all.filter { it.biome == biome }

    fun byKey(monsterKey: String): MonsterDefinition? =
        all.firstOrNull { it.monsterKey.equals(monsterKey.trim(), ignoreCase = true) }
}
