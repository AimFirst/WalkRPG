package com.aimfirststudios.walkrpg.domain.model

data class TribeWorldBoss(
    val id: String,
    val tribeId: String,
    val bossKey: String,
    val bossName: String,
    val tier: Int,
    val maxHp: Long,
    val currentHp: Long,
    val weekStartsAtEpochMillis: Long,
    val weekEndsAtEpochMillis: Long,
    val defeated: Boolean,
    val rewardClaimedBy: List<String> = emptyList(),
) {
    val hpFraction: Float
        get() = if (maxHp <= 0L) 0f else (currentHp.toFloat() / maxHp.toFloat()).coerceIn(0f, 1f)

    val damageDealt: Long
        get() = (maxHp - currentHp).coerceAtLeast(0L)

    fun isExpiredAt(nowEpochMillis: Long): Boolean = nowEpochMillis >= weekEndsAtEpochMillis

    fun remainingSecondsAt(nowEpochMillis: Long): Long {
        val diffMillis = (weekEndsAtEpochMillis - nowEpochMillis).coerceAtLeast(0L)
        return if (diffMillis == 0L) 0L else (diffMillis + 999L) / 1000L
    }

    fun hasClaimedReward(playerId: String): Boolean = playerId in rewardClaimedBy

    fun canClaimReward(playerId: String): Boolean = defeated && !hasClaimedReward(playerId)

    fun isActiveForDamageAt(nowEpochMillis: Long): Boolean =
        !defeated && currentHp > 0L && !isExpiredAt(nowEpochMillis)
}

data class BossChestReward(
    val materials: Map<ItemKey, Long>,
    val bonusEggSpeciesKey: String,
    val bonusEggDisplayName: String,
    val xpBonus: Long,
)
