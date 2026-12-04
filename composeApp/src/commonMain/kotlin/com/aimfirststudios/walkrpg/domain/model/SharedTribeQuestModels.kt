package com.aimfirststudios.walkrpg.domain.model

import com.kinhearth.domain.catalog.SharedTribeQuestCatalog
import com.kinhearth.domain.catalog.SharedTribeQuestMetric

data class TribeDailyQuest(
    val id: String,
    val tribeId: String,
    val questDate: String,
    val slot: Int,
    val questKey: String,
    val progress: Long = 0L,
    val target: Long,
    val claimedByPlayerIds: List<String> = emptyList(),
) {
    val isCompleted: Boolean
        get() = progress >= target

    val progressFraction: Float
        get() = if (target <= 0L) 1f else (progress.toFloat() / target.toFloat()).coerceIn(0f, 1f)

    fun hasClaimed(playerId: String): Boolean = playerId in claimedByPlayerIds

    fun canClaim(playerId: String): Boolean = isCompleted && !hasClaimed(playerId)
}

object SharedTribeQuestAggregator {
    fun applyContribution(
        quests: List<TribeDailyQuest>,
        metric: SharedTribeQuestMetric,
        delta: Long,
    ): List<TribeDailyQuest> {
        if (delta <= 0L) return quests
        return quests.map { quest ->
            val def = SharedTribeQuestCatalog.byKey(quest.questKey)
            if (def?.metric == metric) {
                quest.copy(progress = (quest.progress + delta).coerceAtMost(quest.target))
            } else {
                quest
            }
        }
    }
}
