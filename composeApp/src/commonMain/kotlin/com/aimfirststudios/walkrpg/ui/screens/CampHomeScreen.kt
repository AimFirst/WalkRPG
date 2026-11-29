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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.domain.engine.LevelProgression
import com.aimfirststudios.walkrpg.domain.engine.PetProgression
import com.aimfirststudios.walkrpg.domain.engine.PlayerStatsCalculator
import com.aimfirststudios.walkrpg.domain.engine.WorldMapGenerator
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.HexCoordinate
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.PlayerLoadout
import com.aimfirststudios.walkrpg.domain.model.PlayerSkillsMap
import com.aimfirststudios.walkrpg.domain.model.Tribe
import com.aimfirststudios.walkrpg.domain.model.TribeActivityEvent
import com.aimfirststudios.walkrpg.domain.model.TribeBuildingsMap
import com.aimfirststudios.walkrpg.domain.model.TribePetWithCustody
import com.aimfirststudios.walkrpg.domain.model.TribeWorldBoss
import com.aimfirststudios.walkrpg.domain.steps.HealthSensorState
import com.aimfirststudios.walkrpg.presentation.CompanionReaction
import com.aimfirststudios.walkrpg.presentation.WalkReport
import com.aimfirststudios.walkrpg.ui.components.CompanionCanvasWidget
import com.aimfirststudios.walkrpg.ui.components.TribeActivityFeedCard
import com.aimfirststudios.walkrpg.ui.components.WorldBossCard
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.catalog.ConsumableCatalog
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
    isRealtimeConnected: Boolean,
    isLocalSandboxMode: Boolean,
    pendingDebugSteps: Long,
    pendingDebugWorkoutMinutes: Int,
    healthSensorState: HealthSensorState,
    lastWalkReport: WalkReport?,
    companionReaction: CompanionReaction,
    companionReactionCount: Int,
    isBusy: Boolean,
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
    modifier: Modifier = Modifier,
) {
    val levelSnapshot = LevelProgression.currentLevelProgress(player.xp)
    val effectiveStats = PlayerStatsCalculator.compute(
        player = player,
        skills = playerSkills,
        loadout = playerLoadout,
        tribeBuildings = tribeBuildings,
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
                    Column {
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
                        Text(
                            text = "Foes: ${currentHex.biome.encounterSummary} (Pwr $foePower) • +$lootPct% Loot • +$xpPct% XP",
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
                    WalkReportSummaryCard(report = lastWalkReport)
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
                                "${activePartner.species} Egg • ${activePartner.hatchStepsRemaining} steps left to hatch"
                            else ->
                                "${activePartner.species} • ${activePartner.stage.displayName} • Bond Lv. ${PetProgression.bondLevel(activePartner.bondXp)} (${activePartner.bondXp} XP)"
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
                                Button(
                                    onClick = { onFeedTreat(treat.id) },
                                    enabled = !isBusy && count > 0L,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = KinhearthPalette.SunberryCoral,
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("Feed ${treat.displayName} ($count) • +${treat.baseBondXp}+ Bond")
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
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${entry.pet.name} (${entry.pet.species})",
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
private fun WalkReportSummaryCard(report: WalkReport) {
    Surface(
        color = KinhearthPalette.CardElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, KinhearthPalette.HearthAmber.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "Latest Walk • ${report.zoneName}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = KinhearthPalette.HearthAmber,
            )
            val levelTag = report.leveledUpTo?.let { " • LEVEL UP -> Lv. $it!" } ?: ""
            val monsterTag = if (report.monstersDefeated > 0) " • ${report.monstersDefeated} foes defeated" else ""
            Text(
                text = "${report.stepsWalked} steps -> ${report.actionsResolved} actions • +${report.xpGained} XP$monsterTag$levelTag",
                style = MaterialTheme.typography.bodySmall,
            )
            if (report.workoutMinutesSynced > 0 || report.overdriveStepsUsed > 0 || report.overdriveStepsRemaining > 0) {
                val workoutPart = if (report.workoutMinutesSynced > 0) "${report.workoutMinutesSynced}m workout • " else ""
                Text(
                    text = "⚡ Overdrive: $workoutPart${report.overdriveStepsUsed} steps boosted (${report.overdriveStepsRemaining} left)",
                    style = MaterialTheme.typography.labelSmall,
                    color = KinhearthPalette.HearthAmber,
                )
            }
            if (report.bonusEggDiscovered) {
                Text(
                    text = "🥚 Rare Sanctuary Egg discovered during this expedition!",
                    style = MaterialTheme.typography.labelSmall,
                    color = KinhearthPalette.SunberryCoral,
                    fontWeight = FontWeight.Bold,
                )
            }
            if (report.worldBossDamageDealt > 0L) {
                val defeatTag = if (report.worldBossDefeated) " — BOSS DEFEATED!" else ""
                Text(
                    text = "🐉 World Boss Damage: -${report.worldBossDamageDealt} HP$defeatTag",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (report.worldBossDefeated) KinhearthPalette.MossGreen else KinhearthPalette.SunberryCoral,
                    fontWeight = FontWeight.Bold,
                )
            }
            if (report.drops.isNotEmpty()) {
                val lootSummary = report.drops.entries.joinToString(" • ") { (key, qty) ->
                    "+$qty ${key.displayName}"
                }
                Text(
                    text = "Loot: $lootSummary",
                    style = MaterialTheme.typography.bodySmall,
                    color = KinhearthPalette.MossGreen,
                )
            }
            if (report.skillXpGained.isNotEmpty()) {
                val skillSummary = report.skillXpGained.entries.joinToString(" • ") { (skill, xp) ->
                    val lvlUp = report.leveledUpSkills[skill]?.let { " (Lv.$it!)" } ?: ""
                    "${skill.displayName} +${xp}$lvlUp"
                }
                Text(
                    text = "Skills: $skillSummary",
                    style = MaterialTheme.typography.labelSmall,
                    color = KinhearthPalette.HearthAmber,
                )
            }
            if (report.petHeadline != null) {
                Text(
                    text = report.petHeadline,
                    style = MaterialTheme.typography.bodySmall,
                    color = KinhearthPalette.SunberryCoral,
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
