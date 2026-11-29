package com.aimfirststudios.walkrpg.domain.model

enum class ExpeditionDuration(
    val hours: Int,
    val label: String,
    val durationMillis: Long,
    val baseLootRolls: Int,
    val baseBondXp: Long,
    val baseBeastTamingXp: Long,
) {
    TWO_HOURS(
        hours = 2,
        label = "2 Hours",
        durationMillis = 2L * 3_600_000L,
        baseLootRolls = 8,
        baseBondXp = 160L,
        baseBeastTamingXp = 45L,
    ),
    FOUR_HOURS(
        hours = 4,
        label = "4 Hours",
        durationMillis = 4L * 3_600_000L,
        baseLootRolls = 18,
        baseBondXp = 360L,
        baseBeastTamingXp = 95L,
    );

    companion object {
        fun fromHours(hours: Int): ExpeditionDuration =
            entries.firstOrNull { it.hours == hours } ?: if (hours >= 3) FOUR_HOURS else TWO_HOURS
    }
}

data class PetExpedition(
    val id: String,
    val tribeId: String,
    val petId: String,
    val dispatchedByPlayerId: String,
    val targetCoordinate: HexCoordinate,
    val startedAtEpochMillis: Long,
    val finishesAtEpochMillis: Long,
    val claimed: Boolean,
) {
    val durationHours: Int
        get() {
            val hours = ((finishesAtEpochMillis - startedAtEpochMillis) / 3_600_000L).toInt()
            return if (hours >= 3) 4 else 2
        }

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
