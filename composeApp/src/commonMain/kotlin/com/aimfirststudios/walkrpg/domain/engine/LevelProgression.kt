package com.aimfirststudios.walkrpg.domain.engine

object LevelProgression {
    private const val BASE_XP_PER_LEVEL: Long = 100L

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

    fun xpRequiredForNextLevel(currentLevel: Int): Long =
        BASE_XP_PER_LEVEL * currentLevel.coerceAtLeast(1)

    fun currentLevelProgress(totalXp: Long): LevelProgressSnapshot {
        val safeXp = totalXp.coerceAtLeast(0L)
        var level = 1
        var remaining = safeXp
        while (remaining >= xpRequiredForNextLevel(level)) {
            remaining -= xpRequiredForNextLevel(level)
            level += 1
        }
        val needed = xpRequiredForNextLevel(level)
        return LevelProgressSnapshot(
            level = level,
            xpIntoCurrentLevel = remaining,
            xpNeededForNextLevel = needed,
        )
    }
}

data class LevelProgressSnapshot(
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
