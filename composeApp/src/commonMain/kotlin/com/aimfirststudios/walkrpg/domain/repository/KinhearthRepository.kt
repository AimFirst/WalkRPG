package com.aimfirststudios.walkrpg.domain.repository

import com.aimfirststudios.walkrpg.domain.engine.StaminaUpdateResult
import com.aimfirststudios.walkrpg.domain.engine.StepResolutionResult
import com.aimfirststudios.walkrpg.domain.model.AdventureSummary
import com.aimfirststudios.walkrpg.domain.model.BossChestReward
import com.aimfirststudios.walkrpg.domain.model.CombatGambit
import com.aimfirststudios.walkrpg.domain.model.CraftingJob
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.HexCoordinate
import com.aimfirststudios.walkrpg.domain.model.HeroBodyType
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetExpedition
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.PlayerDailyChallenge
import com.aimfirststudios.walkrpg.domain.model.PlayerHomestead
import com.aimfirststudios.walkrpg.domain.model.PlayerLoadout
import com.aimfirststudios.walkrpg.domain.model.PlayerOnboardingProgress
import com.aimfirststudios.walkrpg.domain.model.PlayerSkill
import com.aimfirststudios.walkrpg.domain.model.PlayerSkillsMap
import com.aimfirststudios.walkrpg.domain.model.Tribe
import com.aimfirststudios.walkrpg.domain.model.TribeActivityEvent
import com.aimfirststudios.walkrpg.domain.model.TribeBuildingsMap
import com.aimfirststudios.walkrpg.domain.model.TribeDailyQuest
import com.aimfirststudios.walkrpg.domain.model.TribeFusionCodexEntry
import com.aimfirststudios.walkrpg.domain.model.TribeGift
import com.aimfirststudios.walkrpg.domain.model.TribeMemberProfile
import com.aimfirststudios.walkrpg.domain.model.TribeMembership
import com.aimfirststudios.walkrpg.domain.model.TribePetWithCustody
import com.aimfirststudios.walkrpg.domain.model.TribeWorldBoss
import com.aimfirststudios.walkrpg.domain.model.UnlockedAchievement
import com.kinhearth.domain.catalog.BuildingType
import com.kinhearth.domain.catalog.EquipmentSlot
import com.kinhearth.domain.catalog.HomesteadFurnitureType
import com.kinhearth.domain.catalog.PetRarity
import com.kinhearth.domain.combat.ArenaSkirmishResolution
import kotlinx.coroutines.flow.Flow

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
    val exploredHexes: List<ExploredHex> = emptyList(),
    val activeExpeditions: List<PetExpedition> = emptyList(),
    val tribeActivityFeed: List<TribeActivityEvent> = emptyList(),
    val activeWorldBoss: TribeWorldBoss? = null,
    val tribeMembers: List<TribeMemberProfile> = emptyList(),
    val playerHomestead: PlayerHomestead? = null,
    val incomingGifts: List<TribeGift> = emptyList(),
    val sentGifts: List<TribeGift> = emptyList(),
    val fusionCodex: List<TribeFusionCodexEntry> = emptyList(),
    val onboardingProgress: PlayerOnboardingProgress? = null,
    val dailyChallenges: List<PlayerDailyChallenge> = emptyList(),
    val dailyChestClaimedToday: Boolean = false,
    val currentChallengeDate: String = "",
    val unlockedAchievements: List<UnlockedAchievement> = emptyList(),
    val sharedTribeQuests: List<TribeDailyQuest> = emptyList(),
    val lifetimeClaimedCraftsCount: Long = 0L,
    val lifetimeDefeatedBossesCount: Long = 0L,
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
        resolvedHexCoordinate: HexCoordinate? = null,
        adventureSummary: AdventureSummary? = null,
        staminaUpdate: StaminaUpdateResult? = null,
    )

    suspend fun updateActiveAdventureHex(
        playerId: String,
        coordinate: HexCoordinate,
    )

    suspend fun dismissAdventureSummary(playerId: String)

    suspend fun consumeTrailblazersStew(
        playerId: String,
        cozyBedLevel: Int = 1,
    ): Int

    suspend fun persistArenaSkirmish(
        player: Player,
        resolution: ArenaSkirmishResolution,
        staminaCost: Int,
        maxStamina: Int,
        cozyBedLevel: Int,
        currentPersonalInventory: InventoryMap,
        updatedCombatSkill: PlayerSkill,
    ): Int

    suspend fun equipPartnerPet(tribeId: String, petId: String)

    suspend fun returnPartnerPetToSanctuary(tribeId: String, petId: String)

    suspend fun feedPetTreat(
        playerId: String,
        treatItemId: String,
        updatedTreatCount: Long,
        updatedPet: Pet,
        updatedBeastTamingSkill: PlayerSkill,
    )

    suspend fun renamePet(petId: String, newName: String)

    suspend fun adoptSanctuaryEgg(
        playerId: String,
        tribeId: String,
        species: String,
        updatedSunberryCount: Long,
    ): Pet

    suspend fun adoptSanctuaryEggWithShards(
        playerId: String,
        tribeId: String,
        species: String,
        updatedEggShardCount: Long,
    ): Pet

    suspend fun assignPetToCampForaging(tribeId: String, petId: String)

    suspend fun removePetFromCampForaging(tribeId: String, petId: String)

    suspend fun updateIncubatorPets(updatedPets: List<Pet>)

    suspend fun equipItem(
        playerId: String,
        slot: EquipmentSlot,
        itemKey: String,
    )

    suspend fun unequipSlot(
        playerId: String,
        slot: EquipmentSlot,
    )

    suspend fun setEquipmentRunes(
        playerId: String,
        slot: EquipmentSlot,
        socketedRuneIds: List<String>,
        consumedRuneKey: String? = null,
        refundedRuneKey: String? = null,
        updatedInventory: InventoryMap,
    )

    suspend fun savePlayerSkill(
        playerId: String,
        updatedSkill: PlayerSkill,
    )

    suspend fun startCraftingJob(
        playerId: String,
        recipeKey: String,
        updatedPersonalInventory: InventoryMap,
        spentItemIds: Set<String>,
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
        oreCost: Long = 0L,
        berryCost: Long = 0L,
        starlightShardCost: Long = 0L,
    ): Int

    suspend fun donateToTribe(
        tribeId: String,
        itemKey: ItemKey,
        amount: Long,
    )

    suspend fun donateItemToTribe(
        tribeId: String,
        itemId: String,
        amount: Long,
    )

    suspend fun unlockTribeHex(
        tribeId: String,
        coordinate: HexCoordinate,
        biome: HexBiome,
        tier: Int,
        scoutingCost: Long,
    )

    suspend fun dispatchPetExpedition(
        tribeId: String,
        petId: String,
        dispatchedByPlayerId: String,
        targetCoordinate: HexCoordinate,
        startedAtEpochMillis: Long,
        finishesAtEpochMillis: Long,
    ): PetExpedition

    suspend fun claimPetExpedition(
        playerId: String,
        tribeId: String,
        expeditionId: String,
        updatedPet: Pet,
        resourceDrops: Map<ItemKey, Long>,
        currentPersonalInventory: InventoryMap,
        updatedBeastTamingSkill: PlayerSkill,
    )

    suspend fun logTribeActivity(
        tribeId: String,
        actorPlayerId: String?,
        eventType: String,
        summary: String,
    )

    fun observeTribeActivity(tribeId: String): Flow<TribeActivityEvent>

    fun observeExploredHexes(tribeId: String): Flow<ExploredHex>

    suspend fun dealWorldBossDamage(
        bossId: String,
        damage: Long,
    ): TribeWorldBoss

    suspend fun claimWorldBossReward(
        playerId: String,
        tribeId: String,
        bossId: String,
        reward: BossChestReward,
        currentPersonalInventory: InventoryMap,
        updatedPlayer: Player,
    ): TribeWorldBoss

    suspend fun fuseTribePets(
        tribeId: String,
        petAId: String,
        petBId: String,
        newName: String,
        resultSpecies: String,
        resultRarity: PetRarity,
        inheritedTraits: List<String>,
    ): Pet

    suspend fun ascendTribePet(
        playerId: String,
        tribeId: String,
        petId: String,
        essenceKey: String,
        essenceCost: Int,
        shardCost: Int,
        updatedPet: Pet,
        updatedBondingSkill: PlayerSkill,
    ): Pet

    fun observeWorldBoss(tribeId: String): Flow<TribeWorldBoss>

    suspend fun updateCombatGambit(
        playerId: String,
        gambit: CombatGambit,
    )

    suspend fun updateHeroCustomization(
        playerId: String,
        bodyType: HeroBodyType,
        accentHex: String,
    )

    suspend fun upsertPlayerHomestead(
        homestead: PlayerHomestead,
        updatedPersonalInventory: InventoryMap? = null,
        spentItemIds: Set<String> = emptySet(),
    ): PlayerHomestead

    suspend fun upgradeHomesteadFurniture(
        playerId: String,
        furnitureType: HomesteadFurnitureType,
        pointCost: Int,
    ): Int

    suspend fun upsertOnboardingProgress(progress: PlayerOnboardingProgress)

    suspend fun upsertDailyChallenges(challenges: List<PlayerDailyChallenge>)

    suspend fun claimDailyChallengeReward(
        playerId: String,
        challengeId: String,
        rewardItemId: String,
        updatedItemQuantity: Long,
    )

    suspend fun claimDailySupplyChest(
        playerId: String,
        tribeId: String,
        challengeDate: String,
        rewardItems: Map<String, Long>,
        currentPersonalInventory: InventoryMap,
        scoutingPoints: Long,
        currentTribeInventory: InventoryMap,
    )

    suspend fun recordUnlockedAchievements(
        playerId: String,
        achievements: List<UnlockedAchievement>,
        achievementPointsAwarded: Int,
    )

    suspend fun grantPersonalRewards(
        playerId: String,
        tribeId: String?,
        rewardItems: Map<String, Long>,
        currentPersonalInventory: InventoryMap,
        scoutingPoints: Long,
        currentTribeInventory: InventoryMap,
    )

    suspend fun sendTribeGift(
        tribeId: String,
        recipientPlayerId: String,
        itemKey: String,
        quantity: Long,
        message: String,
    ): TribeGift

    suspend fun claimTribeGift(giftId: String): TribeGift

    fun observeTribeGifts(tribeId: String, recipientPlayerId: String): Flow<TribeGift>

    suspend fun contributeToTribeDailyQuest(
        tribeId: String,
        questDate: String,
        questKey: String,
        delta: Long,
    ): TribeDailyQuest

    suspend fun claimTribeDailyQuestReward(
        questId: String,
        rewardItems: Map<String, Long>,
    ): TribeDailyQuest

    fun observeTribeDailyQuests(tribeId: String): Flow<TribeDailyQuest>

    suspend fun addSandboxTribeMember(
        tribeId: String,
        displayName: String,
    ): TribeMemberProfile? = null

    suspend fun fastForwardExpeditionForSandbox(
        expeditionId: String,
        nowEpochMillis: Long,
    ) {}
}
