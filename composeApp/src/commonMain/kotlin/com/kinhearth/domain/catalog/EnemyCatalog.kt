package com.kinhearth.domain.catalog

import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.kinhearth.ui.sprites.HasSprite

/**
 * Unified data-driven catalog facade over biome monsters and weekly World Bosses.
 */
object EnemyCatalog {
    val monsters: List<MonsterDefinition>
        get() = MonsterCatalog.all

    val worldBosses: List<WorldBossTemplate>
        get() = WorldBossCatalog.allBosses

    val all: List<HasSprite>
        get() = monsters + worldBosses

    fun monstersForBiome(biome: HexBiome): List<MonsterDefinition> =
        MonsterCatalog.byBiome(biome)

    fun primaryMonsterForBiome(biome: HexBiome): MonsterDefinition? =
        monstersForBiome(biome).firstOrNull()

    fun monsterByKey(monsterKey: String): MonsterDefinition? =
        MonsterCatalog.byKey(monsterKey)

    fun worldBossByKey(bossKey: String): WorldBossTemplate =
        WorldBossCatalog.byKey(bossKey)

    fun bySpriteKey(resourceKey: String): HasSprite? =
        all.firstOrNull { it.sprite.resourceKey.equals(resourceKey.trim(), ignoreCase = true) }
}
