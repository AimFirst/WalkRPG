package com.aimfirststudios.walkrpg.presentation

import com.aimfirststudios.walkrpg.domain.engine.PetActiveModifiers
import com.aimfirststudios.walkrpg.domain.engine.PlayerStatsCalculator
import com.aimfirststudios.walkrpg.domain.engine.WorldMapGenerator
import com.aimfirststudios.walkrpg.domain.model.AdventureSummary
import com.aimfirststudios.walkrpg.domain.model.CraftingJob
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.FrontierHexPreview
import com.aimfirststudios.walkrpg.domain.model.HexCoordinate
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.LootStack
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetExpedition
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.PlayerDailyChallenge
import com.aimfirststudios.walkrpg.domain.model.PlayerHomestead
import com.aimfirststudios.walkrpg.domain.model.PlayerLoadout
import com.aimfirststudios.walkrpg.domain.model.PlayerOnboardingProgress
import com.aimfirststudios.walkrpg.domain.model.PlayerSkillsMap
import com.aimfirststudios.walkrpg.domain.model.ProgressionCounters
import com.aimfirststudios.walkrpg.domain.model.StarterZone
import com.aimfirststudios.walkrpg.domain.model.Tribe
import com.aimfirststudios.walkrpg.domain.model.TribeActivityEvent
import com.aimfirststudios.walkrpg.domain.model.TribeBuildingsMap
import com.aimfirststudios.walkrpg.domain.model.TribeFusionCodexEntry
import com.aimfirststudios.walkrpg.domain.model.TribeGift
import com.aimfirststudios.walkrpg.domain.model.TribeMemberProfile
import com.aimfirststudios.walkrpg.domain.model.TribeMembership
import com.aimfirststudios.walkrpg.domain.model.TribePetWithCustody
import com.aimfirststudios.walkrpg.domain.model.TribeWorldBoss
import com.aimfirststudios.walkrpg.domain.model.UnlockedAchievement
import com.aimfirststudios.walkrpg.domain.steps.HealthSensorState
import com.aimfirststudios.walkrpg.ui.animation.AchievementQuestBannerEvent
import com.aimfirststudios.walkrpg.ui.animation.MilestoneCelebrationEvent
import com.kinhearth.domain.adventure.AdventureEncounter
import com.kinhearth.domain.catalog.AchievementCatalog
import com.kinhearth.domain.catalog.AchievementStatBonuses
import com.kinhearth.domain.catalog.CollectionLogBonuses
import com.kinhearth.domain.catalog.CollectionLogCatalog
import com.kinhearth.domain.catalog.CollectionLogSnapshot
import com.kinhearth.domain.catalog.HomesteadCatalog
import com.kinhearth.domain.catalog.HomesteadPerkBonuses
import com.kinhearth.domain.catalog.SkillType
import com.kinhearth.domain.combat.ArenaSkirmishResolution

enum class MainDestination(val label: String, val icon: String) {
    CAMP("Camp", "🏕️"),
    ARENA("Arena", "⚔️"),
    MAP("Map", "🗺️"),
    SANCTUARY("Pets", "🐾"),
    HERO("Hero", "🛡️"),
    VILLAGE("Tribe", "🏘️"),
}

enum class CampSubTab(val label: String) {
    CAMP("Camp"),
    QUESTS("Quests"),
    HOMESTEAD("Homestead"),
}

enum class HeroSubTab(val label: String) {
    GEAR_SKILLS("Gear & Skills"),
    FORGE_ALCHEMY("Forge & Alchemy"),
    CODEX("Codex"),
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

data class MarchVignetteState(
    val vignetteId: Long,
    val stepsWalked: Int,
    val staminaRecharged: Int,
    val lootHighlights: List<LootStack> = emptyList(),
    val masteryStarGained: Boolean = false,
    val discoveredEggSpecies: String? = null,
)

data class WalkReport(
    val reportId: Long = 0L,
    val zoneName: String,
    val stepsWalked: Long,
    val actionsResolved: Int,
    val xpGained: Long,
    val leveledUpTo: Int?,
    val drops: Map<ItemKey, Long>,
    val petHeadline: String?,
    val monstersDefeated: Int = 0,
    val skillXpGained: Map<SkillType, Long> = emptyMap(),
    val leveledUpSkills: Map<SkillType, Int> = emptyMap(),
    val workoutMinutesSynced: Int = 0,
    val overdriveStepsUsed: Int = 0,
    val overdriveStepsRemaining: Int = 0,
    val bonusEggDiscovered: Boolean = false,
    val worldBossDamageDealt: Long = 0L,
    val worldBossDefeated: Boolean = false,
    val staminaRecharged: Int = 0,
    val partnerElementMatched: Boolean = false,
    val partnerElementYieldBonusPct: Int = 0,
    val partnerBondBonusPct: Int = 0,
)

data class KinhearthUiState(
    val stage: ScreenStage = ScreenStage.LOADING_SESSION,
    val isSupabaseConfigured: Boolean = false,
    val isLocalSandboxMode: Boolean = false,
    val isBusy: Boolean = false,
    val isAutoSyncing: Boolean = false,
    val activeDestination: MainDestination = MainDestination.CAMP,
    val activeCampSubTab: CampSubTab = CampSubTab.CAMP,
    val activeHeroSubTab: HeroSubTab = HeroSubTab.GEAR_SKILLS,
    val selectedZone: StarterZone = StarterZone.WHISPERING_WOODS,
    val exploredHexes: List<ExploredHex> = emptyList(),
    val activeAdventureCoord: HexCoordinate = HexCoordinate.STARTER_WOODS,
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
    val progressionCounters: ProgressionCounters = ProgressionCounters(),
    val sharedTribeQuests: List<com.aimfirststudios.walkrpg.domain.model.TribeDailyQuest> = emptyList(),
    val isRealtimeConnected: Boolean = false,
    val userEmail: String? = null,
    val player: Player? = null,
    val playerSkills: PlayerSkillsMap = PlayerSkillsMap(),
    val playerLoadout: PlayerLoadout = PlayerLoadout.empty(),
    val tribes: List<Tribe> = emptyList(),
    val activeTribe: Tribe? = null,
    val activeMembership: TribeMembership? = null,
    val personalInventory: InventoryMap = InventoryMap(),
    val tribeInventory: InventoryMap = InventoryMap(),
    val tribeBuildings: TribeBuildingsMap = TribeBuildingsMap(),
    val tribePets: List<TribePetWithCustody> = emptyList(),
    val activeCraftingJobs: List<CraftingJob> = emptyList(),
    val pendingDebugSteps: Long = 0L,
    val pendingDebugWorkoutMinutes: Int = 0,
    val todaySyncedSteps: Long = 0L,
    val healthSensorState: HealthSensorState = HealthSensorState.NOT_APPLICABLE,
    val lastWalkReport: WalkReport? = null,
    val lastAdventureSummary: AdventureSummary? = null,
    val isAdventureSummaryModalVisible: Boolean = false,
    val strideRemainderSteps: Int = 0,
    val pendingAdventureEncounters: List<AdventureEncounter> = emptyList(),
    val lastMarchVignette: MarchVignetteState? = null,
    val lastStaminaRechargedFromSteps: Int = 0,
    val activeSkirmish: ArenaSkirmishResolution? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val companionReaction: CompanionReaction = CompanionReaction.IDLE,
    val companionReactionCount: Int = 0,
    val celebrationQueue: List<MilestoneCelebrationEvent> = emptyList(),
    val achievementBanners: List<AchievementQuestBannerEvent> = emptyList(),
    val skillLevelUpCounts: Map<SkillType, Int> = emptyMap(),
) {
    val activeCelebration: MilestoneCelebrationEvent?
        get() = celebrationQueue.firstOrNull()

    val activeBanner: AchievementQuestBannerEvent?
        get() = achievementBanners.firstOrNull()

    val activePartnerPet: Pet?
        get() = player?.let { currentPlayer ->
            tribePets.firstOrNull { it.isEquippedBy(currentPlayer.id) }?.pet
        }

    val activeAdventureHex: ExploredHex?
        get() = exploredHexes.firstOrNull { it.coordinate == activeAdventureCoord && !it.isCitadel }
            ?: exploredHexes.firstOrNull { !it.isCitadel }
            ?: exploredHexes.firstOrNull()

    val frontierHexes: List<FrontierHexPreview>
        get() {
            val tribeId = activeTribe?.id ?: return emptyList()
            if (exploredHexes.isEmpty()) return emptyList()
            return WorldMapGenerator.frontierHexes(tribeId, exploredHexes)
        }

    val unclaimedGiftCount: Int
        get() = incomingGifts.count { !it.claimed }

    val achievementBonuses: AchievementStatBonuses
        get() = AchievementCatalog.aggregateBonuses(unlockedAchievements)

    val homesteadPerks: HomesteadPerkBonuses
        get() = HomesteadCatalog.computePerkBonuses(playerHomestead)

    val tierMasteryBonuses: com.kinhearth.domain.catalog.TierMasteryGlobalBonuses
        get() = com.kinhearth.domain.catalog.ProgressionTierCatalog.aggregateMasteryPerks(exploredHexes)

    val collectionLog: CollectionLogSnapshot
        get() = CollectionLogCatalog.evaluate(
            exploredHexes = exploredHexes,
            personalInventory = personalInventory,
            playerLoadout = playerLoadout,
            tribePets = tribePets,
            fusionCodex = fusionCodex,
        )

    val collectionBonuses: CollectionLogBonuses
        get() = collectionLog.totalBonuses

    val bonusMaxStamina: Int
        get() = homesteadPerks.cabinStaminaCapBonus +
            com.kinhearth.domain.catalog.BuildingCatalog.centralCampfireStaminaBonus(
                tribeBuildings.levelOf(com.kinhearth.domain.catalog.BuildingType.CENTRAL_CAMPFIRE)
            ) +
            tierMasteryBonuses.maxStaminaFlatBonus +
            collectionBonuses.maxStaminaFlatBonus

    val campForagingPets: List<com.aimfirststudios.walkrpg.domain.model.TribePetWithCustody>
        get() {
            val pid = player?.id ?: return emptyList()
            return tribePets.filter { it.isCampForagingFor(pid) }
        }

    val maxCampForagingSlots: Int
        get() = com.aimfirststudios.walkrpg.domain.engine.CampForagingResolver.maxSlotsForSanctuaryLevel(
            tribeBuildings.levelOf(com.kinhearth.domain.catalog.BuildingType.PET_SANCTUARY)
        )

    val isDailyChestReady: Boolean
        get() = !dailyChestClaimedToday &&
            dailyChallenges.size == 3 &&
            dailyChallenges.all { it.isCompleted }

    val claimableQuestsCount: Int
        get() {
            val pid = player?.id
            val sharedReady = if (pid != null) sharedTribeQuests.count { it.canClaim(pid) } else 0
            return dailyChallenges.count { it.isCompleted && !it.claimed } +
                (if (isDailyChestReady) 1 else 0) +
                sharedReady
        }

    val cozyBedLevel: Int
        get() = playerHomestead?.cozyBedLevel ?: 1

    val bootsStepsReduction: Int
        get() = playerLoadout.aggregatedStats().stepsPerActionReduction

    val effectiveStepsPerAction: Int
        get() {
            val currentPlayer = player ?: return 50
            val stats = PlayerStatsCalculator.compute(
                player = currentPlayer,
                skills = playerSkills,
                loadout = playerLoadout,
                tribeBuildings = tribeBuildings,
                achievementBonuses = achievementBonuses,
                homesteadPerks = homesteadPerks,
                tierMasteryBonuses = tierMasteryBonuses,
                collectionBonuses = collectionBonuses,
            )
            val petMods = PetActiveModifiers.from(activePartnerPet, activeAdventureHex?.biome)
            return kotlin.math.max(
                10,
                stats.stepsPerAction - petMods.spiritStepsReduction - petMods.traitEffects.stepsPerActionReduction,
            )
        }
}
