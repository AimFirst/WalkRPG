package com.aimfirststudios.walkrpg.domain.repository

import com.aimfirststudios.walkrpg.domain.engine.StepResolutionResult
import com.aimfirststudios.walkrpg.domain.model.CraftingJob
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.PlayerLoadout
import com.aimfirststudios.walkrpg.domain.model.PlayerSkill
import com.aimfirststudios.walkrpg.domain.model.PlayerSkillsMap
import com.aimfirststudios.walkrpg.domain.model.Tribe
import com.aimfirststudios.walkrpg.domain.model.TribeBuildingsMap
import com.aimfirststudios.walkrpg.domain.model.TribeMembership
import com.aimfirststudios.walkrpg.domain.model.TribePetWithCustody
import com.kinhearth.domain.catalog.BuildingType
import com.kinhearth.domain.catalog.EquipmentSlot

data class KinhearthSnapshot(
    val player: Player,
    val playerSkills: PlayerSkillsMap,
    val playerLoadout: PlayerLoadout,
    val memberships: List<TribeMembership>,
    val tribes: List<Tribe>,
    val activeTribe: Tribe?,
    val activeMembership: TribeMembership?,
    val personalInventory: InventoryMap,
    val tribeInventory: InventoryMap,
    val tribeBuildings: TribeBuildingsMap,
    val tribePets: List<TribePetWithCustody>,
    val activeCraftingJobs: List<CraftingJob>,
) {
    val activePartnerEntry: TribePetWithCustody?
        get() = tribePets.firstOrNull { it.isEquippedBy(player.id) }

    val activePartnerPet: Pet?
        get() = activePartnerEntry?.pet
}

interface KinhearthRepository {
    suspend fun ensurePlayerProfile(userId: String, fallbackDisplayName: String): Player

    suspend fun loadSnapshot(
        userId: String,
        fallbackDisplayName: String,
        preferredTribeId: String? = null,
    ): KinhearthSnapshot

    suspend fun createTribeWithStarterEgg(player: Player, tribeName: String): Tribe

    suspend fun joinTribeByInviteCode(player: Player, inviteCode: String): Tribe

    suspend fun persistStepResolution(
        player: Player,
        tribeId: String,
        currentMembershipSteps: Long,
        currentPersonalInventory: InventoryMap,
        currentTribeInventory: InventoryMap,
        result: StepResolutionResult,
    )

    suspend fun equipPartnerPet(tribeId: String, petId: String)

    suspend fun returnPartnerPetToSanctuary(tribeId: String, petId: String)

    suspend fun feedPetTreat(
        playerId: String,
        treatItemId: String,
        updatedTreatCount: Long,
        updatedPet: Pet,
        updatedBeastTamingSkill: PlayerSkill,
    )

    suspend fun equipItem(
        playerId: String,
        slot: EquipmentSlot,
        itemKey: String,
    )

    suspend fun unequipSlot(
        playerId: String,
        slot: EquipmentSlot,
    )

    suspend fun startCraftingJob(
        playerId: String,
        recipeKey: String,
        updatedPersonalInventory: InventoryMap,
        spentItemKeys: Set<ItemKey>,
        startedAtEpochMillis: Long,
        finishesAtEpochMillis: Long,
    ): CraftingJob

    suspend fun claimCraftingJob(
        playerId: String,
        jobId: String,
        outputItemId: String,
        updatedOutputQuantity: Long,
        updatedCraftingSkill: PlayerSkill,
    )

    suspend fun upgradeTribeBuilding(
        tribeId: String,
        buildingType: BuildingType,
        woodCost: Long,
        stoneCost: Long,
        berryCost: Long,
    ): Int

    suspend fun donateToTribe(
        tribeId: String,
        itemKey: ItemKey,
        amount: Long,
    )
}
