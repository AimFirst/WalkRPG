package com.aimfirststudios.walkrpg.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.domain.engine.HexMasteryRules
import com.aimfirststudios.walkrpg.domain.engine.LevelProgression
import com.aimfirststudios.walkrpg.domain.engine.PetActiveModifiers
import com.aimfirststudios.walkrpg.domain.engine.PetProgression
import com.aimfirststudios.walkrpg.domain.engine.PlayerStatsCalculator
import com.aimfirststudios.walkrpg.domain.engine.WorldMapGenerator
import com.aimfirststudios.walkrpg.domain.model.AdventureSummary
import com.aimfirststudios.walkrpg.domain.model.CraftingJob
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.HexCoordinate
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.PetExpedition
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.PlayerDailyChallenge
import com.aimfirststudios.walkrpg.domain.model.PlayerHomestead
import com.aimfirststudios.walkrpg.domain.model.PlayerLoadout
import com.aimfirststudios.walkrpg.domain.model.PlayerOnboardingProgress
import com.aimfirststudios.walkrpg.domain.model.PlayerSkillsMap
import com.aimfirststudios.walkrpg.domain.model.Tribe
import com.aimfirststudios.walkrpg.domain.model.TribeActivityEvent
import com.aimfirststudios.walkrpg.domain.model.TribeBuildingsMap
import com.aimfirststudios.walkrpg.domain.model.TribeGift
import com.aimfirststudios.walkrpg.domain.model.TribeMemberProfile
import com.aimfirststudios.walkrpg.domain.model.TribePetWithCustody
import com.aimfirststudios.walkrpg.domain.model.TribeWorldBoss
import com.aimfirststudios.walkrpg.domain.model.UnlockedAchievement
import com.aimfirststudios.walkrpg.domain.steps.HealthSensorState
import com.aimfirststudios.walkrpg.presentation.CompanionReaction
import com.aimfirststudios.walkrpg.presentation.MarchVignetteState
import com.aimfirststudios.walkrpg.presentation.WalkReport
import com.kinhearth.domain.adventure.AdventureEncounter
import com.kinhearth.domain.stats.HeroStatCalculator
import com.aimfirststudios.walkrpg.ui.animation.AnimatedCounterText
import com.aimfirststudios.walkrpg.ui.animation.AnimatedLongCounterText
import com.aimfirststudios.walkrpg.ui.animation.FloatingLevelUpPill
import com.aimfirststudios.walkrpg.ui.animation.ShimmerProgressBar
import com.aimfirststudios.walkrpg.ui.animation.TactileActionButton
import com.aimfirststudios.walkrpg.ui.animation.TactileOutlinedActionButton
import com.aimfirststudios.walkrpg.ui.components.AdventureStripView
import com.aimfirststudios.walkrpg.ui.components.AdventureSummaryModal
import com.aimfirststudios.walkrpg.ui.components.AppVersionFooter
import com.aimfirststudios.walkrpg.ui.components.CompanionCanvasWidget
import com.aimfirststudios.walkrpg.ui.components.MailboxBadgeButton
import com.aimfirststudios.walkrpg.ui.components.PetAvatarCanvas
import com.aimfirststudios.walkrpg.ui.components.SendGiftBottomSheet
import com.aimfirststudios.walkrpg.ui.components.SmartBannerActionTarget
import com.aimfirststudios.walkrpg.ui.components.SmartHomeBannerCard
import com.aimfirststudios.walkrpg.ui.components.TribeActivityFeedCard
import com.aimfirststudios.walkrpg.ui.components.TribeMailboxBottomSheet
import com.aimfirststudios.walkrpg.ui.components.WorldBossCard
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.catalog.AchievementStatBonuses
import com.kinhearth.domain.catalog.ConsumableCatalog
import com.kinhearth.domain.catalog.HomesteadPerkBonuses
import com.kinhearth.domain.catalog.PetTreatItem
import com.kinhearth.domain.catalog.StaminaConsumableItem
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CampHomeScreen(
    player: Player,
    playerSkills: PlayerSkillsMap,
    playerLoadout: PlayerLoadout,
    tribe: Tribe,
    tribeBuildings: TribeBuildingsMap,
    personalInventory: InventoryMap,
    exploredHexes: List<ExploredHex>,
    activeAdventureHex: ExploredHex?,
    tribePets: List<TribePetWithCustody>,
    activeWorldBoss: TribeWorldBoss?,
    tribeActivityFeed: List<TribeActivityEvent>,
    tribeMembers: List<TribeMemberProfile> = emptyList(),
    incomingGifts: List<TribeGift> = emptyList(),
    sentGifts: List<TribeGift> = emptyList(),
    isRealtimeConnected: Boolean,
    isLocalSandboxMode: Boolean,
    pendingDebugSteps: Long,
    pendingDebugWorkoutMinutes: Int,
    healthSensorState: HealthSensorState,
    lastWalkReport: WalkReport?,
    companionReaction: CompanionReaction,
    companionReactionCount: Int,
    onboardingProgress: PlayerOnboardingProgress? = null,
    dailyChallenges: List<PlayerDailyChallenge> = emptyList(),
    dailyChestClaimedToday: Boolean = false,
    activeCraftingJobs: List<CraftingJob> = emptyList(),
    activeExpeditions: List<PetExpedition> = emptyList(),
    achievementBonuses: AchievementStatBonuses = AchievementStatBonuses.NONE,
    homesteadPerks: HomesteadPerkBonuses = HomesteadPerkBonuses.NONE,
    playerHomestead: PlayerHomestead? = null,
    unlockedAchievements: List<UnlockedAchievement> = emptyList(),
    cozyBedLevel: Int = 1,
    bonusMaxStamina: Int = 0,
    encounterQueue: List<AdventureEncounter> = emptyList(),
    lastMarchVignette: MarchVignetteState? = null,
    lastAdventureSummary: AdventureSummary? = null,
    isAdventureSummaryModalVisible: Boolean = false,
    strideRemainderSteps: Int = 0,
    effectiveStepsPerAction: Int = 50,
    bootsStepsReduction: Int = 0,
    isAutoSyncing: Boolean = false,
    isBusy: Boolean,
    onConsumeAdventureEncounter: (String) -> Unit = {},
    onSmartBannerAction: (SmartBannerActionTarget) -> Unit = {},
    onSelectAdventureHex: (HexCoordinate) -> Unit,
    onOpenArena: () -> Unit = {},
    onOpenWorldMap: () -> Unit,
    onOpenSanctuary: () -> Unit,
    onOpenVillage: () -> Unit = {},
    onConsumeStew: () -> Unit = {},
    onOpenLastAdventureSummary: () -> Unit = {},
    onDismissAdventureSummary: () -> Unit = {},
    onAddDebugSteps: () -> Unit,
    onAddDebugWorkout: () -> Unit,
    onRequestHealthPermissions: () -> Unit,
    onTapCompanion: () -> Unit,
    onFeedTreat: (String) -> Unit,
    onEquipPet: (String) -> Unit,
    onReturnPartnerPet: () -> Unit,
    onClaimBossChest: () -> Unit,
    onClaimGift: (String) -> Unit = {},
    onSendGift: (String, String, Long, String) -> Unit = { _, _, _, _ -> },
    modifier: Modifier = Modifier,
) {
    var showMailboxSheet by remember { mutableStateOf(false) }
    var showSendGiftSheet by remember { mutableStateOf(false) }
    var showDebugDrawer by remember { mutableStateOf(false) }
    val unclaimedGiftsCount = incomingGifts.count { !it.claimed }
    val levelSnapshot = LevelProgression.currentLevelProgress(player.xp)
    val effectiveStats = PlayerStatsCalculator.compute(
        player = player,
        skills = playerSkills,
        loadout = playerLoadout,
        tribeBuildings = tribeBuildings,
        achievementBonuses = achievementBonuses,
        homesteadPerks = homesteadPerks,
    )
    val currentHex = activeAdventureHex ?: ExploredHex(
        tribeId = tribe.id,
        coordinate = HexCoordinate.STARTER_WOODS,
        biome = HexBiome.WHISPERING_WOODS,
        tier = 1,
    )
    val wildExploredHexes = exploredHexes.filter { !it.isCitadel }
    val activePartnerEntry = tribePets.firstOrNull { it.isEquippedBy(player.id) }
    val activePartner = activePartnerEntry?.pet
    val sunberryCount = personalInventory.quantityOf(ItemKey.SUNBERRY)
    val stewCount = personalInventory.quantityOf(StaminaConsumableItem.TrailblazersStew.id)
    val availableTreats = ConsumableCatalog.allTreats.filter { personalInventory.quantityOf(it.id) > 0L }
    val heroStatSummary = remember(
        player,
        playerSkills,
        playerLoadout,
        tribeBuildings,
        playerHomestead,
        unlockedAchievements,
        activePartner,
        currentHex.biome,
        exploredHexes,
    ) {
        HeroStatCalculator.compute(
            player = player,
            skills = playerSkills,
            loadout = playerLoadout,
            tribeBuildings = tribeBuildings,
            playerHomestead = playerHomestead,
            unlockedAchievements = unlockedAchievements,
            activePartnerPet = activePartner,
            activeBiome = currentHex.biome,
            exploredHexes = exploredHexes,
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Camp Header Row with "Last Walk" modal re-open button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${tribe.name} Camp",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = KinhearthPalette.Parchment,
                )
                Text(
                    text = "${currentHex.displayTitle} • ${effectiveStepsPerAction} stp/act",
                    style = MaterialTheme.typography.labelSmall,
                    color = KinhearthPalette.MutedSage,
                )
            }
            val hasLastWalk = lastAdventureSummary != null
            Surface(
                color = if (hasLastWalk) KinhearthPalette.HearthAmberDark else KinhearthPalette.CardElevated,
                shape = RoundedCornerShape(12.dp),
                border = if (hasLastWalk) BorderStroke(1.dp, KinhearthPalette.HearthAmber) else null,
                modifier = Modifier.clickable(enabled = hasLastWalk, onClick = onOpenLastAdventureSummary),
            ) {
                Text(
                    text = "🥾 Last Walk",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (hasLastWalk) KinhearthPalette.HearthAmber else KinhearthPalette.MutedSage,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }

        // Animated Pixel-Art Adventure Strip + Campfire Stamina + March Vignette + Stride Meter
        AdventureStripView(
            player = player,
            activeHex = currentHex,
            activePartnerPet = activePartner,
            cozyBedLevel = cozyBedLevel,
            bonusMaxStamina = bonusMaxStamina,
            stewCount = stewCount,
            healthSensorState = healthSensorState,
            encounterQueue = encounterQueue,
            lastMarchVignette = lastMarchVignette,
            isAutoSyncing = isAutoSyncing,
            isBusy = isBusy,
            onEncounterConsumed = onConsumeAdventureEncounter,
            onOpenArena = onOpenArena,
            onConsumeStew = onConsumeStew,
            strideRemainderSteps = strideRemainderSteps,
            pendingDebugSteps = pendingDebugSteps,
            stepsPerAction = effectiveStepsPerAction,
            bootsStepsReduction = bootsStepsReduction,
        )

        // Smart "What's Ready?" Contextual Banner
        SmartHomeBannerCard(
            onboardingProgress = onboardingProgress,
            dailyChallenges = dailyChallenges,
            dailyChestClaimedToday = dailyChestClaimedToday,
            activeCraftingJobs = activeCraftingJobs,
            tribePets = tribePets,
            activeExpeditions = activeExpeditions,
            onAction = onSmartBannerAction,
        )

        // Player Hero Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = player.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${tribe.name} • Invite: ${tribe.inviteCode}",
                            style = MaterialTheme.typography.labelMedium,
                            color = KinhearthPalette.HearthAmber,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MailboxBadgeButton(
                            unclaimedCount = unclaimedGiftsCount,
                            onClick = { showMailboxSheet = true },
                        )
                        Surface(
                            color = KinhearthPalette.HearthAmberDark,
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            AnimatedCounterText(
                                targetValue = player.level,
                                prefix = "Lv. ",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = KinhearthPalette.HearthAmber,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                LinearProgressIndicator(
                    progress = { levelSnapshot.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    color = KinhearthPalette.HearthAmber,
                    trackColor = KinhearthPalette.CardElevated,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    AnimatedLongCounterText(
                        targetValue = levelSnapshot.xpIntoCurrentLevel,
                        prefix = "XP: ",
                        suffix = " / ${levelSnapshot.xpNeededForNextLevel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.MutedSage,
                    )
                    Text(
                        text = "${effectiveStats.stepsPerAction} stp/act • ${effectiveStats.effectiveAttack(currentHex.biome)} ATK • ${effectiveStats.baseDefense} DEF",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.MossGreen,
                    )
                }

                // Personal Pack Resource Badges
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ResourcePill(
                        label = "Wood",
                        quantity = personalInventory.quantityOf(ItemKey.OAK_WOOD),
                        accent = KinhearthPalette.HearthAmber,
                        modifier = Modifier.weight(1f),
                    )
                    ResourcePill(
                        label = "Stone",
                        quantity = personalInventory.quantityOf(ItemKey.RIVER_STONE),
                        accent = KinhearthPalette.QuarrySlate,
                        modifier = Modifier.weight(1f),
                    )
                    ResourcePill(
                        label = "Ore",
                        quantity = personalInventory.quantityOf(ItemKey.IRON_ORE),
                        accent = KinhearthPalette.Parchment,
                        modifier = Modifier.weight(1f),
                    )
                    ResourcePill(
                        label = "Sunberry",
                        quantity = sunberryCount,
                        accent = KinhearthPalette.SunberryCoral,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Active Zone Selector + Step Controls
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Active Adventure Hex",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    HealthSensorBadge(
                        sensorState = healthSensorState,
                        onRequestPermission = onRequestHealthPermissions,
                    )
                }

                // Current Hex Summary Card
                val lootPct = ((WorldMapGenerator.tierLootMultiplier(currentHex.tier) - 1.0) * 100.0).roundToInt()
                val xpPct = ((WorldMapGenerator.tierXpMultiplier(currentHex.tier) - 1.0) * 100.0).roundToInt()
                val totalYieldBonusPct = (heroStatSummary.resourceYield.totalValue - 100) +
                    (HexMasteryRules.resourceYieldBonusPct(currentHex.effectiveMasteryStars) * 100.0).roundToInt()
                val strideSpeedPct = ((50 - effectiveStepsPerAction).coerceAtLeast(0) * 100) / 50
                Surface(
                    color = KinhearthPalette.MossGreenDark,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, KinhearthPalette.MossGreen),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = currentHex.displayTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = KinhearthPalette.MossGreen,
                            )
                            Text(
                                text = "Hex ${currentHex.coordinate.label()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = KinhearthPalette.HearthAmber,
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            InlineStatPerkBadge(
                                text = "🧺 +${totalYieldBonusPct.coerceAtLeast(0)}% Resource Yield",
                                accent = KinhearthPalette.MossGreen,
                            )
                            InlineStatPerkBadge(
                                text = if (strideSpeedPct > 0) {
                                    "🥾 +$strideSpeedPct% Step Stride ($effectiveStepsPerAction stp/act)"
                                } else {
                                    "🥾 $effectiveStepsPerAction stp/act"
                                },
                                accent = KinhearthPalette.HearthAmber,
                            )
                            InlineStatPerkBadge(
                                text = "🔥 +1 Stam / 75 Steps",
                                accent = KinhearthPalette.HearthAmber,
                            )
                        }
                        Text(
                            text = currentHex.biome.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = KinhearthPalette.Parchment,
                        )
                        val prefElement = currentHex.biome.preferredElement
                        val petMods = PetActiveModifiers.from(activePartner, currentHex.biome)
                        val prefLabel = prefElement?.let { "${it.icon} ${it.displayName}" } ?: "Any"
                        val resonanceTag = if (petMods.elementMatched) {
                            " • Partner Match (+${(petMods.elementYieldBonusPct * 100.0).roundToInt()}% Yield, +20% Bond)"
                        } else {
                            ""
                        }
                        Text(
                            text = "Exploration: +$lootPct% Tier Loot • +$xpPct% Tier XP • Wild Eggs",
                            style = MaterialTheme.typography.labelSmall,
                            color = KinhearthPalette.MutedSage,
                        )
                        Text(
                            text = "Preferred Element: $prefLabel$resonanceTag",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (petMods.elementMatched) KinhearthPalette.MossGreen else KinhearthPalette.HearthAmber,
                        )

                        // 3-Star Biome Hex Mastery Progress
                        val stars = currentHex.effectiveMasteryStars
                        val nextTarget = HexMasteryRules.nextStarThreshold(stars)
                        var previousStars by remember(currentHex.coordinate) { mutableIntStateOf(stars) }
                        var masteryBurstCount by remember(currentHex.coordinate) { mutableIntStateOf(0) }
                        LaunchedEffect(stars) {
                            if (stars > previousStars) {
                                masteryBurstCount += 1
                            }
                            previousStars = stars
                        }
                        val masteryHeader = "Hex Mastery: ${HexMasteryRules.starTrackText(stars)} (${HexMasteryRules.perkSummary(stars)})"
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = masteryHeader,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (stars > 0) KinhearthPalette.HearthAmber else KinhearthPalette.MutedSage,
                                )
                                ShimmerProgressBar(
                                    progress = HexMasteryRules.progressTowardNextStar(currentHex.stepsInvested),
                                    barColor = KinhearthPalette.HearthAmber,
                                    trackColor = KinhearthPalette.DeepForestBg,
                                    shimmerTriggerKey = masteryBurstCount,
                                    height = 5.dp,
                                )
                            }
                            FloatingLevelUpPill(
                                triggerKey = masteryBurstCount,
                                text = "+1★ Mastery!",
                                accentColor = KinhearthPalette.HearthAmber,
                                modifier = Modifier.align(Alignment.TopEnd),
                            )
                        }
                        Text(
                            text = if (nextTarget != null) {
                                "${currentHex.stepsInvested} / $nextTarget steps toward ${stars + 1}★ Mastery"
                            } else {
                                "${currentHex.stepsInvested} steps • Max 3★ Mastery Achieved"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = KinhearthPalette.MutedSage,
                        )
                    }
                }

                if (wildExploredHexes.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        wildExploredHexes.forEach { hex ->
                            val starSuffix = HexMasteryRules.starBadgeText(hex.effectiveMasteryStars)
                                .takeIf { it.isNotEmpty() }
                                ?.let { " $it" }
                                ?: ""
                            FilterChip(
                                selected = hex.coordinate == currentHex.coordinate,
                                onClick = { onSelectAdventureHex(hex.coordinate) },
                                label = { Text("T${hex.tier} ${hex.biome.displayName}$starSuffix") },
                            )
                        }
                    }
                }

                TactileOutlinedActionButton(
                    onClick = onOpenWorldMap,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Open 2D Hex World Map (${exploredHexes.size} Explored)")
                }

                if (player.overdriveStepsRemaining > 0) {
                    Surface(
                        color = KinhearthPalette.HearthAmberDark,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, KinhearthPalette.HearthAmber),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "⚡ Overdrive Active: ${player.overdriveStepsRemaining} steps remaining • 2x XP & +25% Rare",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = KinhearthPalette.HearthAmber,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }

                // Collapsible Desk Debug Drawer (replaces manual Cash In flow)
                Surface(
                    color = KinhearthPalette.CardElevated,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDebugDrawer = !showDebugDrawer },
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val pendingTag = buildList {
                                if (pendingDebugSteps > 0L) add("+$pendingDebugSteps stp")
                                if (pendingDebugWorkoutMinutes > 0) add("+${pendingDebugWorkoutMinutes}m")
                            }.joinToString(", ")
                            Text(
                                text = if (pendingTag.isNotEmpty()) {
                                    "🧪 Desk Debug Drawer ($pendingTag)"
                                } else {
                                    "🧪 Desk Debug Drawer"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = KinhearthPalette.MutedSage,
                            )
                            Text(
                                text = if (showDebugDrawer) "Hide ▲" else "Expand ▼",
                                style = MaterialTheme.typography.labelSmall,
                                color = KinhearthPalette.HearthAmber,
                            )
                        }

                        AnimatedVisibility(visible = showDebugDrawer) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                TactileOutlinedActionButton(
                                    onClick = onAddDebugSteps,
                                    enabled = !isBusy && !isAutoSyncing,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("+500 Debug Steps")
                                }
                                TactileOutlinedActionButton(
                                    onClick = onAddDebugWorkout,
                                    enabled = !isBusy && !isAutoSyncing,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("+30m Debug Workout")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Companion Widget + Sanctuary Custody Controls
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = activePartner?.name ?: "No Active Partner Equipped",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        val subtitle = when {
                            activePartner == null ->
                                "Equip a Tribe Sanctuary pet below to walk & hatch together."
                            activePartner.stage == PetStage.EGG ->
                                "${activePartner.speciesInfo.displayName} Egg (${activePartner.speciesInfo.rarity.displayName}) • ${activePartner.hatchStepsRemaining} steps left to hatch"
                            else -> {
                                val st = activePartner.currentStats
                                "${activePartner.speciesInfo.displayName} • Lv. ${activePartner.level} ${activePartner.stage.displayName} • M${st.might}/F${st.foraging}/S${st.spirit}"
                            }
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = KinhearthPalette.MutedSage,
                        )
                        if (activePartner != null) {
                            val bondBonusPct = (heroStatSummary.petBondRate.totalValue - 100).coerceAtLeast(0)
                            val hatchBonusPct = ((effectiveStats.petHatchSpeedMultiplier - 1.0) * 100.0).roundToInt().coerceAtLeast(0)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                InlineStatPerkBadge(
                                    text = "🐾 +$bondBonusPct% Bond XP",
                                    accent = KinhearthPalette.MossGreen,
                                )
                                if (activePartner.isEgg && hatchBonusPct > 0) {
                                    InlineStatPerkBadge(
                                        text = "🥚 +$hatchBonusPct% Hatch Speed",
                                        accent = KinhearthPalette.HearthAmber,
                                    )
                                } else if (!activePartner.isEgg) {
                                    InlineStatPerkBadge(
                                        text = "${activePartner.element.icon} ${activePartner.element.displayName}",
                                        accent = KinhearthPalette.HearthAmber,
                                    )
                                }
                            }
                        }
                    }
                }

                CompanionCanvasWidget(
                    pet = activePartner,
                    reaction = companionReaction,
                    reactionCount = companionReactionCount,
                    onTapCompanion = onTapCompanion,
                )

                if (activePartner != null) {
                    if (activePartner.stage == PetStage.EGG) {
                        val hatchTarget = PetProgression.eggHatchTargetSteps(activePartner).toFloat()
                        val hatchedFraction = (
                            (hatchTarget - activePartner.hatchStepsRemaining.toFloat()) /
                                hatchTarget
                            ).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { hatchedFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp),
                            color = KinhearthPalette.MossGreen,
                            trackColor = KinhearthPalette.CardElevated,
                        )
                    } else if (availableTreats.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Feed Companion Treat",
                                style = MaterialTheme.typography.labelMedium,
                                color = KinhearthPalette.SunberryCoral,
                                fontWeight = FontWeight.SemiBold,
                            )
                            availableTreats.forEach { treat ->
                                val count = personalInventory.quantityOf(treat.id)
                                val isFavorite = activePartner.isFavoriteTreat(treat.id)
                                val favTag = if (isFavorite) " ★ 2x Favorite!" else ""
                                TactileActionButton(
                                    onClick = { onFeedTreat(treat.id) },
                                    enabled = !isBusy && count > 0L,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isFavorite) KinhearthPalette.HearthAmber else KinhearthPalette.SunberryCoral,
                                        contentColor = if (isFavorite) KinhearthPalette.DeepForestBg else KinhearthPalette.Parchment,
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("Feed ${treat.displayName} ($count) • +${treat.baseBondXp}+ Bond$favTag")
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (activePartner.isEgg || availableTreats.isEmpty()) {
                            Button(
                                onClick = { onFeedTreat(PetTreatItem.RawSunberry.id) },
                                enabled = false,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = KinhearthPalette.SunberryCoral,
                                ),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    if (activePartner.isEgg) {
                                        "Hatch to Feed Treats"
                                    } else {
                                        "Need Sunberry or Treat"
                                    }
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onReturnPartnerPet,
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Return to Sanctuary")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Tribe Sanctuary Roster",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = KinhearthPalette.HearthAmber,
                    )
                    TactileOutlinedActionButton(onClick = onOpenSanctuary) {
                        Text("Open Sanctuary")
                    }
                }

                if (tribePets.isEmpty()) {
                    Text(
                        text = "No pets in this Tribe's Sanctuary yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.MutedSage,
                    )
                } else {
                    tribePets.forEach { entry ->
                        val equippedByMe = entry.isEquippedBy(player.id)
                        val available = entry.isAvailableInSanctuary
                        Surface(
                            color = KinhearthPalette.CardElevated,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PetAvatarCanvas(
                                    pet = entry.pet,
                                    modifier = Modifier.size(44.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (entry.pet.isEgg) {
                                            "${entry.pet.name} (${entry.pet.speciesInfo.displayName})"
                                        } else {
                                            "${entry.pet.name} (${entry.pet.speciesInfo.displayName} • Lv. ${entry.pet.level})"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    val statusText = when {
                                        equippedByMe -> "Walking with you"
                                        available && entry.pet.isEgg ->
                                            "In Sanctuary Incubator • ${entry.pet.hatchStepsRemaining} steps left"
                                        available ->
                                            "Resting in Sanctuary • ${entry.pet.stage.displayName}"
                                        entry.isOnExpedition ->
                                            "Out on Sanctuary Expedition"
                                        else -> "Walking with another Tribe member"
                                    }
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KinhearthPalette.MutedSage,
                                    )
                                }
                                if (!equippedByMe) {
                                    TactileActionButton(
                                        onClick = { onEquipPet(entry.pet.id) },
                                        enabled = !isBusy && available,
                                    ) {
                                        Text(if (available) "Equip Partner" else "Busy")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Weekly Co-op World Boss Overview
        if (activeWorldBoss != null) {
            WorldBossCard(
                boss = activeWorldBoss,
                playerId = player.id,
                isBusy = isBusy,
                onClaimChest = onClaimBossChest,
                compact = true,
                recentDamageDealt = lastWalkReport?.worldBossDamageDealt ?: 0L,
                recentDamageTriggerKey = lastWalkReport?.reportId ?: 0L,
            )
        }

        // Live Tribe Chronicle Feed
        TribeActivityFeedCard(
            events = tribeActivityFeed,
            isRealtimeConnected = isRealtimeConnected,
            isLocalSandboxMode = isLocalSandboxMode,
            maxVisibleCount = 5,
            maxListHeight = 190.dp,
        )

        AppVersionFooter()

        Spacer(Modifier.height(12.dp))
    }

    if (showMailboxSheet) {
        TribeMailboxBottomSheet(
            incomingGifts = incomingGifts,
            sentGifts = sentGifts,
            tribeMembers = tribeMembers,
            isBusy = isBusy,
            onClaimGift = onClaimGift,
            onOpenSendGift = { showSendGiftSheet = true },
            onDismiss = { showMailboxSheet = false },
        )
    }

    if (showSendGiftSheet) {
        SendGiftBottomSheet(
            currentPlayerId = player.id,
            tribeMembers = tribeMembers,
            personalInventory = personalInventory,
            isBusy = isBusy,
            onSendGift = onSendGift,
            onDismiss = { showSendGiftSheet = false },
        )
    }

    if (isAdventureSummaryModalVisible && lastAdventureSummary != null) {
        AdventureSummaryModal(
            summary = lastAdventureSummary,
            onDismiss = onDismissAdventureSummary,
            onVisitSanctuary = {
                onDismissAdventureSummary()
                onOpenSanctuary()
            },
            onViewWorldBoss = {
                onDismissAdventureSummary()
                onOpenVillage()
            },
        )
    }
}

@Composable
private fun HealthSensorBadge(
    sensorState: HealthSensorState,
    onRequestPermission: () -> Unit,
) {
    when (sensorState) {
        HealthSensorState.READY -> {
            Surface(
                color = KinhearthPalette.MossGreenDark,
                shape = RoundedCornerShape(10.dp),
            ) {
                Text(
                    text = "Health Connect Ready",
                    style = MaterialTheme.typography.labelSmall,
                    color = KinhearthPalette.MossGreen,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }

        HealthSensorState.PERMISSION_REQUIRED -> {
            OutlinedButton(onClick = onRequestPermission) {
                Text("Link Health Connect", style = MaterialTheme.typography.labelSmall)
            }
        }

        HealthSensorState.NOT_INSTALLED,
        HealthSensorState.NOT_APPLICABLE -> {
            Surface(
                color = KinhearthPalette.CardElevated,
                shape = RoundedCornerShape(10.dp),
            ) {
                Text(
                    text = "Desk Debug Sensor",
                    style = MaterialTheme.typography.labelSmall,
                    color = KinhearthPalette.MutedSage,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
    }
}

@Composable
private fun InlineStatPerkBadge(
    text: String,
    accent: androidx.compose.ui.graphics.Color,
) {
    Surface(
        color = KinhearthPalette.DeepForestBg.copy(alpha = 0.72f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = accent,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
        )
    }
}

@Composable
fun ResourcePill(
    label: String,
    quantity: Long,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = KinhearthPalette.CardElevated,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AnimatedLongCounterText(
                targetValue = quantity,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = KinhearthPalette.MutedSage,
            )
        }
    }
}
