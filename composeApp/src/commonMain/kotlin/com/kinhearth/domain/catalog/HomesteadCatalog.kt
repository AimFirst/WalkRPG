package com.kinhearth.domain.catalog

import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.PlayerLoadout
import com.aimfirststudios.walkrpg.domain.model.PlayerSkillsMap
import com.aimfirststudios.walkrpg.domain.model.TribeActivityEvent
import com.aimfirststudios.walkrpg.domain.model.TribeMembership
import com.aimfirststudios.walkrpg.domain.model.TribePetWithCustody
import com.aimfirststudios.walkrpg.domain.model.TribeWorldBoss
import com.kinhearth.ui.sprites.HasSprite
import com.kinhearth.ui.sprites.SpriteSpec
import com.kinhearth.ui.sprites.VillagePropSprites

data class CabinTierInfo(
    val tier: Int,
    val title: String,
    val maxTrophies: Int,
    val description: String,
    val upgradeCosts: Map<ItemKey, Long>,
) : HasSprite {
    override val sprite: SpriteSpec
        get() = VillagePropSprites.homesteadCabin(tier)
}

data class HomesteadTrophy(
    val key: String,
    val displayName: String,
    val icon: String,
    val unlockRequirement: String,
) : HasSprite {
    override val sprite: SpriteSpec
        get() = SpriteSpec(
            resourceKey = "trophy_$key",
            frameCount = 1,
            frameWidthPx = 16,
            frameHeightPx = 16,
            fps = 1,
        )
}

object HomesteadCatalog {
    const val MAX_CABIN_TIER: Int = 5

    val cabinTiers: List<CabinTierInfo> = listOf(
        CabinTierInfo(
            tier = 1,
            title = "Trailblazer Tent",
            maxTrophies = 2,
            description = "A cozy canvas camp beside the Citadel hearth with space for 2 trophies.",
            upgradeCosts = emptyMap(),
        ),
        CabinTierInfo(
            tier = 2,
            title = "Timber Cabin",
            maxTrophies = 3,
            description = "Hand-hewn oak walls and a porch lantern supporting 3 trophy pedestals.",
            upgradeCosts = mapOf(ItemKey.OAK_WOOD to 15L, ItemKey.RIVER_STONE to 10L),
        ),
        CabinTierInfo(
            tier = 3,
            title = "Hearthstone Lodge",
            maxTrophies = 4,
            description = "Warm stone chimney lodge with curling hearth smoke and 4 trophy mounts.",
            upgradeCosts = mapOf(ItemKey.OAK_WOOD to 30L, ItemKey.RIVER_STONE to 24L, ItemKey.SUNBERRY to 10L),
        ),
        CabinTierInfo(
            tier = 4,
            title = "Elderwood Manor",
            maxTrophies = 5,
            description = "Twin-gabled woodland hall flying Tribe banners and displaying 5 trophies.",
            upgradeCosts = mapOf(ItemKey.OAK_WOOD to 55L, ItemKey.RIVER_STONE to 42L, ItemKey.SUNBERRY to 20L),
        ),
        CabinTierInfo(
            tier = 5,
            title = "Starlit Sanctuary Hall",
            maxTrophies = 6,
            description = "Astral-roofed homestead sanctuary showcasing all 6 Kinhearth trophies.",
            upgradeCosts = mapOf(ItemKey.OAK_WOOD to 90L, ItemKey.RIVER_STONE to 70L, ItemKey.SUNBERRY to 35L),
        ),
    )

    val allTrophies: List<HomesteadTrophy> = listOf(
        HomesteadTrophy(
            key = "world_boss_slayer_banner",
            displayName = "World Boss Slayer Banner",
            icon = "🏴",
            unlockRequirement = "Defeat a Weekly World Boss or claim a Boss Chest.",
        ),
        HomesteadTrophy(
            key = "master_forager_wreath",
            displayName = "Master Forager Wreath",
            icon = "🌿",
            unlockRequirement = "Reach Herbalism or Woodcutting Lv. 3+ (or Hero Lv. 3+).",
        ),
        HomesteadTrophy(
            key = "guardian_hatcher_statue",
            displayName = "Guardian Hatcher Statue",
            icon = "🗿",
            unlockRequirement = "Raise any Tribe companion to Adult stage (Lv. 20+) or unlock Beast-Taming Lv. 3+.",
        ),
        HomesteadTrophy(
            key = "frontier_trailblazer_compass",
            displayName = "Frontier Trailblazer Compass",
            icon = "🧭",
            unlockRequirement = "Contribute 1,000+ Scouting steps or unlock a Tier II+ hex.",
        ),
        HomesteadTrophy(
            key = "master_artisan_anvil",
            displayName = "Master Artisan Anvil",
            icon = "⚒️",
            unlockRequirement = "Equip crafted gear or reach Crafting Lv. 2+.",
        ),
        HomesteadTrophy(
            key = "hearth_generosity_lantern",
            displayName = "Hearth Generosity Lantern",
            icon = "🏮",
            unlockRequirement = "Send a Tribe Gift or log a Tribe milestone.",
        ),
    )

    private val trophyByKey: Map<String, HomesteadTrophy> = allTrophies.associateBy { it.key }

    fun tierInfo(tier: Int): CabinTierInfo =
        cabinTiers.firstOrNull { it.tier == tier.coerceIn(1, MAX_CABIN_TIER) } ?: cabinTiers.first()

    fun maxTrophiesForTier(tier: Int): Int = tierInfo(tier).maxTrophies

    fun upgradeCost(currentTier: Int): Map<ItemKey, Long>? {
        val nextTier = currentTier + 1
        if (nextTier > MAX_CABIN_TIER) return null
        return tierInfo(nextTier).upgradeCosts
    }

    fun trophyByKey(key: String): HomesteadTrophy? = trophyByKey[key]

    fun unlockedTrophyKeys(
        player: Player,
        skills: PlayerSkillsMap,
        loadout: PlayerLoadout,
        membership: TribeMembership?,
        tribePets: List<TribePetWithCustody>,
        exploredHexes: List<ExploredHex>,
        activeWorldBoss: TribeWorldBoss?,
        activityFeed: List<TribeActivityEvent>,
    ): Set<String> = buildSet {
        val bossDefeated = activeWorldBoss?.defeated == true ||
            activeWorldBoss?.hasClaimedReward(player.id) == true ||
            activityFeed.any { it.eventType == "boss_defeated" }
        if (bossDefeated) {
            add("world_boss_slayer_banner")
        }

        if (
            skills.levelOf(SkillType.HERBALISM) >= 3 ||
            skills.levelOf(SkillType.WOODCUTTING) >= 3 ||
            player.level >= 3
        ) {
            add("master_forager_wreath")
        }

        val hasAdultPet = tribePets.any { it.pet.stage.name == "ADULT" } ||
            skills.levelOf(SkillType.BEAST_TAMING) >= 3
        if (hasAdultPet) {
            add("guardian_hatcher_statue")
        }

        val hasTierTwoHex = exploredHexes.any { it.tier >= 2 }
        if ((membership?.contributedScoutingSteps ?: 0L) >= 1_000L || hasTierTwoHex) {
            add("frontier_trailblazer_compass")
        }

        if (loadout.equipped.isNotEmpty() || skills.levelOf(SkillType.CRAFTING) >= 2) {
            add("master_artisan_anvil")
        }

        val hasGiftedOrLogged = activityFeed.any {
            it.actorPlayerId == player.id && (it.eventType == "gift_sent" || it.eventType == "homestead_upgraded")
        }
        if (hasGiftedOrLogged || (membership?.contributedScoutingSteps ?: 0L) >= 500L) {
            add("hearth_generosity_lantern")
        }
    }
}
