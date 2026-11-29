package com.aimfirststudios.walkrpg.domain.model

data class PlayerHomestead(
    val playerId: String,
    val cabinTier: Int = 1,
    val placedTrophies: List<String> = emptyList(),
    val updatedAtEpochMillis: Long = 0L,
)

data class TribeMemberProfile(
    val playerId: String,
    val displayName: String,
    val level: Int,
    val role: TribeMemberRole,
    val contributedScoutingSteps: Long,
    val homestead: PlayerHomestead,
)
