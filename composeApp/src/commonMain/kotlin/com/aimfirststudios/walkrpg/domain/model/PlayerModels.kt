package com.aimfirststudios.walkrpg.domain.model

import com.kinhearth.domain.catalog.EquipmentCatalog
import com.kinhearth.domain.catalog.EquipmentItem
import com.kinhearth.domain.catalog.EquipmentSlot
import com.kinhearth.domain.catalog.EquipmentStats
import com.kinhearth.domain.catalog.SkillCatalog
import com.kinhearth.domain.catalog.SkillType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class HeroBodyType(
    val dbKey: String,
    val displayName: String,
) {
    @SerialName("boy")
    BOY(dbKey = "boy", displayName = "Boy"),

    @SerialName("girl")
    GIRL(dbKey = "girl", displayName = "Girl");

    companion object {
        fun fromDbKey(raw: String?): HeroBodyType =
            entries.firstOrNull { it.dbKey.equals(raw?.trim(), ignoreCase = true) } ?: BOY
    }
}

data class HeroAccentOption(
    val name: String,
    val hex: String,
)

object HeroCustomizationPalette {
    const val DEFAULT_ACCENT_HEX: String = "#3B82F6"

    val options: List<HeroAccentOption> = listOf(
        HeroAccentOption(name = "Cobalt", hex = "#3B82F6"),
        HeroAccentOption(name = "Emerald", hex = "#22C55E"),
        HeroAccentOption(name = "Hearth Amber", hex = "#E7A93D"),
        HeroAccentOption(name = "Crimson", hex = "#EF4444"),
        HeroAccentOption(name = "Amethyst", hex = "#A855F7"),
        HeroAccentOption(name = "Glacier", hex = "#14B8A6"),
        HeroAccentOption(name = "Briar Rose", hex = "#EC4899"),
        HeroAccentOption(name = "Iron Slate", hex = "#94A3B8"),
    )

    fun sanitizeAccentHex(raw: String?): String {
        val cleaned = raw?.trim()?.uppercase() ?: return DEFAULT_ACCENT_HEX
        val normalized = if (cleaned.startsWith("#")) cleaned else "#$cleaned"
        if (normalized.length != 7) return DEFAULT_ACCENT_HEX
        val isValidHex = normalized.drop(1).all { ch ->
            ch in '0'..'9' || ch in 'A'..'F'
        }
        return if (isValidHex) normalized else DEFAULT_ACCENT_HEX
    }
}

data class Player(
    val id: String,
    val userId: String,
    val displayName: String,
    val level: Int,
    val xp: Long,
    val lastStepSyncEpochMillis: Long,
    val overdriveStepsRemaining: Int = 0,
    val combatGambit: CombatGambit = CombatGambit.DEFAULT,
    val activeHexCoordinate: HexCoordinate = HexCoordinate.STARTER_WOODS,
    val campfireStamina: Int = 100,
    val staminaUpdatedAtEpochMillis: Long = lastStepSyncEpochMillis,
    val staminaStepRemainder: Int = 0,
    val arenaProgress: PlayerArenaProgress = PlayerArenaProgress(),
    val lastAdventureSummary: AdventureSummary? = null,
    val heroBodyType: HeroBodyType = HeroBodyType.BOY,
    val heroAccentHex: String = HeroCustomizationPalette.DEFAULT_ACCENT_HEX,
)

data class PlayerSkill(
    val playerId: String,
    val skillType: SkillType,
    val level: Int,
    val xp: Long,
)

data class PlayerSkillsMap(
    val skills: Map<SkillType, PlayerSkill> = emptyMap(),
) {
    fun levelOf(skill: SkillType): Int = skills[skill]?.level ?: 1

    fun xpOf(skill: SkillType): Long = skills[skill]?.xp ?: 0L

    fun skillOf(playerId: String, skill: SkillType): PlayerSkill =
        skills[skill] ?: PlayerSkill(playerId = playerId, skillType = skill, level = 1, xp = 0L)

    fun withAddedXp(playerId: String, skill: SkillType, xpDelta: Long): PlayerSkillsMap {
        if (xpDelta <= 0L) return this
        val current = skillOf(playerId, skill)
        val newXp = current.xp + xpDelta
        val newLevel = SkillCatalog.levelForTotalXp(newXp)
        return copy(
            skills = skills + (
                skill to current.copy(
                    level = newLevel,
                    xp = newXp,
                )
            )
        )
    }

    companion object {
        fun defaultFor(playerId: String): PlayerSkillsMap =
            PlayerSkillsMap(
                skills = SkillType.entries.associateWith { skill ->
                    PlayerSkill(playerId = playerId, skillType = skill, level = 1, xp = 0L)
                }
            )
    }
}

data class EquippedItem(
    val playerId: String,
    val slot: EquipmentSlot,
    val itemKey: String,
    val enhanceLevel: Int = 1,
)

data class PlayerLoadout(
    val equipped: Map<EquipmentSlot, EquippedItem> = emptyMap(),
) {
    fun equippedEntry(slot: EquipmentSlot): EquippedItem? = equipped[slot]

    fun itemIn(slot: EquipmentSlot): EquipmentItem? =
        equipped[slot]?.let { EquipmentCatalog.byId(it.itemKey) }

    fun aggregatedStats(): EquipmentStats =
        EquipmentSlot.entries.fold(EquipmentStats()) { acc, slot ->
            val item = itemIn(slot)
            if (item != null) acc + item.stats else acc
        }

    fun withEquipped(playerId: String, item: EquipmentItem): PlayerLoadout =
        copy(
            equipped = equipped + (
                item.slot to EquippedItem(
                    playerId = playerId,
                    slot = item.slot,
                    itemKey = item.id,
                    enhanceLevel = 1,
                )
            )
        )

    fun withoutSlot(slot: EquipmentSlot): PlayerLoadout =
        copy(equipped = equipped - slot)

    companion object {
        fun empty(): PlayerLoadout = PlayerLoadout()
    }
}

data class CraftingJob(
    val id: String,
    val playerId: String,
    val recipeKey: String,
    val startedAtEpochMillis: Long,
    val finishesAtEpochMillis: Long,
    val claimed: Boolean,
) {
    fun isReadyAt(nowEpochMillis: Long): Boolean =
        nowEpochMillis >= finishesAtEpochMillis

    fun remainingSecondsAt(nowEpochMillis: Long): Long {
        val diffMillis = (finishesAtEpochMillis - nowEpochMillis).coerceAtLeast(0L)
        return if (diffMillis == 0L) 0L else (diffMillis + 999L) / 1000L
    }

    fun progressAt(nowEpochMillis: Long): Float {
        val total = (finishesAtEpochMillis - startedAtEpochMillis).coerceAtLeast(1L)
        val elapsed = (nowEpochMillis - startedAtEpochMillis).coerceIn(0L, total)
        return (elapsed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    }
}
