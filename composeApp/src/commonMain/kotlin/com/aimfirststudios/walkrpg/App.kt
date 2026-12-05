package com.aimfirststudios.walkrpg

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aimfirststudios.walkrpg.config.PlatformAppConfig
import com.aimfirststudios.walkrpg.config.getPlatformAppConfig
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.PlayerHomestead
import com.aimfirststudios.walkrpg.domain.steps.StepSource
import com.aimfirststudios.walkrpg.domain.steps.createDefaultStepSource
import com.aimfirststudios.walkrpg.domain.wear.NoOpWearSyncBridge
import com.aimfirststudios.walkrpg.domain.wear.WearCommand
import com.aimfirststudios.walkrpg.domain.wear.WearSyncBridge
import com.aimfirststudios.walkrpg.presentation.CampSubTab
import com.aimfirststudios.walkrpg.presentation.HeroSubTab
import com.aimfirststudios.walkrpg.presentation.KinhearthUiState
import com.aimfirststudios.walkrpg.presentation.KinhearthViewModel
import com.aimfirststudios.walkrpg.presentation.MainDestination
import com.aimfirststudios.walkrpg.presentation.ScreenStage
import com.aimfirststudios.walkrpg.ui.animation.AchievementQuestBannerHost
import com.aimfirststudios.walkrpg.ui.animation.MilestoneCelebrationOverlay
import com.aimfirststudios.walkrpg.ui.components.SmartBannerActionTarget
import com.aimfirststudios.walkrpg.ui.screens.ArenaScreen
import com.aimfirststudios.walkrpg.ui.screens.AuthScreen
import com.aimfirststudios.walkrpg.ui.screens.CampHomeScreen
import com.aimfirststudios.walkrpg.ui.screens.CodexScreen
import com.aimfirststudios.walkrpg.ui.screens.ForgeCraftingScreen
import com.aimfirststudios.walkrpg.ui.screens.HeroScreen
import com.aimfirststudios.walkrpg.ui.screens.PersonalHomesteadScreen
import com.aimfirststudios.walkrpg.ui.screens.QuestsAchievementsScreen
import com.aimfirststudios.walkrpg.ui.screens.SanctuaryScreen
import com.aimfirststudios.walkrpg.ui.screens.TribeOnboardingScreen
import com.aimfirststudios.walkrpg.ui.screens.TribeVillageScreen
import com.aimfirststudios.walkrpg.ui.screens.WorldMapScreen
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.aimfirststudios.walkrpg.ui.theme.KinhearthTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

@Composable
fun App(
    platformStepSource: StepSource = createDefaultStepSource(),
    appConfig: PlatformAppConfig = getPlatformAppConfig(),
    wearSyncBridge: WearSyncBridge = NoOpWearSyncBridge,
    externalSyncTrigger: Flow<Unit> = emptyFlow(),
    wearCommands: Flow<WearCommand> = emptyFlow(),
    kinhearthViewModel: KinhearthViewModel = viewModel {
        KinhearthViewModel(
            appConfig = appConfig,
            platformStepSource = platformStepSource,
            wearSyncBridge = wearSyncBridge,
            externalSyncTrigger = externalSyncTrigger,
            wearCommands = wearCommands,
        )
    },
) {
    val state by kinhearthViewModel.uiState.collectAsState()

    KinhearthTheme {
        KinhearthRootContent(
            state = state,
            viewModel = kinhearthViewModel,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KinhearthRootContent(
    state: KinhearthUiState,
    viewModel: KinhearthViewModel,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
            if (state.stage == ScreenStage.MAIN_GAME) {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "Kinhearth",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = KinhearthPalette.HearthAmber,
                            )
                            if (state.isLocalSandboxMode) {
                                Text(
                                    text = "Local Desk Sandbox Mode",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KinhearthPalette.MossGreen,
                                )
                            }
                        }
                    },
                    actions = {
                        if (state.tribes.size > 1) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                state.tribes.take(2).forEach { tribe ->
                                    FilterChip(
                                        selected = tribe.id == state.activeTribe?.id,
                                        onClick = { viewModel.selectActiveTribe(tribe.id) },
                                        label = { Text(tribe.name) },
                                    )
                                }
                            }
                        }
                        TextButton(onClick = viewModel::signOut, enabled = !state.isBusy) {
                            Text("Sign Out")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                )
            }
        },
        bottomBar = {
            if (state.stage == ScreenStage.MAIN_GAME) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                ) {
                    MainDestination.entries.forEach { destination ->
                        val selected = state.activeDestination == destination
                        NavigationBarItem(
                            selected = selected,
                            onClick = { viewModel.selectDestination(destination) },
                            icon = { Text(text = destination.icon) },
                            label = { Text(destination.label) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (state.isBusy) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = KinhearthPalette.HearthAmber,
                )
            }

            FeedbackBanner(
                errorMessage = state.errorMessage,
                statusMessage = state.statusMessage,
                onDismiss = viewModel::dismissMessages,
            )

            when (state.stage) {
                ScreenStage.LOADING_SESSION -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = KinhearthPalette.HearthAmber)
                    }
                }

                ScreenStage.AUTH -> {
                    AuthScreen(
                        isSupabaseConfigured = state.isSupabaseConfigured,
                        isBusy = state.isBusy,
                        onSignIn = viewModel::signIn,
                        onSignUp = viewModel::signUp,
                        onEnterLocalSandbox = viewModel::enterLocalSandboxMode,
                    )
                }

                ScreenStage.TRIBE_ONBOARDING -> {
                    TribeOnboardingScreen(
                        player = state.player,
                        isBusy = state.isBusy,
                        onCreateTribe = viewModel::createTribe,
                        onJoinTribe = viewModel::joinTribe,
                        onSignOut = viewModel::signOut,
                    )
                }

                ScreenStage.MAIN_GAME -> {
                    val player = state.player
                    val tribe = state.activeTribe
                    if (player != null && tribe != null) {
                        when (state.activeDestination) {
                            MainDestination.CAMP -> {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    SingleChoiceSegmentedButtonRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                    ) {
                                        CampSubTab.entries.forEachIndexed { index, tab ->
                                            val label = if (tab == CampSubTab.QUESTS && state.claimableQuestsCount > 0) {
                                                "${tab.label} (${state.claimableQuestsCount})"
                                            } else {
                                                tab.label
                                            }
                                            SegmentedButton(
                                                selected = state.activeCampSubTab == tab,
                                                onClick = { viewModel.selectCampSubTab(tab) },
                                                shape = SegmentedButtonDefaults.itemShape(
                                                    index = index,
                                                    count = CampSubTab.entries.size,
                                                ),
                                            ) {
                                                Text(label)
                                            }
                                        }
                                    }

                                    when (state.activeCampSubTab) {
                                        CampSubTab.CAMP -> {
                                            CampHomeScreen(
                                                player = player,
                                                playerSkills = state.playerSkills,
                                                playerLoadout = state.playerLoadout,
                                                tribe = tribe,
                                                tribeBuildings = state.tribeBuildings,
                                                personalInventory = state.personalInventory,
                                                exploredHexes = state.exploredHexes,
                                                activeAdventureHex = state.activeAdventureHex,
                                                tribePets = state.tribePets,
                                                activeWorldBoss = state.activeWorldBoss,
                                                tribeActivityFeed = state.tribeActivityFeed,
                                                tribeMembers = state.tribeMembers,
                                                incomingGifts = state.incomingGifts,
                                                sentGifts = state.sentGifts,
                                                isRealtimeConnected = state.isRealtimeConnected,
                                                isLocalSandboxMode = state.isLocalSandboxMode,
                                                pendingDebugSteps = state.pendingDebugSteps,
                                                pendingDebugWorkoutMinutes = state.pendingDebugWorkoutMinutes,
                                                healthSensorState = state.healthSensorState,
                                                lastWalkReport = state.lastWalkReport,
                                                companionReaction = state.companionReaction,
                                                companionReactionCount = state.companionReactionCount,
                                                onboardingProgress = state.onboardingProgress,
                                                dailyChallenges = state.dailyChallenges,
                                                dailyChestClaimedToday = state.dailyChestClaimedToday,
                                                activeCraftingJobs = state.activeCraftingJobs,
                                                activeExpeditions = state.activeExpeditions,
                                                achievementBonuses = state.achievementBonuses,
                                                homesteadPerks = state.homesteadPerks,
                                                playerHomestead = state.playerHomestead,
                                                unlockedAchievements = state.unlockedAchievements,
                                                cozyBedLevel = state.cozyBedLevel,
                                                bonusMaxStamina = state.bonusMaxStamina,
                                                encounterQueue = state.pendingAdventureEncounters,
                                                lastMarchVignette = state.lastMarchVignette,
                                                lastAdventureSummary = state.lastAdventureSummary,
                                                isAdventureSummaryModalVisible = state.isAdventureSummaryModalVisible,
                                                strideRemainderSteps = state.strideRemainderSteps,
                                                effectiveStepsPerAction = state.effectiveStepsPerAction,
                                                bootsStepsReduction = state.bootsStepsReduction,
                                                isAutoSyncing = state.isAutoSyncing,
                                                isBusy = state.isBusy,
                                                onConsumeAdventureEncounter = viewModel::consumeAdventureEncounter,
                                                onSmartBannerAction = { target ->
                                                    when (target) {
                                                        SmartBannerActionTarget.QUESTS_DAILY,
                                                        SmartBannerActionTarget.QUESTS_TRAILBLAZER ->
                                                            viewModel.selectCampSubTab(CampSubTab.QUESTS)
                                                        SmartBannerActionTarget.HERO_FORGE ->
                                                            viewModel.selectHeroSubTab(HeroSubTab.FORGE_ALCHEMY)
                                                        SmartBannerActionTarget.SANCTUARY ->
                                                            viewModel.selectDestination(MainDestination.SANCTUARY)
                                                        SmartBannerActionTarget.MAP ->
                                                            viewModel.selectDestination(MainDestination.MAP)
                                                        SmartBannerActionTarget.VILLAGE ->
                                                            viewModel.selectDestination(MainDestination.VILLAGE)
                                                        SmartBannerActionTarget.CAMP_SYNC ->
                                                            viewModel.cashInSteps()
                                                    }
                                                },
                                                onSelectAdventureHex = viewModel::selectAdventureHex,
                                                onOpenArena = { viewModel.selectDestination(MainDestination.ARENA) },
                                                onOpenWorldMap = { viewModel.selectDestination(MainDestination.MAP) },
                                                onOpenSanctuary = { viewModel.selectDestination(MainDestination.SANCTUARY) },
                                                onOpenVillage = { viewModel.selectDestination(MainDestination.VILLAGE) },
                                                onConsumeStew = viewModel::consumeTrailblazersStew,
                                                onOpenLastAdventureSummary = viewModel::openLastAdventureSummary,
                                                onDismissAdventureSummary = viewModel::dismissAdventureSummary,
                                                onAddDebugSteps = viewModel::addDebugSteps,
                                                onAddDebugWorkout = viewModel::addDebugWorkout,
                                                onRequestHealthPermissions = viewModel::requestHealthPermissions,
                                                onTapCompanion = viewModel::tapCompanion,
                                                onFeedTreat = viewModel::feedActivePartnerTreat,
                                                onEquipPet = viewModel::equipPartnerPet,
                                                onReturnPartnerPet = viewModel::returnActivePartnerToSanctuary,
                                                onClaimBossChest = viewModel::claimWorldBossChest,
                                                onClaimGift = viewModel::claimTribeGift,
                                                onSendGift = viewModel::sendTribeGift,
                                            )
                                        }

                                        CampSubTab.QUESTS -> {
                                            QuestsAchievementsScreen(
                                                playerId = player.id,
                                                tribeId = tribe.id,
                                                onboardingProgress = state.onboardingProgress,
                                                dailyChallenges = state.dailyChallenges,
                                                dailyChestClaimedToday = state.dailyChestClaimedToday,
                                                sharedTribeQuests = state.sharedTribeQuests,
                                                unlockedAchievements = state.unlockedAchievements,
                                                achievementBonuses = state.achievementBonuses,
                                                achievementPoints = state.playerHomestead?.achievementPoints ?: 0,
                                                progressionCounters = state.progressionCounters,
                                                isBusy = state.isBusy,
                                                onClaimDailyChallenge = viewModel::claimDailyChallenge,
                                                onClaimDailySupplyChest = viewModel::claimDailySupplyChest,
                                                onClaimSharedTribeQuest = viewModel::claimSharedTribeQuest,
                                                onNavigateToOnboardingTarget = viewModel::navigateToOnboardingTarget,
                                                onOpenHomestead = { viewModel.selectCampSubTab(CampSubTab.HOMESTEAD) },
                                            )
                                        }

                                        CampSubTab.HOMESTEAD -> {
                                            PersonalHomesteadScreen(
                                                player = player,
                                                homestead = state.playerHomestead ?: PlayerHomestead(playerId = player.id),
                                                personalInventory = state.personalInventory,
                                                unlockedAchievements = state.unlockedAchievements,
                                                isBusy = state.isBusy,
                                                onUpgradeFurniture = viewModel::upgradeHomesteadFurniture,
                                                onUpgradeCabin = viewModel::upgradePlayerHomestead,
                                                onOpenAchievements = { viewModel.selectCampSubTab(CampSubTab.QUESTS) },
                                            )
                                        }
                                    }
                                }
                            }

                            MainDestination.ARENA -> {
                                ArenaScreen(
                                    player = player,
                                    playerSkills = state.playerSkills,
                                    playerLoadout = state.playerLoadout,
                                    tribeBuildings = state.tribeBuildings,
                                    personalInventory = state.personalInventory,
                                    exploredHexes = state.exploredHexes,
                                    unlockedAchievements = state.unlockedAchievements,
                                    activePartnerPet = state.activePartnerPet,
                                    cozyBedLevel = state.cozyBedLevel,
                                    bonusMaxStamina = state.bonusMaxStamina,
                                    activeSkirmish = state.activeSkirmish,
                                    isBusy = state.isBusy,
                                    onStartBounty = viewModel::startBountySkirmish,
                                    onStartWarden = viewModel::startApexWardenSkirmish,
                                    onConsumeStew = viewModel::consumeTrailblazersStew,
                                    onDismissSkirmish = viewModel::dismissActiveSkirmish,
                                    onSkirmishPlaybackFinished = viewModel::onArenaSkirmishPlaybackFinished,
                                )
                            }

                            MainDestination.MAP -> {
                                WorldMapScreen(
                                    exploredHexes = state.exploredHexes,
                                    frontierHexes = state.frontierHexes,
                                    activeAdventureCoord = state.activeAdventureCoord,
                                    activeExpeditions = state.activeExpeditions,
                                    scoutingPoints = state.tribeInventory.quantityOf(ItemKey.SCOUTING_POINTS),
                                    isBusy = state.isBusy,
                                    onTravelToHex = viewModel::selectAdventureHex,
                                    onUnlockFrontierHex = viewModel::unlockFrontierHex,
                                )
                            }

                            MainDestination.SANCTUARY -> {
                                SanctuaryScreen(
                                    player = player,
                                    tribePets = state.tribePets,
                                    fusionCodex = state.fusionCodex,
                                    exploredHexes = state.exploredHexes,
                                    activeExpeditions = state.activeExpeditions,
                                    personalInventory = state.personalInventory,
                                    tribeBuildings = state.tribeBuildings,
                                    maxCampForagingSlots = state.maxCampForagingSlots,
                                    isLocalSandboxMode = state.isLocalSandboxMode,
                                    isBusy = state.isBusy,
                                    onEquipPet = viewModel::equipPartnerPet,
                                    onReturnPartnerPet = viewModel::returnActivePartnerToSanctuary,
                                    onRenamePet = viewModel::renamePet,
                                    onFeedTreat = viewModel::feedPetTreat,
                                    onAdoptEgg = viewModel::adoptSanctuaryEgg,
                                    onAdoptEggWithShards = viewModel::adoptSanctuaryEggWithShards,
                                    onAssignCampForaging = viewModel::assignPetToCampForaging,
                                    onRemoveCampForaging = viewModel::removePetFromCampForaging,
                                    onDispatchExpedition = viewModel::dispatchExpedition,
                                    onClaimExpedition = viewModel::claimExpedition,
                                    onFastForwardSandboxExpedition = viewModel::fastForwardSandboxExpedition,
                                    onFusePets = viewModel::fuseTribePets,
                                    onAscendPet = viewModel::ascendPet,
                                )
                            }

                            MainDestination.HERO -> {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    SingleChoiceSegmentedButtonRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                    ) {
                                        HeroSubTab.entries.forEachIndexed { index, tab ->
                                            SegmentedButton(
                                                selected = state.activeHeroSubTab == tab,
                                                onClick = { viewModel.selectHeroSubTab(tab) },
                                                shape = SegmentedButtonDefaults.itemShape(
                                                    index = index,
                                                    count = HeroSubTab.entries.size,
                                                ),
                                            ) {
                                                Text(tab.label)
                                            }
                                        }
                                    }
                                    when (state.activeHeroSubTab) {
                                        HeroSubTab.GEAR_SKILLS -> {
                                            HeroScreen(
                                                player = player,
                                                playerSkills = state.playerSkills,
                                                playerLoadout = state.playerLoadout,
                                                tribeBuildings = state.tribeBuildings,
                                                personalInventory = state.personalInventory,
                                                exploredHexes = state.exploredHexes,
                                                activeAdventureHex = state.activeAdventureHex,
                                                activePartnerPet = state.activePartnerPet,
                                                tribeMembers = state.tribeMembers,
                                                playerHomestead = state.playerHomestead,
                                                unlockedAchievements = state.unlockedAchievements,
                                                collectionBonuses = state.collectionBonuses,
                                                skillLevelUpCounts = state.skillLevelUpCounts,
                                                isBusy = state.isBusy,
                                                onEquipItem = viewModel::equipGearItem,
                                                onUnequipSlot = viewModel::unequipGearSlot,
                                                onSocketRune = viewModel::socketRune,
                                                onUnsocketRune = viewModel::unsocketRune,
                                                onUpdateCombatGambit = viewModel::updateCombatGambit,
                                                onUpdateHeroCustomization = viewModel::updateHeroCustomization,
                                                onSendGift = viewModel::sendTribeGift,
                                            )
                                        }

                                        HeroSubTab.FORGE_ALCHEMY -> {
                                            ForgeCraftingScreen(
                                                playerSkills = state.playerSkills,
                                                tribeBuildings = state.tribeBuildings,
                                                personalInventory = state.personalInventory,
                                                activeCraftingJobs = state.activeCraftingJobs,
                                                achievementBonuses = state.achievementBonuses,
                                                homesteadPerks = state.homesteadPerks,
                                                isBusy = state.isBusy,
                                                onStartCraft = viewModel::startCraft,
                                                onClaimCraft = viewModel::claimCraft,
                                            )
                                        }

                                        HeroSubTab.CODEX -> {
                                            CodexScreen(
                                                collectionLog = state.collectionLog,
                                            )
                                        }
                                    }
                                }
                            }

                            MainDestination.VILLAGE -> {
                                TribeVillageScreen(
                                    playerId = player.id,
                                    player = player,
                                    playerSkills = state.playerSkills,
                                    playerLoadout = state.playerLoadout,
                                    tribe = tribe,
                                    membership = state.activeMembership,
                                    personalInventory = state.personalInventory,
                                    tribeInventory = state.tribeInventory,
                                    tribeBuildings = state.tribeBuildings,
                                    tribePets = state.tribePets,
                                    exploredHexes = state.exploredHexes,
                                    activeWorldBoss = state.activeWorldBoss,
                                    tribeActivityFeed = state.tribeActivityFeed,
                                    tribeMembers = state.tribeMembers,
                                    incomingGifts = state.incomingGifts,
                                    sentGifts = state.sentGifts,
                                    isRealtimeConnected = state.isRealtimeConnected,
                                    isLocalSandboxMode = state.isLocalSandboxMode,
                                    isBusy = state.isBusy,
                                    onUpgradeBuilding = viewModel::upgradeTribeBuilding,
                                    onDonateResource = viewModel::donateResourceToTribe,
                                    onDonateItem = viewModel::donateItemToTribe,
                                    onClaimBossChest = viewModel::claimWorldBossChest,
                                    onUpgradeHomestead = viewModel::upgradePlayerHomestead,
                                    onUpgradeHomesteadFurniture = viewModel::upgradeHomesteadFurniture,
                                    onSendGift = viewModel::sendTribeGift,
                                    onClaimGift = viewModel::claimTribeGift,
                                    onAddSandboxDemoNeighbor = { viewModel.addSandboxFamilyNeighbor() },
                                    activeAdventureHex = state.activeAdventureHex,
                                    activeExpeditions = state.activeExpeditions,
                                    recentBossDamage = state.lastWalkReport?.worldBossDamageDealt ?: 0L,
                                    recentBossDamageTriggerKey = state.lastWalkReport?.reportId ?: 0L,
                                )
                            }
                        }
                    }
                }
            }
        }
        }

        AchievementQuestBannerHost(
            banner = state.activeBanner,
            onDismiss = viewModel::dismissCurrentBanner,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding(),
        )

        MilestoneCelebrationOverlay(
            event = state.activeCelebration,
            onDismiss = viewModel::dismissCurrentCelebration,
        )
    }
}

@Composable
private fun FeedbackBanner(
    errorMessage: String?,
    statusMessage: String?,
    onDismiss: () -> Unit,
) {
    val text = errorMessage ?: statusMessage ?: return
    val isError = errorMessage != null
    Surface(
        color = if (isError) {
            MaterialTheme.colorScheme.error.copy(alpha = 0.20f)
        } else {
            KinhearthPalette.MossGreenDark
        },
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) MaterialTheme.colorScheme.error else KinhearthPalette.Parchment,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onDismiss) {
                Text("Dismiss", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
