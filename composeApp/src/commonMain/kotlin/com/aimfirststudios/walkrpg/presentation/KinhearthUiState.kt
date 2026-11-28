package com.aimfirststudios.walkrpg.presentation

import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.StarterZone
import com.aimfirststudios.walkrpg.domain.model.Tribe
import com.aimfirststudios.walkrpg.domain.model.TribeMembership
import com.aimfirststudios.walkrpg.domain.model.TribePetWithCustody
import com.aimfirststudios.walkrpg.domain.steps.HealthSensorState

enum class MainDestination(val label: String) {
    CAMP("Camp & Trail"),
    FORGE_STOREHOUSE("Forge & Storehouse"),
}

enum class ScreenStage {
    LOADING_SESSION,
    AUTH,
    TRIBE_ONBOARDING,
    MAIN_GAME,
}

enum class CompanionReaction {
    IDLE,
    TAP_BOUNCE,
    FED_SUNBERRY,
    HATCHED,
}

data class WalkReport(
    val zoneName: String,
    val stepsWalked: Long,
    val actionsResolved: Int,
    val xpGained: Long,
    val leveledUpTo: Int?,
    val drops: Map<ItemKey, Long>,
    val petHeadline: String?,
)

data class KinhearthUiState(
    val stage: ScreenStage = ScreenStage.LOADING_SESSION,
    val isSupabaseConfigured: Boolean = false,
    val isLocalSandboxMode: Boolean = false,
    val isBusy: Boolean = false,
    val activeDestination: MainDestination = MainDestination.CAMP,
    val selectedZone: StarterZone = StarterZone.WHISPERING_WOODS,
    val userEmail: String? = null,
    val player: Player? = null,
    val tribes: List<Tribe> = emptyList(),
    val activeTribe: Tribe? = null,
    val activeMembership: TribeMembership? = null,
    val personalInventory: InventoryMap = InventoryMap(),
    val tribeInventory: InventoryMap = InventoryMap(),
    val tribePets: List<TribePetWithCustody> = emptyList(),
    val pendingDebugSteps: Long = 0L,
    val healthSensorState: HealthSensorState = HealthSensorState.NOT_APPLICABLE,
    val lastWalkReport: WalkReport? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val companionReaction: CompanionReaction = CompanionReaction.IDLE,
    val companionReactionCount: Int = 0,
) {
    val activePartnerPet: Pet?
        get() = player?.let { currentPlayer ->
            tribePets.firstOrNull { it.isEquippedBy(currentPlayer.id) }?.pet
        }
}
