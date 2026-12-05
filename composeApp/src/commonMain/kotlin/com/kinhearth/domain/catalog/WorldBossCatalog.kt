package com.kinhearth.domain.catalog

import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.BossChestReward
import com.aimfirststudios.walkrpg.domain.model.TribeWorldBoss
import com.kinhearth.ui.sprites.HasSprite
import com.kinhearth.ui.sprites.SpriteSpec
import kotlin.math.roundToLong

data class WorldBossTemplate(
    val bossKey: String,
    val bossName: String,
    val title: String,
    val element: PetElement,
    val icon: String,
    val baseHp: Long,
    val lore: String,
    val chestEggSpeciesKey: String,
) : HasSprite {
    override val sprite: SpriteSpec
        get() = SpriteSpec(
            resourceKey = "boss_$bossKey",
            frameCount = 4,
            frameWidthPx = 48,
            frameHeightPx = 48,
            fps = 5,
        )
}

object WorldBossCatalog {
    const val WEEK_DURATION_MILLIS: Long = 7L * 24L * 60L * 60L * 1_000L
    // Jan 5, 1970 00:00:00 UTC was a Monday (4 days after Unix epoch Thursday Jan 1, 1970)
    private const val MONDAY_EPOCH_OFFSET_MILLIS: Long = 4L * 24L * 60L * 60L * 1_000L

    val BlightbarkTreant = WorldBossTemplate(
        bossKey = "blightbark_treant",
        bossName = "Blightbark Treant",
        title = "Ancient Thorn-Heart",
        element = PetElement.TERRA,
        icon = "🌳",
        baseHp = 12_000L,
        lore = "A towering elderwood colossus corrupted by deep-forest mist.",
        chestEggSpeciesKey = PetSpeciesCatalog.BramblePup.speciesKey,
    )

    val MagmaWyrm = WorldBossTemplate(
        bossKey = "magma_wyrm",
        bossName = "Magma Wyrm",
        title = "Caldera Tyrant",
        element = PetElement.EMBER,
        icon = "🐉",
        baseHp = 14_000L,
        lore = "An ember-scaled serpent surfacing beneath smoldering quarry vents.",
        chestEggSpeciesKey = PetSpeciesCatalog.EmberNewt.speciesKey,
    )

    val FrostboundLeviathan = WorldBossTemplate(
        bossKey = "frostbound_leviathan",
        bossName = "Frostbound Leviathan",
        title = "Glacier Maw",
        element = PetElement.FROST,
        icon = "🐋",
        baseHp = 15_000L,
        lore = "A glacial titan whose frozen breath sweeps across the high ridges.",
        chestEggSpeciesKey = PetSpeciesCatalog.RimeFox.speciesKey,
    )

    val ObsidianColossus = WorldBossTemplate(
        bossKey = "obsidian_colossus",
        bossName = "Obsidian Colossus",
        title = "Shatterstone Sentinel",
        element = PetElement.EMBER,
        icon = "🗿",
        baseHp = 13_500L,
        lore = "A volcanic monolith awakening beneath the Ember Caldera's outer basalt rings.",
        chestEggSpeciesKey = PetSpeciesCatalog.ZephyrLynx.speciesKey,
    )

    val AstralEclipseOwl = WorldBossTemplate(
        bossKey = "astral_eclipse_owl",
        bossName = "Astral Eclipse Owl",
        title = "Starlight Sovereign",
        element = PetElement.ASTRAL,
        icon = "🦉",
        baseHp = 16_000L,
        lore = "A celestial raptor weaving astral illusions above the Crystal Cavern.",
        chestEggSpeciesKey = PetSpeciesCatalog.WispOwl.speciesKey,
    )

    val allBosses: List<WorldBossTemplate> = listOf(
        BlightbarkTreant,
        MagmaWyrm,
        FrostboundLeviathan,
        ObsidianColossus,
        AstralEclipseOwl,
    )

    fun weekIndexFor(nowEpochMillis: Long): Long {
        val shifted = nowEpochMillis - MONDAY_EPOCH_OFFSET_MILLIS
        return shifted.floorDiv(WEEK_DURATION_MILLIS)
    }

    fun currentWeekWindow(nowEpochMillis: Long): Pair<Long, Long> {
        val weekIdx = weekIndexFor(nowEpochMillis)
        val weekStart = MONDAY_EPOCH_OFFSET_MILLIS + (weekIdx * WEEK_DURATION_MILLIS)
        val weekEnd = weekStart + WEEK_DURATION_MILLIS
        return weekStart to weekEnd
    }

    fun templateForWeek(weekIndex: Long): WorldBossTemplate {
        val size = allBosses.size
        val idx = ((weekIndex % size) + size) % size
        return allBosses[idx.toInt()]
    }

    fun byKey(bossKey: String): WorldBossTemplate =
        allBosses.firstOrNull { it.bossKey.equals(bossKey.trim(), ignoreCase = true) }
            ?: BlightbarkTreant

    fun highestUnlockedTier(exploredHexes: List<ExploredHex>): Int =
        exploredHexes
            .filter { !it.isCitadel }
            .maxOfOrNull { it.tier }
            ?.coerceAtLeast(1)
            ?: 1

    fun scaledMaxHp(template: WorldBossTemplate, tier: Int): Long {
        val safeTier = tier.coerceAtLeast(1)
        val scale = 1.0 + (safeTier - 1) * 0.65
        return (template.baseHp.toDouble() * scale).roundToLong().coerceAtLeast(1_000L)
    }

    fun calculateBossDamage(
        steps: Long,
        combatPower: Int,
        actionsResolved: Int,
        overdriveActionsResolved: Int = 0,
    ): Long {
        if (steps <= 0L) return 0L
        val safePower = combatPower.coerceAtLeast(1).toLong()
        val actionDamage = safePower * actionsResolved.coerceAtLeast(0).toLong()
        val overdriveBonus = (safePower * overdriveActionsResolved.coerceAtLeast(0).toLong()) / 2L
        return steps + actionDamage + overdriveBonus
    }

    fun chestRewardFor(boss: TribeWorldBoss): BossChestReward {
        val tier = boss.tier.coerceAtLeast(1).toLong()
        val template = byKey(boss.bossKey)
        val eggInfo = PetSpeciesCatalog.infoFor(template.chestEggSpeciesKey)
        return BossChestReward(
            materials = mapOf(
                ItemKey.OAK_WOOD to 18L * tier,
                ItemKey.RIVER_STONE to 18L * tier,
                ItemKey.SUNBERRY to 10L * tier,
            ),
            bonusEggSpeciesKey = eggInfo.speciesKey,
            bonusEggDisplayName = eggInfo.displayName,
            xpBonus = 150L * tier,
        )
    }

    fun formatRemainingTime(remainingSeconds: Long): String {
        if (remainingSeconds <= 0L) return "Expired"
        val days = remainingSeconds / 86_400L
        val hours = (remainingSeconds % 86_400L) / 3_600L
        val minutes = (remainingSeconds % 3_600L) / 60L
        val seconds = remainingSeconds % 60L
        return when {
            days > 0L -> "${days}d ${hours}h"
            hours > 0L -> "${hours}h ${minutes}m"
            minutes > 0L -> "${minutes}m ${seconds}s"
            else -> "${seconds}s"
        }
    }
}
