package com.aimfirststudios.walkrpg.data.supabase

import com.aimfirststudios.walkrpg.data.dto.DonateToTribeParamsDto
import com.aimfirststudios.walkrpg.data.dto.PetCustodyDto
import com.aimfirststudios.walkrpg.data.dto.PetCustodyInsertDto
import com.aimfirststudios.walkrpg.data.dto.PetCustodyReturnDto
import com.aimfirststudios.walkrpg.data.dto.PetDto
import com.aimfirststudios.walkrpg.data.dto.PetInsertDto
import com.aimfirststudios.walkrpg.data.dto.PetProgressUpdateDto
import com.aimfirststudios.walkrpg.data.dto.PlayerDto
import com.aimfirststudios.walkrpg.data.dto.PlayerGearUpdateDto
import com.aimfirststudios.walkrpg.data.dto.PlayerInsertDto
import com.aimfirststudios.walkrpg.data.dto.PlayerInventoryRowDto
import com.aimfirststudios.walkrpg.data.dto.PlayerStepSyncUpdateDto
import com.aimfirststudios.walkrpg.data.dto.SetActivePartnerPetParamsDto
import com.aimfirststudios.walkrpg.data.dto.TribeDto
import com.aimfirststudios.walkrpg.data.dto.TribeInsertDto
import com.aimfirststudios.walkrpg.data.dto.TribeInventoryRowDto
import com.aimfirststudios.walkrpg.data.dto.TribeMemberDto
import com.aimfirststudios.walkrpg.data.dto.TribeMemberInsertDto
import com.aimfirststudios.walkrpg.data.dto.TribeMemberStepsUpdateDto
import com.aimfirststudios.walkrpg.data.dto.toPlayerInventoryMap
import com.aimfirststudios.walkrpg.data.dto.toTribeInventoryMap
import com.aimfirststudios.walkrpg.domain.engine.PetProgression
import com.aimfirststudios.walkrpg.domain.engine.StepResolutionResult
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetCustody
import com.aimfirststudios.walkrpg.domain.model.PetCustodyRole
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.Tribe
import com.aimfirststudios.walkrpg.domain.model.TribeMemberRole
import com.aimfirststudios.walkrpg.domain.model.TribePetWithCustody
import com.aimfirststudios.walkrpg.domain.repository.KinhearthRepository
import com.aimfirststudios.walkrpg.domain.repository.KinhearthSnapshot
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

class SupabaseKinhearthRepository(
    private val supabase: SupabaseClient,
) : KinhearthRepository {

    override suspend fun ensurePlayerProfile(
        userId: String,
        fallbackDisplayName: String,
    ): Player {
        val existing = supabase.from("players")
            .select {
                filter {
                    eq("user_id", userId)
                }
            }
            .decodeSingleOrNull<PlayerDto>()

        if (existing != null) {
            return existing.toDomain()
        }

        val cleanName = fallbackDisplayName.trim().ifBlank { "Trailblazer" }
        val inserted = supabase.from("players")
            .insert(PlayerInsertDto(userId = userId, displayName = cleanName)) {
                select()
            }
            .decodeSingle<PlayerDto>()

        return inserted.toDomain()
    }

    override suspend fun loadSnapshot(
        userId: String,
        fallbackDisplayName: String,
        preferredTribeId: String?,
    ): KinhearthSnapshot {
        val player = ensurePlayerProfile(userId, fallbackDisplayName)

        val memberships = supabase.from("tribe_members")
            .select {
                filter {
                    eq("player_id", player.id)
                }
            }
            .decodeList<TribeMemberDto>()
            .map { it.toDomain() }

        val personalRows = supabase.from("player_inventory")
            .select {
                filter {
                    eq("player_id", player.id)
                }
            }
            .decodeList<PlayerInventoryRowDto>()

        if (memberships.isEmpty()) {
            return KinhearthSnapshot(
                player = player,
                memberships = emptyList(),
                tribes = emptyList(),
                activeTribe = null,
                activeMembership = null,
                personalInventory = personalRows.toPlayerInventoryMap(),
                tribeInventory = InventoryMap(),
                tribePets = emptyList(),
            )
        }

        val tribeIds = memberships.map { it.tribeId }
        val tribes = supabase.from("tribes")
            .select {
                filter {
                    isIn("id", tribeIds)
                }
            }
            .decodeList<TribeDto>()
            .map { it.toDomain() }

        val activeTribe = tribes.firstOrNull { it.id == preferredTribeId } ?: tribes.firstOrNull()
        val activeMembership = activeTribe?.let { selected ->
            memberships.firstOrNull { it.tribeId == selected.id }
        }

        if (activeTribe == null) {
            return KinhearthSnapshot(
                player = player,
                memberships = memberships,
                tribes = tribes,
                activeTribe = null,
                activeMembership = null,
                personalInventory = personalRows.toPlayerInventoryMap(),
                tribeInventory = InventoryMap(),
                tribePets = emptyList(),
            )
        }

        val tribeInventoryRows = supabase.from("tribe_inventory")
            .select {
                filter {
                    eq("tribe_id", activeTribe.id)
                }
            }
            .decodeList<TribeInventoryRowDto>()

        val petCustodies = supabase.from("pet_custody")
            .select {
                filter {
                    eq("tribe_id", activeTribe.id)
                }
            }
            .decodeList<PetCustodyDto>()
            .map { it.toDomain() }

        val petsByOrigin = supabase.from("pets")
            .select {
                filter {
                    eq("origin_tribe_id", activeTribe.id)
                }
            }
            .decodeList<PetDto>()
            .map { it.toDomain() }

        val custodyByPetId = petCustodies.associateBy { it.petId }
        val combinedPets = petsByOrigin.map { pet ->
            val custody = custodyByPetId[pet.id] ?: PetCustody(
                petId = pet.id,
                tribeId = activeTribe.id,
                custodianPlayerId = null,
                role = PetCustodyRole.SANCTUARY,
            )
            TribePetWithCustody(pet = pet, custody = custody)
        }

        return KinhearthSnapshot(
            player = player,
            memberships = memberships,
            tribes = tribes,
            activeTribe = activeTribe,
            activeMembership = activeMembership,
            personalInventory = personalRows.toPlayerInventoryMap(),
            tribeInventory = tribeInventoryRows.toTribeInventoryMap(),
            tribePets = combinedPets,
        )
    }

    override suspend fun createTribeWithStarterEgg(
        player: Player,
        tribeName: String,
    ): Tribe {
        val cleanTribeName = tribeName.trim()
        require(cleanTribeName.isNotBlank()) { "Tribe name cannot be empty." }

        val inviteCode = InviteCodeGenerator.generate()
        val createdTribe = supabase.from("tribes")
            .insert(TribeInsertDto(name = cleanTribeName, inviteCode = inviteCode)) {
                select()
            }
            .decodeSingle<TribeDto>()
            .toDomain()

        // Insert leader membership BEFORE inserting pets so RLS is_tribe_member() passes
        supabase.from("tribe_members")
            .insert(
                TribeMemberInsertDto(
                    tribeId = createdTribe.id,
                    playerId = player.id,
                    role = TribeMemberRole.LEADER,
                )
            )

        val starterEgg = supabase.from("pets")
            .insert(
                PetInsertDto(
                    originTribeId = createdTribe.id,
                    name = "Mystery Egg",
                    species = "Mosskit",
                    stage = PetStage.EGG,
                    bondXp = 0L,
                    hatchStepsRemaining = PetProgression.STARTER_EGG_HATCH_STEPS,
                )
            ) {
                select()
            }
            .decodeSingle<PetDto>()

        supabase.from("pet_custody")
            .insert(
                PetCustodyInsertDto(
                    petId = starterEgg.id,
                    tribeId = createdTribe.id,
                    custodianPlayerId = null,
                    role = PetCustodyRole.SANCTUARY,
                )
            )

        return createdTribe
    }

    override suspend fun joinTribeByInviteCode(
        player: Player,
        inviteCode: String,
    ): Tribe {
        val normalized = inviteCode.trim().uppercase()
        require(normalized.isNotBlank()) { "Enter a valid Tribe invite code." }

        val tribe = supabase.from("tribes")
            .select {
                filter {
                    eq("invite_code", normalized)
                }
            }
            .decodeSingleOrNull<TribeDto>()
            ?.toDomain()
            ?: throw IllegalArgumentException("No Tribe found with invite code '$normalized'.")

        val existingMembership = supabase.from("tribe_members")
            .select {
                filter {
                    eq("tribe_id", tribe.id)
                    eq("player_id", player.id)
                }
            }
            .decodeSingleOrNull<TribeMemberDto>()

        if (existingMembership == null) {
            supabase.from("tribe_members")
                .insert(
                    TribeMemberInsertDto(
                        tribeId = tribe.id,
                        playerId = player.id,
                        role = TribeMemberRole.MEMBER,
                    )
                )
        }

        return tribe
    }

    @OptIn(ExperimentalTime::class)
    override suspend fun persistStepResolution(
        player: Player,
        tribeId: String,
        currentMembershipSteps: Long,
        currentPersonalInventory: InventoryMap,
        currentTribeInventory: InventoryMap,
        result: StepResolutionResult,
    ) {
        val nowIso = Clock.System.now().toString()
        supabase.from("players")
            .update(
                PlayerStepSyncUpdateDto(
                    level = result.updatedPlayer.level,
                    xp = result.updatedPlayer.xp,
                    lastStepSyncAt = nowIso,
                )
            ) {
                filter {
                    eq("id", player.id)
                }
            }

        if (result.resourceDrops.isNotEmpty()) {
            val rowsToUpsert = result.resourceDrops.map { (itemKey, delta) ->
                PlayerInventoryRowDto(
                    playerId = player.id,
                    itemKey = itemKey.dbKey,
                    quantity = currentPersonalInventory.quantityOf(itemKey) + delta,
                )
            }
            supabase.from("player_inventory")
                .upsert(rowsToUpsert) {
                    onConflict = "player_id,item_key"
                }
        }

        if (result.scoutingPointsEarned > 0L) {
            supabase.from("tribe_members")
                .update(
                    TribeMemberStepsUpdateDto(
                        contributedScoutingSteps = currentMembershipSteps + result.scoutingPointsEarned,
                    )
                ) {
                    filter {
                        eq("tribe_id", tribeId)
                        eq("player_id", player.id)
                    }
                }

            val updatedScoutingTotal = currentTribeInventory.quantityOf(ItemKey.SCOUTING_POINTS) +
                result.scoutingPointsEarned
            supabase.from("tribe_inventory")
                .upsert(
                    TribeInventoryRowDto(
                        tribeId = tribeId,
                        itemKey = ItemKey.SCOUTING_POINTS.dbKey,
                        quantity = updatedScoutingTotal,
                    )
                ) {
                    onConflict = "tribe_id,item_key"
                }
        }

        val updatedPet = result.petUpdate?.updatedPet
        if (updatedPet != null) {
            supabase.from("pets")
                .update(
                    PetProgressUpdateDto(
                        name = updatedPet.name,
                        stage = updatedPet.stage,
                        bondXp = updatedPet.bondXp,
                        hatchStepsRemaining = updatedPet.hatchStepsRemaining,
                    )
                ) {
                    filter {
                        eq("id", updatedPet.id)
                    }
                }
        }
    }

    override suspend fun equipPartnerPet(tribeId: String, petId: String) {
        supabase.postgrest.rpc(
            function = "set_active_partner_pet",
            parameters = SetActivePartnerPetParamsDto(
                tribeId = tribeId,
                petId = petId,
            ),
        )
    }

    override suspend fun returnPartnerPetToSanctuary(tribeId: String, petId: String) {
        supabase.from("pet_custody")
            .update(
                PetCustodyReturnDto(
                    custodianPlayerId = null,
                    role = PetCustodyRole.SANCTUARY,
                )
            ) {
                filter {
                    eq("pet_id", petId)
                    eq("tribe_id", tribeId)
                }
            }
    }

    override suspend fun feedPetSunberry(
        playerId: String,
        updatedSunberryCount: Long,
        updatedPet: Pet,
    ) {
        supabase.from("player_inventory")
            .upsert(
                PlayerInventoryRowDto(
                    playerId = playerId,
                    itemKey = ItemKey.SUNBERRY.dbKey,
                    quantity = updatedSunberryCount.coerceAtLeast(0L),
                )
            ) {
                onConflict = "player_id,item_key"
            }

        supabase.from("pets")
            .update(
                PetProgressUpdateDto(
                    name = updatedPet.name,
                    stage = updatedPet.stage,
                    bondXp = updatedPet.bondXp,
                    hatchStepsRemaining = updatedPet.hatchStepsRemaining,
                )
            ) {
                filter {
                    eq("id", updatedPet.id)
                }
            }
    }

    override suspend fun upgradePlayerGear(
        player: Player,
        updatedPersonalInventory: InventoryMap,
        updatedBootsTier: Int,
        updatedWeaponTier: Int,
    ) {
        val spentRows = listOf(ItemKey.OAK_WOOD, ItemKey.RIVER_STONE).map { key ->
            PlayerInventoryRowDto(
                playerId = player.id,
                itemKey = key.dbKey,
                quantity = updatedPersonalInventory.quantityOf(key),
            )
        }
        supabase.from("player_inventory")
            .upsert(spentRows) {
                onConflict = "player_id,item_key"
            }

        supabase.from("players")
            .update(
                PlayerGearUpdateDto(
                    bootsTier = updatedBootsTier,
                    weaponTier = updatedWeaponTier,
                )
            ) {
                filter {
                    eq("id", player.id)
                }
            }
    }

    override suspend fun donateToTribe(
        tribeId: String,
        itemKey: ItemKey,
        amount: Long,
    ) {
        supabase.postgrest.rpc(
            function = "donate_to_tribe",
            parameters = DonateToTribeParamsDto(
                tribeId = tribeId,
                itemKey = itemKey.dbKey,
                amount = amount,
            ),
        )
    }
}
