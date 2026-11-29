package com.aimfirststudios.walkrpg.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.domain.engine.LevelProgression
import com.aimfirststudios.walkrpg.domain.engine.PetActiveModifiers
import com.aimfirststudios.walkrpg.domain.engine.PetProgression
import com.aimfirststudios.walkrpg.domain.engine.PlayerStatsCalculator
import com.aimfirststudios.walkrpg.domain.engine.WorldMapGenerator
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
import com.aimfirststudios.walkrpg.domain.steps.HealthSensorState
import com.aimfirststudios.walkrpg.presentation.CompanionReaction
import com.aimfirststudios.walkrpg.presentation.WalkReport
import com.aimfirststudios.walkrpg.ui.components.AnimatedWalkReportCard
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
import kotlin.math.roundToInt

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
    isBusy: Boolean,
    onSmartBannerAction: (SmartBannerActionTarget) -> Unit = {},
    onSelectAdventureHex: (HexCoordinate) -> Unit,
    onOpenWorldMap: () -> Unit,
    onOpenSanctuary: () -> Unit,
    onCashInSteps: () -> Unit,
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
    val availableTreats = ConsumableCatalog.allTreats.filter { personalInventory.quantityOf(it.id) > 0L }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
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
                            Text(
                                text = "Lv. ${player.level}",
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
                    Text(
                        text = "XP: ${levelSnapshot.xpIntoCurrentLevel} / ${levelSnapshot.xpNeededForNextLevel}",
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
                        label = "Oak Wood",
                        quantity = personalInventory.quantityOf(ItemKey.OAK_WOOD),
                        accent = KinhearthPalette.HearthAmber,
                        modifier = Modifier.weight(1f),
                    )
                    ResourcePill(
                        label = "River Stone",
                        quantity = personalInventory.quantityOf(ItemKey.RIVER_STONE),
                        accent = KinhearthPalette.QuarrySlate,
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
                val foePower = WorldMapGenerator.scaledMonsterPower(currentHex.biome, currentHex.tier)
                Surface(
                    color = KinhearthPalette.MossGreenDark,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, KinhearthPalette.MossGreen),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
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
                            text = "Foes: ${currentHex.biome.encounterSummary} (Pwr $foePower) • +$lootPct% Loot • +$xpPct% XP",
                            style = MaterialTheme.typography.labelSmall,
                            color = KinhearthPalette.MutedSage,
                        )
                        Text(
                            text = "Preferred Element: $prefLabel$resonanceTag",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (petMods.elementMatched) KinhearthPalette.MossGreen else KinhearthPalette.HearthAmber,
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
                            FilterChip(
                                selected = hex.coordinate == currentHex.coordinate,
                                onClick = { onSelectAdventureHex(hex.coordinate) },
                                label = { Text("T${hex.tier} ${hex.biome.displayName}") },
                            )
                        }
                    }
                }

                OutlinedButton(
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

                val pendingParts = buildList {
                    if (pendingDebugSteps > 0L) add("+$pendingDebugSteps stp")
                    if (pendingDebugWorkoutMinutes > 0) add("+${pendingDebugWorkoutMinutes}m")
                }
                val suffix = if (pendingParts.isNotEmpty()) {
                    " (${pendingParts.joinToString(", ")})"
                } else {
                    ""
                }

                Button(
                    onClick = onCashInSteps,
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Cash In Steps$suffix")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onAddDebugSteps,
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("+500 Debug Steps")
                    }
                    OutlinedButton(
                        onClick = onAddDebugWorkout,
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("+30m Debug Workout")
                    }
                }

                if (lastWalkReport != null) {
                    AnimatedWalkReportCard(report = lastWalkReport)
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
                    Column {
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
                                Button(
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
                    OutlinedButton(onClick = onOpenSanctuary) {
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
                                    Button(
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
            Text(
                text = quantity.toString(),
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
