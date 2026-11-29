package com.aimfirststudios.walkrpg.wear.contract

import kotlinx.serialization.json.Json

object WearSnapshotCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(snapshot: WearStateSnapshot): String =
        json.encodeToString(WearStateSnapshot.serializer(), snapshot)

    fun decode(raw: String): WearStateSnapshot? {
        if (raw.isBlank()) return null
        return runCatching {
            json.decodeFromString(WearStateSnapshot.serializer(), raw)
        }.getOrNull()
    }
}
