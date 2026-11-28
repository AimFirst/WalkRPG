package com.aimfirststudios.walkrpg

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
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
import com.aimfirststudios.walkrpg.domain.steps.MockStepSource
import com.aimfirststudios.walkrpg.domain.steps.StepSource
import com.aimfirststudios.walkrpg.presentation.KinhearthUiState
import com.aimfirststudios.walkrpg.presentation.KinhearthViewModel
import com.aimfirststudios.walkrpg.presentation.MainDestination
import com.aimfirststudios.walkrpg.presentation.ScreenStage
import com.aimfirststudios.walkrpg.ui.screens.AuthScreen
import com.aimfirststudios.walkrpg.ui.screens.CampHomeScreen
import com.aimfirststudios.walkrpg.ui.screens.CharacterSkillsScreen
import com.aimfirststudios.walkrpg.ui.screens.ForgeCraftingScreen
import com.aimfirststudios.walkrpg.ui.screens.TribeOnboardingScreen
import com.aimfirststudios.walkrpg.ui.screens.TribeVillageScreen
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.aimfirststudios.walkrpg.ui.theme.KinhearthTheme

@Composable
fun App(
    platformStepSource: StepSource = MockStepSource(),
    appConfig: PlatformAppConfig = getPlatformAppConfig(),
    kinhearthViewModel: KinhearthViewModel = viewModel {
        KinhearthViewModel(
            appConfig = appConfig,
            platformStepSource = platformStepSource,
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
                                CampHomeScreen(
                                    player = player,
                                    playerSkills = state.playerSkills,
                                    playerLoadout = state.playerLoadout,
                                    tribe = tribe,
                                    tribeBuildings = state.tribeBuildings,
                                    personalInventory = state.personalInventory,
                                    selectedZone = state.selectedZone,
                                    tribePets = state.tribePets,
                                    pendingDebugSteps = state.pendingDebugSteps,
                                    healthSensorState = state.healthSensorState,
                                    lastWalkReport = state.lastWalkReport,
                                    companionReaction = state.companionReaction,
                                    companionReactionCount = state.companionReactionCount,
                                    isBusy = state.isBusy,
                                    onSelectZone = viewModel::selectStarterZone,
                                    onCashInSteps = viewModel::cashInSteps,
                                    onAddDebugSteps = viewModel::addDebugSteps,
                                    onRequestHealthPermissions = viewModel::requestHealthPermissions,
                                    onTapCompanion = viewModel::tapCompanion,
                                    onFeedTreat = viewModel::feedActivePartnerTreat,
                                    onEquipPet = viewModel::equipPartnerPet,
                                    onReturnPartnerPet = viewModel::returnActivePartnerToSanctuary,
                                )
                            }

                            MainDestination.CHARACTER -> {
                                CharacterSkillsScreen(
                                    player = player,
                                    playerSkills = state.playerSkills,
                                    playerLoadout = state.playerLoadout,
                                    tribeBuildings = state.tribeBuildings,
                                    personalInventory = state.personalInventory,
                                    isBusy = state.isBusy,
                                    onEquipItem = viewModel::equipGearItem,
                                    onUnequipSlot = viewModel::unequipGearSlot,
                                )
                            }

                            MainDestination.FORGE -> {
                                ForgeCraftingScreen(
                                    playerSkills = state.playerSkills,
                                    tribeBuildings = state.tribeBuildings,
                                    personalInventory = state.personalInventory,
                                    activeCraftingJobs = state.activeCraftingJobs,
                                    isBusy = state.isBusy,
                                    onStartCraft = viewModel::startCraft,
                                    onClaimCraft = viewModel::claimCraft,
                                )
                            }

                            MainDestination.VILLAGE -> {
                                TribeVillageScreen(
                                    tribe = tribe,
                                    membership = state.activeMembership,
                                    personalInventory = state.personalInventory,
                                    tribeInventory = state.tribeInventory,
                                    tribeBuildings = state.tribeBuildings,
                                    isBusy = state.isBusy,
                                    onUpgradeBuilding = viewModel::upgradeTribeBuilding,
                                    onDonateResource = viewModel::donateResourceToTribe,
                                )
                            }
                        }
                    }
                }
            }
        }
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
