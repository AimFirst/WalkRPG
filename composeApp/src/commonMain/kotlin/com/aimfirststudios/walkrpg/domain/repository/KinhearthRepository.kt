package com.aimfirststudios.walkrpg.domain.repository

import com.aimfirststudios.walkrpg.domain.engine.StepResolutionResult
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.Tribe
import com.aimfirststudios.walkrpg.domain.model.TribeMembership
import com.aimfirststudios.walkrpg.domain.model.TribePetWithCustody

data class KinhearthSnapshot(
    val player: Player,
    val memberships: List<TribeMembership>,
    val tribes: List<Tribe>,
    val activeTribe: Tribe?,
    val activeMembership: TribeMembership?,
    val personalInventory: InventoryMap,
    val tribeInventory: InventoryMap,
    val tribePets: List<TribePetWithCustody>,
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

    suspend fun feedPetSunberry(
        playerId: String,
        updatedSunberryCount: Long,
        updatedPet: Pet,
    )

    suspend fun upgradePlayerGear(
        player: Player,
        updatedPersonalInventory: InventoryMap,
        updatedBootsTier: Int,
        updatedWeaponTier: Int,
    )

    suspend fun donateToTribe(
        tribeId: String,
        itemKey: ItemKey,
        amount: Long,
    )
}
