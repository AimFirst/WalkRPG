package com.aimfirststudios.walkrpg.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import com.aimfirststudios.walkrpg.domain.engine.StepResolver
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.StarterZone
import com.aimfirststudios.walkrpg.domain.model.Tribe
import com.aimfirststudios.walkrpg.domain.model.TribePetWithCustody
import com.aimfirststudios.walkrpg.domain.steps.HealthSensorState
import com.aimfirststudios.walkrpg.presentation.CompanionReaction
import com.aimfirststudios.walkrpg.presentation.WalkReport
import com.aimfirststudios.walkrpg.ui.components.CompanionCanvasWidget
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette

@Composable
fun CampHomeScreen(
    player: Player,
    tribe: Tribe,
    personalInventory: InventoryMap,
    selectedZone: StarterZone,
    tribePets: List<TribePetWithCustody>,
    pendingDebugSteps: Long,
    healthSensorState: HealthSensorState,
    lastWalkReport: WalkReport?,
    companionReaction: CompanionReaction,
    companionReactionCount: Int,
    isBusy: Boolean,
    onSelectZone: (StarterZone) -> Unit,
    onCashInSteps: () -> Unit,
    onAddDebugSteps: () -> Unit,
    onRequestHealthPermissions: () -> Unit,
    onTapCompanion: () -> Unit,
    onFeedSunberry: () -> Unit,
    onEquipPet: (String) -> Unit,
    onReturnPartnerPet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val levelSnapshot = LevelProgression.currentLevelProgress(player.xp)
    val activePartnerEntry = tribePets.firstOrNull { it.isEquippedBy(player.id) }
    val activePartner = activePartnerEntry?.pet
    val sunberryCount = personalInventory.quantityOf(ItemKey.SUNBERRY)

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
                        text = "XP: ${levelSnapshot.xpIntoCurrentLevel} / ${levelSnapshot.xpNeededForNextLevel} (Total ${player.xp})",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.MutedSage,
                    )
                    Text(
                        text = "Boots T${player.bootsTier} (${StepResolver.stepsPerAction(player.bootsTier)} stp/act) • Weapon T${player.weaponTier}",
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

        // Active Starter Zone Selector + Step Controls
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
                        text = "Adventuring Trail",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    HealthSensorBadge(
                        sensorState = healthSensorState,
                        onRequestPermission = onRequestHealthPermissions,
                    )
                }

                StarterZone.entries.forEach { zone ->
                    val selected = zone == selectedZone
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectZone(zone) },
                        colors = CardDefaults.cardColors(
                            containerColor = if (selected) {
                                KinhearthPalette.MossGreenDark
                            } else {
                                KinhearthPalette.CardElevated
                            }
                        ),
                        border = if (selected) {
                            BorderStroke(1.5.dp, KinhearthPalette.MossGreen)
                        } else {
                            null
                        },
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = zone.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) KinhearthPalette.MossGreen else KinhearthPalette.Parchment,
                                )
                                Text(
                                    text = zone.tierLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KinhearthPalette.HearthAmber,
                                )
                            }
                            Text(
                                text = zone.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = KinhearthPalette.Parchment,
                            )
                            Text(
                                text = "Encounters: ${zone.encounterSummary}",
                                style = MaterialTheme.typography.labelSmall,
                                color = KinhearthPalette.MutedSage,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onCashInSteps,
                        enabled = !isBusy,
                        modifier = Modifier.weight(1.25f),
                    ) {
                        val suffix = if (pendingDebugSteps > 0L) " (+$pendingDebugSteps)" else ""
                        Text("Cash In Steps$suffix")
                    }
                    OutlinedButton(
                        onClick = onAddDebugSteps,
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("+500 Debug Steps")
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
                        val hatchedFraction = (
                            (PetProgression.STARTER_EGG_HATCH_STEPS - activePartner.hatchStepsRemaining).toFloat() /
                                PetProgression.STARTER_EGG_HATCH_STEPS.toFloat()
                            ).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { hatchedFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp),
                            color = KinhearthPalette.MossGreen,
                            trackColor = KinhearthPalette.CardElevated,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = onFeedSunberry,
                            enabled = !isBusy && !activePartner.isEgg && sunberryCount > 0L,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = KinhearthPalette.SunberryCoral,
                            ),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                if (activePartner.isEgg) {
                                    "Hatch to Feed Treats"
                                } else {
                                    "Feed Sunberry ($sunberryCount)"
                                }
                            )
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

                Text(
                    text = "Tribe Sanctuary Roster",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = KinhearthPalette.HearthAmber,
                )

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
            Text(
                text = "${report.stepsWalked} steps -> ${report.actionsResolved} actions • +${report.xpGained} XP$levelTag",
                style = MaterialTheme.typography.bodySmall,
            )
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
