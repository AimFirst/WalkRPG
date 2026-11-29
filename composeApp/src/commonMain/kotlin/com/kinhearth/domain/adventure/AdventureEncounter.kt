package com.kinhearth.domain.adventure

enum class EncounterKind { HARVEST, COMBAT }

data class AdventureEncounter(
    val id: String,
    val kind: EncounterKind,
    val targetSpriteKey: String,
    val targetDisplayName: String,
    val xpGained: Int,
    val skillKey: String,
    val lootItemKey: String?,
    val lootQuantity: Int,
    val damageDealt: Int = 0,
) {
    init {
        require(id.isNotBlank()) { "AdventureEncounter.id must not be blank." }
        require(targetSpriteKey.isNotBlank()) { "AdventureEncounter.targetSpriteKey must not be blank." }
        require(targetDisplayName.isNotBlank()) { "AdventureEncounter.targetDisplayName must not be blank." }
        require(xpGained >= 0) { "AdventureEncounter.xpGained must be >= 0." }
        require(skillKey.isNotBlank()) { "AdventureEncounter.skillKey must not be blank." }
        require(lootQuantity >= 0) { "AdventureEncounter.lootQuantity must be >= 0." }
        require(damageDealt >= 0) { "AdventureEncounter.damageDealt must be >= 0." }
    }
}

object AdventureEncounterQueue {
    const val MAX_LIVE_ENCOUNTERS_PER_BATCH: Int = 5
    const val LARGE_BATCH_PLAYBACK_LIMIT: Int = 3
    const val MAX_QUEUED_ENCOUNTERS: Int = 12

    fun isLargeBatch(encounters: List<AdventureEncounter>): Boolean =
        encounters.size > MAX_LIVE_ENCOUNTERS_PER_BATCH

    fun selectForPlayback(resolvedEncounters: List<AdventureEncounter>): List<AdventureEncounter> =
        if (resolvedEncounters.size > MAX_LIVE_ENCOUNTERS_PER_BATCH) {
            resolvedEncounters.takeLast(LARGE_BATCH_PLAYBACK_LIMIT)
        } else {
            resolvedEncounters
        }

    fun enqueue(
        existingQueue: List<AdventureEncounter>,
        resolvedEncounters: List<AdventureEncounter>,
        maxQueueSize: Int = MAX_QUEUED_ENCOUNTERS,
    ): List<AdventureEncounter> {
        val selected = selectForPlayback(resolvedEncounters)
        if (selected.isEmpty()) return existingQueue
        val existingIds = existingQueue.asSequence().map { it.id }.toSet()
        val dedupedNew = selected.filter { it.id !in existingIds }
        if (dedupedNew.isEmpty()) return existingQueue
        return (existingQueue + dedupedNew).takeLast(maxQueueSize.coerceAtLeast(1))
    }

    fun dequeue(
        existingQueue: List<AdventureEncounter>,
        consumedEncounterId: String,
    ): List<AdventureEncounter> = existingQueue.filterNot { it.id == consumedEncounterId }
}
