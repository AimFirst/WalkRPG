package com.kinhearth.domain.catalog

import kotlin.math.roundToInt
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class SkillType(
    val dbKey: String,
    val displayName: String,
    val icon: String,
    val description: String,
) {
    @SerialName("foraging")
    FORAGING(
        dbKey = "foraging",
        displayName = "Foraging",
        icon = "🌿",
        description = "Leveled by harvesting timber, stone, ore, and herbs on walks. Boosts gather yields & rare finds.",
    ),

    @SerialName("slaying")
    SLAYING(
        dbKey = "slaying",
        displayName = "Slaying",
        icon = "⚔️",
        description = "Leveled by battling Arena Bounties, Apex Wardens, and World Bosses. Boosts Might, Defense, and Max HP.",
    ),

    @SerialName("forging")
    FORGING(
        dbKey = "forging",
        displayName = "Forging",
        icon = "🔨",
        description = "Leveled by crafting gear, runes, and alchemy treats. Speeds up crafting and deepens Spirit.",
    ),

    @SerialName("bonding")
    BONDING(
        dbKey = "bonding",
        displayName = "Bonding",
        icon = "🐾",
        description = "Leveled by walking with companions, feeding treats, expeditions, and Ascension. Boosts Bond XP & hatch speed.",
    );

    companion object {
        fun fromDbKey(raw: String): SkillType? = when (raw.trim().lowercase()) {
            "foraging", "woodcutting", "mining", "herbalism" -> FORAGING
            "slaying", "combat" -> SLAYING
            "forging", "crafting" -> FORGING
            "bonding", "beast_taming" -> BONDING
            else -> entries.firstOrNull { it.dbKey.equals(raw.trim(), ignoreCase = true) }
        }
    }
}

sealed class SkillPerkDefinition(
    val skill: SkillType,
) {
    abstract fun passiveReadout(level: Int): String

    data object ForagingPerk : SkillPerkDefinition(SkillType.FORAGING) {
        override fun passiveReadout(level: Int): String {
            val yieldPct = (SkillCatalog.foragingYieldBonusPct(level) * 100.0).roundToInt()
            val rarePct = (SkillCatalog.foragingRareDropBonusPct(level) * 100.0).roundToInt()
            val mastery = SkillCatalog.masteryTier(level)
            return if (mastery > 0) {
                "+$yieldPct% Gather Yield • +$rarePct% Rare Drop (Mastery $mastery)"
            } else {
                "+$yieldPct% Gather Yield • Lv.5: +3% Yield & +2% Rare"
            }
        }
    }

    data object SlayingPerk : SkillPerkDefinition(SkillType.SLAYING) {
        override fun passiveReadout(level: Int): String {
            val atk = SkillCatalog.slayingAttackBonus(level)
            val def = SkillCatalog.slayingDefenseBonus(level)
            val mightPct = (SkillCatalog.slayingMightMasteryBonusPct(level) * 100.0).roundToInt()
            val hp = SkillCatalog.slayingMaxHpMasteryBonus(level)
            return if (mightPct > 0) {
                "+$atk ATK / +$def DEF • +$mightPct% Might & +$hp HP"
            } else {
                "+$atk ATK / +$def DEF • Lv.5: +3% Might & +5 HP"
            }
        }
    }

    data object ForgingPerk : SkillPerkDefinition(SkillType.FORGING) {
        override fun passiveReadout(level: Int): String {
            val pct = (SkillCatalog.foragingCraftDisplayPct(level) * 100.0).roundToInt()
            val spirit = SkillCatalog.forgingSpiritMasteryBonus(level)
            return if (spirit > 0) {
                "-$pct% Craft Time • +$spirit Spirit"
            } else {
                "-$pct% Craft Time • Lv.5: -4% Time & +2 Spirit"
            }
        }
    }

    data object BondingPerk : SkillPerkDefinition(SkillType.BONDING) {
        override fun passiveReadout(level: Int): String {
            val bondPct = (SkillCatalog.bondingXpBonusPct(level) * 100.0).roundToInt()
            val hatchPct = (SkillCatalog.bondingHatchSpeedPct(level) * 100.0).roundToInt()
            return "+$bondPct% Bond XP / +$hatchPct% Hatch Speed"
        }
    }
}

data class SkillProgressSnapshot(
    val level: Int,
    val xpIntoCurrentLevel: Long,
    val xpNeededForNextLevel: Long,
) {
    val progressFraction: Float
        get() = if (xpNeededForNextLevel <= 0L) {
            1f
        } else {
            (xpIntoCurrentLevel.toFloat() / xpNeededForNextLevel.toFloat()).coerceIn(0f, 1f)
        }
}

object SkillCatalog {
    private const val BASE_XP_PER_LEVEL: Long = 100L
    const val LEVELS_PER_MASTERY_TIER: Int = 5

    val perks: List<SkillPerkDefinition> = listOf(
        SkillPerkDefinition.ForagingPerk,
        SkillPerkDefinition.SlayingPerk,
        SkillPerkDefinition.ForgingPerk,
        SkillPerkDefinition.BondingPerk,
    )

    private val perksBySkill: Map<SkillType, SkillPerkDefinition> = perks.associateBy { it.skill }

    fun xpRequiredForNextLevel(currentLevel: Int): Long =
        BASE_XP_PER_LEVEL * currentLevel.coerceAtLeast(1)

    fun levelForTotalXp(totalXp: Long): Int {
        val safeXp = totalXp.coerceAtLeast(0L)
        var level = 1
        var remaining = safeXp
        while (remaining >= xpRequiredForNextLevel(level)) {
            remaining -= xpRequiredForNextLevel(level)
            level += 1
        }
        return level
    }

    fun progressSnapshot(totalXp: Long): SkillProgressSnapshot {
        val safeXp = totalXp.coerceAtLeast(0L)
        var level = 1
        var remaining = safeXp
        while (remaining >= xpRequiredForNextLevel(level)) {
            remaining -= xpRequiredForNextLevel(level)
            level += 1
        }
        return SkillProgressSnapshot(
            level = level,
            xpIntoCurrentLevel = remaining,
            xpNeededForNextLevel = xpRequiredForNextLevel(level),
        )
    }

    fun masteryTier(level: Int): Int =
        level.coerceAtLeast(1) / LEVELS_PER_MASTERY_TIER

    fun nextMasteryLevel(level: Int): Int =
        ((masteryTier(level) + 1) * LEVELS_PER_MASTERY_TIER)

    // 1. Foraging (Base +3%/lv + every 5 levels: +3% yield, +2% rare drop)
    fun foragingYieldBonusPct(level: Int): Double =
        (level - 1).coerceAtLeast(0) * 0.04 + masteryTier(level) * 0.03

    fun foragingRareDropBonusPct(level: Int): Double =
        masteryTier(level) * 0.02

    // 2. Slaying (Base +2 ATK/DEF/lv + every 5 levels: +3% Might, +5 Max HP)
    fun slayingAttackBonus(level: Int): Int =
        (level - 1).coerceAtLeast(0) * 2

    fun slayingDefenseBonus(level: Int): Int =
        (level - 1).coerceAtLeast(0) * 2

    fun slayingMightMasteryBonusPct(level: Int): Double =
        masteryTier(level) * 0.03

    fun slayingMaxHpMasteryBonus(level: Int): Int =
        masteryTier(level) * 5

    // 3. Forging (Base -3% craft time/lv + every 5 levels: -4% craft time, +2 Spirit)
    fun forgingSpeedReductionPct(level: Int): Double =
        ((level - 1).coerceAtLeast(0) * 0.03 + masteryTier(level) * 0.04).coerceAtMost(0.55)

    fun foragingCraftDisplayPct(level: Int): Double =
        forgingSpeedReductionPct(level)

    fun forgingSpiritMasteryBonus(level: Int): Int =
        masteryTier(level) * 2

    // 4. Bonding (Base +4% Bond XP & Hatch Speed/lv + every 5 levels: +5% Bond XP, +4% Hatch Speed)
    fun bondingXpBonusPct(level: Int): Double =
        (level - 1).coerceAtLeast(0) * 0.04 + masteryTier(level) * 0.05

    fun bondingHatchSpeedPct(level: Int): Double =
        ((level - 1).coerceAtLeast(0) * 0.04 + masteryTier(level) * 0.04).coerceAtMost(1.0)

    // Compatibility wrappers for legacy helper call sites
    fun craftingSpeedReductionPct(level: Int): Double = forgingSpeedReductionPct(level)
    fun combatAttackBonus(level: Int): Int = slayingAttackBonus(level)
    fun combatDefenseBonus(level: Int): Int = slayingDefenseBonus(level)
    fun beastTamingBondBonusPct(level: Int): Double = bondingXpBonusPct(level)
    fun beastTamingHatchSpeedPct(level: Int): Double = bondingHatchSpeedPct(level)

    fun nextMasteryMilestoneLabel(skill: SkillType, level: Int): String {
        val nextLv = nextMasteryLevel(level)
        return when (skill) {
            SkillType.FORAGING -> "Next Mastery (Lv.$nextLv): +3% Gather Yield, +2% Rare Drop"
            SkillType.SLAYING -> "Next Mastery (Lv.$nextLv): +3% Might, +5 Max HP"
            SkillType.FORGING -> "Next Mastery (Lv.$nextLv): -4% Craft Time, +2 Spirit"
            SkillType.BONDING -> "Next Mastery (Lv.$nextLv): +5% Bond XP, +4% Hatch Speed"
        }
    }

    fun passivePerkReadout(skill: SkillType, level: Int): String =
        perksBySkill[skill]?.passiveReadout(level).orEmpty()
}
