package com.aimfirststudios.walkrpg.domain.engine

import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.HexCoordinate
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.kinhearth.domain.catalog.CraftingStation
import com.kinhearth.domain.catalog.RecipeCategory
import com.kinhearth.domain.combat.ArenaMode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

sealed interface GameEvent {
    data class StepsResolved(
        val stepsWalked: Long,
        val biome: HexBiome,
        val monstersDefeated: Int,
    ) : GameEvent

    data class PartnerPetEquipped(
        val petId: String,
    ) : GameEvent

    data class EggHatched(
        val petId: String,
        val species: String,
    ) : GameEvent

    data class ItemCrafted(
        val recipeId: String,
        val station: CraftingStation,
        val category: RecipeCategory,
        val outputQuantity: Long,
    ) : GameEvent

    data class ResourceDonated(
        val itemKey: ItemKey,
        val amount: Long,
    ) : GameEvent

    data class HexUnlocked(
        val coordinate: HexCoordinate,
        val biome: HexBiome,
        val tier: Int,
    ) : GameEvent

    data class ExpeditionDispatched(
        val petId: String,
        val targetCoordinate: HexCoordinate,
    ) : GameEvent

    data class PetTreatFed(
        val petId: String,
        val treatId: String,
        val isFavoriteTreat: Boolean,
    ) : GameEvent

    data class WorldBossDamaged(
        val bossId: String,
        val damage: Long,
        val bossDefeatedNow: Boolean,
    ) : GameEvent

    data class PetsFused(
        val resultSpecies: String,
        val isNewCodexDiscovery: Boolean,
    ) : GameEvent

    data class ArenaSkirmishCompleted(
        val mode: ArenaMode,
        val victory: Boolean,
        val wardenDefeated: Boolean = false,
        val damageDealt: Long = 0L,
    ) : GameEvent
}

class GameEventBus {
    private val _events = MutableSharedFlow<GameEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<GameEvent> = _events.asSharedFlow()

    fun publish(event: GameEvent) {
        _events.tryEmit(event)
    }
}
