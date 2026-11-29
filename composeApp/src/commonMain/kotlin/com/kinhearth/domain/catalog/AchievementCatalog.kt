package com.kinhearth.domain.catalog

import com.aimfirststudios.walkrpg.domain.model.UnlockedAchievement
import com.kinhearth.ui.sprites.HasSprite
import com.kinhearth.ui.sprites.SpriteSpec
import kotlin.math.roundToInt

enum class AchievementScope(
    val dbKey: String,
    val displayName: String,
) {
    PLAYER("player", "Personal"),
    TRIBE("tribe", "Tribe");

    companion object {
        fun fromDbKey(raw: String): AchievementScope? =
            entries.firstOrNull { it.dbKey == raw }
    }
}

enum class AchievementTier(
    val tierNumber: Int,
    val displayName: String,
    val numeral: String,
) {
    BRONZE(1, "Bronze", "I"),
    SILVER(2, "Silver", "II"),
    GOLD(3, "Gold", "III"),
    MYTHIC(4, "Mythic", "IV");

    companion object {
        fun fromTierNumber(tier: Int): AchievementTier? =
            entries.firstOrNull { it.tierNumber == tier }
    }
}

enum class AchievementMetric {
    STEPS_WALKED,
    EGGS_HATCHED,
    ITEMS_CRAFTED,
    MONSTERS_DEFEATED,
    HEXES_UNLOCKED,
    WORLD_BOSSES_DEFEATED,
    FUSION_SPECIES_DISCOVERED,
}

enum class PermanentStatBonusType(val label: String) {
    RESOURCE_YIELD_PCT("Resource Yield"),
    RARE_EGG_CHANCE_PCT("Rare Egg Chance"),
    CRAFT_DURATION_REDUCTION_PCT("Craft Speed"),
    COMBAT_ATTACK_PCT("Combat Attack"),
    SCOUTING_GAIN_PCT("Scouting Gain"),
    WORLD_BOSS_DAMAGE_PCT("World Boss Damage"),
    PET_BOND_XP_PCT("Pet Bond XP"),
}

data class AchievementTierSpec(
    val tier: AchievementTier,
    val threshold: Long,
    val bonusValue: Double,
    val bonusLabel: String,
)

data class AchievementDefinition(
    val key: String,
    val scope: AchievementScope,
    val title: String,
    val description: String,
    val metric: AchievementMetric,
    val bonusType: PermanentStatBonusType,
    val tiers: List<AchievementTierSpec>,
    val icon: String,
) : HasSprite {
    override val sprite: SpriteSpec
        get() = SpriteSpec(
            resourceKey = "achievement_$key",
            frameCount = 1,
            frameWidthPx = 32,
            frameHeightPx = 32,
            fps = 1,
        )

    fun tierSpec(tier: AchievementTier): AchievementTierSpec? =
        tiers.firstOrNull { it.tier == tier }
}

data class AchievementStatBonuses(
    val resourceYieldBonusPct: Double = 0.0,
    val rareEggChanceBonusPct: Double = 0.0,
    val craftDurationReductionPct: Double = 0.0,
    val combatAttackBonusPct: Double = 0.0,
    val scoutingGainBonusPct: Double = 0.0,
    val worldBossDamageBonusPct: Double = 0.0,
    val petBondXpBonusPct: Double = 0.0,
) {
    fun activeSummaryBadges(): List<String> = buildList {
        if (resourceYieldBonusPct > 0.0) {
            add("+${(resourceYieldBonusPct * 100.0).roundToInt()}% Resource Yield")
        }
        if (rareEggChanceBonusPct > 0.0) {
            add("+${(rareEggChanceBonusPct * 100.0).roundToInt()}% Rare Egg Chance")
        }
        if (craftDurationReductionPct > 0.0) {
            add("-${(craftDurationReductionPct * 100.0).roundToInt()}% Craft Duration")
        }
        if (combatAttackBonusPct > 0.0) {
            add("+${(combatAttackBonusPct * 100.0).roundToInt()}% Combat Attack")
        }
        if (scoutingGainBonusPct > 0.0) {
            add("+${(scoutingGainBonusPct * 100.0).roundToInt()}% Scouting Gain")
        }
        if (worldBossDamageBonusPct > 0.0) {
            add("+${(worldBossDamageBonusPct * 100.0).roundToInt()}% Boss Damage")
        }
        if (petBondXpBonusPct > 0.0) {
            add("+${(petBondXpBonusPct * 100.0).roundToInt()}% Pet Bond XP")
        }
    }

    companion object {
        val NONE = AchievementStatBonuses()
    }
}

object AchievementCatalog {
    val all: List<AchievementDefinition> = listOf(
        // Personal Achievements
        AchievementDefinition(
            key = "trailblazer",
            scope = AchievementScope.PLAYER,
            title = "Trailblazer",
            description = "Accumulate steps across Kinhearth's wild hexes.",
            metric = AchievementMetric.STEPS_WALKED,
            bonusType = PermanentStatBonusType.RESOURCE_YIELD_PCT,
            tiers = listOf(
                AchievementTierSpec(AchievementTier.BRONZE, 1_000L, 0.02, "+2% Resource Yield"),
                AchievementTierSpec(AchievementTier.SILVER, 5_000L, 0.02, "+2% Resource Yield"),
                AchievementTierSpec(AchievementTier.GOLD, 20_000L, 0.02, "+2% Resource Yield"),
                AchievementTierSpec(AchievementTier.MYTHIC, 100_000L, 0.02, "+2% Resource Yield"),
            ),
            icon = "🥾",
        ),
        AchievementDefinition(
            key = "beast_whisperer",
            scope = AchievementScope.PLAYER,
            title = "Beast Whisperer",
            description = "Hatch Mystery Eggs with your steps.",
            metric = AchievementMetric.EGGS_HATCHED,
            bonusType = PermanentStatBonusType.RARE_EGG_CHANCE_PCT,
            tiers = listOf(
                AchievementTierSpec(AchievementTier.BRONZE, 1L, 0.01, "+1% Rare Egg Chance"),
                AchievementTierSpec(AchievementTier.SILVER, 3L, 0.01, "+1% Rare Egg Chance"),
                AchievementTierSpec(AchievementTier.GOLD, 8L, 0.01, "+1% Rare Egg Chance"),
                AchievementTierSpec(AchievementTier.MYTHIC, 20L, 0.01, "+1% Rare Egg Chance"),
            ),
            icon = "🐣",
        ),
        AchievementDefinition(
            key = "master_artisan",
            scope = AchievementScope.PLAYER,
            title = "Master Artisan",
            description = "Craft equipment, potions, and treats at the Forge and Alchemy Lab.",
            metric = AchievementMetric.ITEMS_CRAFTED,
            bonusType = PermanentStatBonusType.CRAFT_DURATION_REDUCTION_PCT,
            tiers = listOf(
                AchievementTierSpec(AchievementTier.BRONZE, 1L, 0.02, "-2% Craft Duration"),
                AchievementTierSpec(AchievementTier.SILVER, 5L, 0.02, "-2% Craft Duration"),
                AchievementTierSpec(AchievementTier.GOLD, 15L, 0.02, "-2% Craft Duration"),
                AchievementTierSpec(AchievementTier.MYTHIC, 40L, 0.02, "-2% Craft Duration"),
            ),
            icon = "⚒️",
        ),
        AchievementDefinition(
            key = "monster_hunter",
            scope = AchievementScope.PLAYER,
            title = "Monster Hunter",
            description = "Vanquish wild monsters lurking in frontier biomes.",
            metric = AchievementMetric.MONSTERS_DEFEATED,
            bonusType = PermanentStatBonusType.COMBAT_ATTACK_PCT,
            tiers = listOf(
                AchievementTierSpec(AchievementTier.BRONZE, 5L, 0.03, "+3% Combat Attack"),
                AchievementTierSpec(AchievementTier.SILVER, 25L, 0.03, "+3% Combat Attack"),
                AchievementTierSpec(AchievementTier.GOLD, 100L, 0.03, "+3% Combat Attack"),
                AchievementTierSpec(AchievementTier.MYTHIC, 400L, 0.03, "+3% Combat Attack"),
            ),
            icon = "⚔️",
        ),
        // Tribe Achievements
        AchievementDefinition(
            key = "cartographers",
            scope = AchievementScope.TRIBE,
            title = "Cartographers",
            description = "Chart new frontier hexes across your Tribe's world map.",
            metric = AchievementMetric.HEXES_UNLOCKED,
            bonusType = PermanentStatBonusType.SCOUTING_GAIN_PCT,
            tiers = listOf(
                AchievementTierSpec(AchievementTier.BRONZE, 4L, 0.03, "+3% Scouting Gain"),
                AchievementTierSpec(AchievementTier.SILVER, 8L, 0.03, "+3% Scouting Gain"),
                AchievementTierSpec(AchievementTier.GOLD, 16L, 0.03, "+3% Scouting Gain"),
                AchievementTierSpec(AchievementTier.MYTHIC, 30L, 0.03, "+3% Scouting Gain"),
            ),
            icon = "🗺️",
        ),
        AchievementDefinition(
            key = "titanslayers",
            scope = AchievementScope.TRIBE,
            title = "Titanslayers",
            description = "Unite your Tribe to fell Weekly World Bosses.",
            metric = AchievementMetric.WORLD_BOSSES_DEFEATED,
            bonusType = PermanentStatBonusType.WORLD_BOSS_DAMAGE_PCT,
            tiers = listOf(
                AchievementTierSpec(AchievementTier.BRONZE, 1L, 0.04, "+4% World Boss Damage"),
                AchievementTierSpec(AchievementTier.SILVER, 3L, 0.04, "+4% World Boss Damage"),
                AchievementTierSpec(AchievementTier.GOLD, 8L, 0.04, "+4% World Boss Damage"),
                AchievementTierSpec(AchievementTier.MYTHIC, 20L, 0.04, "+4% World Boss Damage"),
            ),
            icon = "🐉",
        ),
        AchievementDefinition(
            key = "codex_scholars",
            scope = AchievementScope.TRIBE,
            title = "Codex Scholars",
            description = "Discover hybrid companion species in the Tribe Fusion Codex.",
            metric = AchievementMetric.FUSION_SPECIES_DISCOVERED,
            bonusType = PermanentStatBonusType.PET_BOND_XP_PCT,
            tiers = listOf(
                AchievementTierSpec(AchievementTier.BRONZE, 1L, 0.03, "+3% Pet Bond XP"),
                AchievementTierSpec(AchievementTier.SILVER, 3L, 0.03, "+3% Pet Bond XP"),
                AchievementTierSpec(AchievementTier.GOLD, 6L, 0.03, "+3% Pet Bond XP"),
                AchievementTierSpec(AchievementTier.MYTHIC, 9L, 0.03, "+3% Pet Bond XP"),
            ),
            icon = "📖",
        ),
    )

    val personalAchievements: List<AchievementDefinition> =
        all.filter { it.scope == AchievementScope.PLAYER }

    val tribeAchievements: List<AchievementDefinition> =
        all.filter { it.scope == AchievementScope.TRIBE }

    private val byKeyMap: Map<String, AchievementDefinition> = all.associateBy { it.key }

    fun byKey(key: String): AchievementDefinition? = byKeyMap[key]

    fun aggregateBonuses(unlocked: Collection<UnlockedAchievement>): AchievementStatBonuses {
        var resourceYield = 0.0
        var rareEgg = 0.0
        var craftReduction = 0.0
        var combatAttack = 0.0
        var scoutingGain = 0.0
        var bossDamage = 0.0
        var petBond = 0.0

        val deduplicated = unlocked.distinctBy { "${it.scope.dbKey}:${it.achievementKey}:${it.tier.tierNumber}" }
        for (entry in deduplicated) {
            val def = byKey(entry.achievementKey) ?: continue
            val tierSpec = def.tierSpec(entry.tier) ?: continue
            when (def.bonusType) {
                PermanentStatBonusType.RESOURCE_YIELD_PCT -> resourceYield += tierSpec.bonusValue
                PermanentStatBonusType.RARE_EGG_CHANCE_PCT -> rareEgg += tierSpec.bonusValue
                PermanentStatBonusType.CRAFT_DURATION_REDUCTION_PCT -> craftReduction += tierSpec.bonusValue
                PermanentStatBonusType.COMBAT_ATTACK_PCT -> combatAttack += tierSpec.bonusValue
                PermanentStatBonusType.SCOUTING_GAIN_PCT -> scoutingGain += tierSpec.bonusValue
                PermanentStatBonusType.WORLD_BOSS_DAMAGE_PCT -> bossDamage += tierSpec.bonusValue
                PermanentStatBonusType.PET_BOND_XP_PCT -> petBond += tierSpec.bonusValue
            }
        }

        return AchievementStatBonuses(
            resourceYieldBonusPct = resourceYield,
            rareEggChanceBonusPct = rareEgg,
            craftDurationReductionPct = craftReduction,
            combatAttackBonusPct = combatAttack,
            scoutingGainBonusPct = scoutingGain,
            worldBossDamageBonusPct = bossDamage,
            petBondXpBonusPct = petBond,
        )
    }
}
