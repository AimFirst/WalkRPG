package com.kinhearth.domain.catalog

import com.aimfirststudios.walkrpg.domain.engine.HexMasteryRules
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.PlayerArenaProgress
import com.kinhearth.ui.sprites.HasSprite
import com.kinhearth.ui.sprites.SpriteSpec

data class BountyContractDefinition(
    val contractId: String,
    val slotIndex: Int,
    val title: String,
    val tier: Int,
    val monster: MonsterDefinition,
    val baseHp: Int,
    val hpPerLevel: Int,
    val baseAttack: Int,
    val attackPerLevel: Int,
    val baseDefense: Int,
    val defensePerLevel: Int,
) : HasSprite {
    override val sprite: SpriteSpec
        get() = monster.sprite

    val element: PetElement
        get() = monster.element

    fun maxHpAtLevel(level: Int): Int {
        val safeLv = level.coerceAtLeast(1)
        return baseHp + (safeLv - 1) * hpPerLevel
    }

    fun attackAtLevel(level: Int): Int {
        val safeLv = level.coerceAtLeast(1)
        return baseAttack + (safeLv - 1) * attackPerLevel
    }

    fun defenseAtLevel(level: Int): Int {
        val safeLv = level.coerceAtLeast(1)
        return baseDefense + (safeLv - 1) * defensePerLevel
    }

    fun trophyRewardAtLevel(level: Int): Pair<ArenaRewardItem, Long> {
        val safeLv = level.coerceAtLeast(1)
        val trophy = ArenaRewardCatalog.trophyForTier(tier)
        val qty = 1L + ((safeLv - 1) / 3).toLong()
        return trophy to qty
    }

    fun renownRewardAtLevel(level: Int): Long {
        val safeLv = level.coerceAtLeast(1)
        return (tier * 2L) + (safeLv - 1).toLong()
    }

    fun playerXpAtLevel(level: Int): Long {
        val safeLv = level.coerceAtLeast(1)
        return (40L * tier.toLong()) + (safeLv - 1).toLong() * 20L
    }

    fun combatSkillXpAtLevel(level: Int): Long {
        val safeLv = level.coerceAtLeast(1)
        return (28L * tier.toLong()) + (safeLv - 1).toLong() * 14L
    }
}

data class ApexWardenDefinition(
    val wardenKey: String,
    val tier: Int,
    val bossTemplate: WorldBossTemplate,
    val baseHp: Int,
    val hpPerLevel: Int,
    val baseAttack: Int,
    val attackPerLevel: Int,
    val baseDefense: Int,
    val defensePerLevel: Int,
) : HasSprite {
    override val sprite: SpriteSpec
        get() = bossTemplate.sprite

    val displayName: String
        get() = bossTemplate.bossName

    val title: String
        get() = bossTemplate.title

    val element: PetElement
        get() = bossTemplate.element

    val lore: String
        get() = bossTemplate.lore

    fun maxHpAtLevel(level: Int): Int {
        val safeLv = level.coerceAtLeast(1)
        return baseHp + (safeLv - 1) * hpPerLevel
    }

    fun attackAtLevel(level: Int): Int {
        val safeLv = level.coerceAtLeast(1)
        return baseAttack + (safeLv - 1) * attackPerLevel
    }

    fun defenseAtLevel(level: Int): Int {
        val safeLv = level.coerceAtLeast(1)
        return baseDefense + (safeLv - 1) * defensePerLevel
    }

    fun wardenChestLoot(level: Int): Map<String, Long> {
        val safeLv = level.coerceAtLeast(1).toLong()
        val shardQty = tier.toLong() + safeLv
        val renownQty = (tier.toLong() * 4L) + (safeLv * 2L)
        val matScale = tier.toLong() + (safeLv - 1L)
        val trophy = ArenaRewardCatalog.trophyForTier(tier)
        val essence = ProgressionMaterialCatalog.essenceForTier(tier)
        return linkedMapOf<String, Long>(
            ArenaRewardItem.StarlightShard.id to shardQty,
            trophy.id to 2L + (safeLv / 2L),
            ArenaRewardItem.HunterRenown.id to renownQty,
            ItemKey.OAK_WOOD.dbKey to 12L * matScale,
            ItemKey.RIVER_STONE.dbKey to 12L * matScale,
            ItemKey.SUNBERRY.dbKey to 8L * matScale,
        ).apply {
            if (essence != null) {
                put(essence.id, 2L + safeLv)
            }
        }
    }

    fun wardenDefeatXp(level: Int): Long {
        val safeLv = level.coerceAtLeast(1).toLong()
        return (120L * tier.toLong()) + (safeLv - 1L) * 45L
    }

    fun wardenDefeatCombatXp(level: Int): Long {
        val safeLv = level.coerceAtLeast(1).toLong()
        return (75L * tier.toLong()) + (safeLv - 1L) * 30L
    }
}

object ArenaCatalog {
    val bountyContracts: List<BountyContractDefinition> = listOf(
        BountyContractDefinition(
            contractId = "bounty_whispering_woods",
            slotIndex = 1,
            title = "Woodland Pack Stalker",
            tier = 1,
            monster = MonsterCatalog.TimberWolf,
            baseHp = 85,
            hpPerLevel = 40,
            baseAttack = 11,
            attackPerLevel = 4,
            baseDefense = 4,
            defensePerLevel = 2,
        ),
        BountyContractDefinition(
            contractId = "bounty_mossy_quarry",
            slotIndex = 2,
            title = "Quarry Monolith",
            tier = 2,
            monster = MonsterCatalog.StoneGolem,
            baseHp = 135,
            hpPerLevel = 55,
            baseAttack = 16,
            attackPerLevel = 5,
            baseDefense = 7,
            defensePerLevel = 3,
        ),
        BountyContractDefinition(
            contractId = "bounty_frostpeak_ridge",
            slotIndex = 3,
            title = "Glacial Ridge Predator",
            tier = 3,
            monster = MonsterCatalog.FrostfangStalker,
            baseHp = 185,
            hpPerLevel = 70,
            baseAttack = 22,
            attackPerLevel = 6,
            baseDefense = 10,
            defensePerLevel = 3,
        ),
        BountyContractDefinition(
            contractId = "bounty_ember_caldera",
            slotIndex = 4,
            title = "Caldera Cinder Pack",
            tier = 4,
            monster = MonsterCatalog.MagmaHound,
            baseHp = 250,
            hpPerLevel = 90,
            baseAttack = 28,
            attackPerLevel = 7,
            baseDefense = 13,
            defensePerLevel = 4,
        ),
        BountyContractDefinition(
            contractId = "bounty_astral_sanctum",
            slotIndex = 5,
            title = "Sanctum Star-Phantom",
            tier = 5,
            monster = MonsterCatalog.AstralWraith,
            baseHp = 330,
            hpPerLevel = 115,
            baseAttack = 35,
            attackPerLevel = 8,
            baseDefense = 16,
            defensePerLevel = 5,
        ),
    )

    val apexWardens: List<ApexWardenDefinition> = listOf(
        ApexWardenDefinition(
            wardenKey = WorldBossCatalog.BlightbarkTreant.bossKey,
            tier = 1,
            bossTemplate = WorldBossCatalog.BlightbarkTreant,
            baseHp = 320,
            hpPerLevel = 160,
            baseAttack = 16,
            attackPerLevel = 4,
            baseDefense = 8,
            defensePerLevel = 2,
        ),
        ApexWardenDefinition(
            wardenKey = WorldBossCatalog.MagmaWyrm.bossKey,
            tier = 2,
            bossTemplate = WorldBossCatalog.MagmaWyrm,
            baseHp = 540,
            hpPerLevel = 240,
            baseAttack = 23,
            attackPerLevel = 5,
            baseDefense = 12,
            defensePerLevel = 3,
        ),
        ApexWardenDefinition(
            wardenKey = WorldBossCatalog.FrostboundLeviathan.bossKey,
            tier = 3,
            bossTemplate = WorldBossCatalog.FrostboundLeviathan,
            baseHp = 820,
            hpPerLevel = 340,
            baseAttack = 31,
            attackPerLevel = 6,
            baseDefense = 16,
            defensePerLevel = 4,
        ),
        ApexWardenDefinition(
            wardenKey = WorldBossCatalog.ObsidianColossus.bossKey,
            tier = 4,
            bossTemplate = WorldBossCatalog.ObsidianColossus,
            baseHp = 1_150,
            hpPerLevel = 450,
            baseAttack = 38,
            attackPerLevel = 7,
            baseDefense = 20,
            defensePerLevel = 4,
        ),
        ApexWardenDefinition(
            wardenKey = WorldBossCatalog.AstralEclipseOwl.bossKey,
            tier = 5,
            bossTemplate = WorldBossCatalog.AstralEclipseOwl,
            baseHp = 1_500,
            hpPerLevel = 580,
            baseAttack = 45,
            attackPerLevel = 8,
            baseDefense = 24,
            defensePerLevel = 5,
        ),
    )

    private val bountiesById = bountyContracts.associateBy { it.contractId }
    private val wardensByKey = apexWardens.associateBy { it.wardenKey }

    fun bountyById(contractId: String): BountyContractDefinition? = bountiesById[contractId]

    fun wardenByKey(wardenKey: String): ApexWardenDefinition? = wardensByKey[wardenKey]
}

object ArenaProgressRules {
    fun isWardenUnlocked(
        tier: Int,
        exploredHexes: List<ExploredHex>,
    ): Boolean = exploredHexes.any { hex ->
        !hex.isCitadel &&
            hex.tier == tier &&
            hex.effectiveMasteryStars >= HexMasteryRules.MAX_STARS
    }

    fun bestMasteryStarsForTier(
        tier: Int,
        exploredHexes: List<ExploredHex>,
    ): Int = exploredHexes
        .filter { !it.isCitadel && it.tier == tier }
        .maxOfOrNull { it.effectiveMasteryStars }
        ?: 0

    fun canChallengeBountyLevel(
        progress: PlayerArenaProgress,
        contractId: String,
        requestedLevel: Int,
    ): Boolean = requestedLevel in 1..progress.maxUnlockedLevelFor(contractId)
}
