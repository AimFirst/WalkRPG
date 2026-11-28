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
    @SerialName("woodcutting")
    WOODCUTTING(
        dbKey = "woodcutting",
        displayName = "Woodcutting",
        icon = "🪓",
        description = "Leveled by felling timber in forest zones. Increases Oak Wood harvest yield.",
    ),

    @SerialName("mining")
    MINING(
        dbKey = "mining",
        displayName = "Mining",
        icon = "⛏️",
        description = "Leveled by quarrying stone in caverns. Increases River Stone harvest yield.",
    ),

    @SerialName("herbalism")
    HERBALISM(
        dbKey = "herbalism",
        displayName = "Herbalism",
        icon = "🌿",
        description = "Leveled by foraging Sunberries and swamp flora. Increases foraging yield.",
    ),

    @SerialName("combat")
    COMBAT(
        dbKey = "combat",
        displayName = "Combat",
        icon = "⚔️",
        description = "Leveled by battling wild creatures. Permanently boosts Attack and Defense.",
    ),

    @SerialName("beast_taming")
    BEAST_TAMING(
        dbKey = "beast_taming",
        displayName = "Beast-Taming",
        icon = "🐾",
        description = "Leveled by walking with partner pets and feeding treats. Speeds up hatching and Bond XP.",
    ),

    @SerialName("crafting")
    CRAFTING(
        dbKey = "crafting",
        displayName = "Crafting",
        icon = "🔨",
        description = "Leveled by completing Forge and Alchemy jobs. Reduces crafting timer durations.",
    );

    companion object {
        fun fromDbKey(raw: String): SkillType? = entries.firstOrNull { it.dbKey == raw }
    }
}

sealed class SkillPerkDefinition(
    val skill: SkillType,
) {
    abstract fun passiveReadout(level: Int): String

    data object WoodcuttingPerk : SkillPerkDefinition(SkillType.WOODCUTTING) {
        override fun passiveReadout(level: Int): String {
            val pct = (SkillCatalog.woodcuttingYieldBonusPct(level) * 100.0).roundToInt()
            return "+$pct% Oak Wood yield"
        }
    }

    data object MiningPerk : SkillPerkDefinition(SkillType.MINING) {
        override fun passiveReadout(level: Int): String {
            val pct = (SkillCatalog.miningYieldBonusPct(level) * 100.0).roundToInt()
            return "+$pct% River Stone yield"
        }
    }

    data object HerbalismPerk : SkillPerkDefinition(SkillType.HERBALISM) {
        override fun passiveReadout(level: Int): String {
            val pct = (SkillCatalog.herbalismYieldBonusPct(level) * 100.0).roundToInt()
            return "+$pct% Sunberry yield"
        }
    }

    data object CombatPerk : SkillPerkDefinition(SkillType.COMBAT) {
        override fun passiveReadout(level: Int): String {
            val atk = SkillCatalog.combatAttackBonus(level)
            val def = SkillCatalog.combatDefenseBonus(level)
            return "+$atk ATK / +$def DEF"
        }
    }

    data object BeastTamingPerk : SkillPerkDefinition(SkillType.BEAST_TAMING) {
        override fun passiveReadout(level: Int): String {
            val bondPct = (SkillCatalog.beastTamingBondBonusPct(level) * 100.0).roundToInt()
            val hatchPct = (SkillCatalog.beastTamingHatchSpeedPct(level) * 100.0).roundToInt()
            return "+$bondPct% Bond XP / +$hatchPct% Hatch speed"
        }
    }

    data object CraftingPerk : SkillPerkDefinition(SkillType.CRAFTING) {
        override fun passiveReadout(level: Int): String {
            val pct = (SkillCatalog.craftingSpeedReductionPct(level) * 100.0).roundToInt()
            return "-$pct% Craft duration"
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

    val perks: List<SkillPerkDefinition> = listOf(
        SkillPerkDefinition.WoodcuttingPerk,
        SkillPerkDefinition.MiningPerk,
        SkillPerkDefinition.HerbalismPerk,
        SkillPerkDefinition.CombatPerk,
        SkillPerkDefinition.BeastTamingPerk,
        SkillPerkDefinition.CraftingPerk,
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

    fun woodcuttingYieldBonusPct(level: Int): Double =
        (level - 1).coerceAtLeast(0) * 0.05

    fun miningYieldBonusPct(level: Int): Double =
        (level - 1).coerceAtLeast(0) * 0.05

    fun herbalismYieldBonusPct(level: Int): Double =
        (level - 1).coerceAtLeast(0) * 0.06

    fun combatAttackBonus(level: Int): Int =
        (level - 1).coerceAtLeast(0) * 2

    fun combatDefenseBonus(level: Int): Int =
        (level - 1).coerceAtLeast(0) * 2

    fun beastTamingBondBonusPct(level: Int): Double =
        (level - 1).coerceAtLeast(0) * 0.05

    fun beastTamingHatchSpeedPct(level: Int): Double =
        ((level - 1).coerceAtLeast(0) * 0.05).coerceAtMost(1.0)

    fun craftingSpeedReductionPct(level: Int): Double =
        ((level - 1).coerceAtLeast(0) * 0.04).coerceAtMost(0.50)

    fun passivePerkReadout(skill: SkillType, level: Int): String =
        perksBySkill[skill]?.passiveReadout(level).orEmpty()
}
