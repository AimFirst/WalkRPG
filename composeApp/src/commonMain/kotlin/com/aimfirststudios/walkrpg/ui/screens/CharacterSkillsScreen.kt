package com.aimfirststudios.walkrpg.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.domain.engine.PlayerStatsCalculator
import com.aimfirststudios.walkrpg.domain.model.CombatGambit
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.PlayerLoadout
import com.aimfirststudios.walkrpg.domain.model.PlayerSkillsMap
import com.aimfirststudios.walkrpg.domain.model.TribeBuildingsMap
import com.aimfirststudios.walkrpg.domain.model.TribeMemberProfile
import com.aimfirststudios.walkrpg.ui.components.CombatTacticsCard
import com.aimfirststudios.walkrpg.ui.components.SendGiftBottomSheet
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.catalog.AchievementStatBonuses
import com.kinhearth.domain.catalog.EquipmentCatalog
import com.kinhearth.domain.catalog.EquipmentItem
import com.kinhearth.domain.catalog.EquipmentSlot
import com.kinhearth.domain.catalog.EquipmentStats
import com.kinhearth.domain.catalog.HomesteadPerkBonuses
import com.kinhearth.domain.catalog.SkillCatalog
import com.kinhearth.domain.catalog.SkillType
import kotlin.math.roundToInt

@Composable
fun CharacterSkillsScreen(
    player: Player,
    playerSkills: PlayerSkillsMap,
    playerLoadout: PlayerLoadout,
    tribeBuildings: TribeBuildingsMap,
    personalInventory: InventoryMap,
    exploredHexes: List<ExploredHex> = emptyList(),
    activePartnerPet: Pet? = null,
    tribeMembers: List<TribeMemberProfile> = emptyList(),
    achievementBonuses: AchievementStatBonuses = AchievementStatBonuses.NONE,
    homesteadPerks: HomesteadPerkBonuses = HomesteadPerkBonuses.NONE,
    isBusy: Boolean,
    onEquipItem: (String) -> Unit,
    onUnequipSlot: (EquipmentSlot) -> Unit,
    onUpdateCombatGambit: (CombatGambit) -> Unit = {},
    onSendGift: (String, String, Long, String) -> Unit = { _, _, _, _ -> },
    modifier: Modifier = Modifier,
) {
    var selectedSlotForSwap by remember { mutableStateOf<EquipmentSlot?>(null) }
    var showSendGiftSheet by remember { mutableStateOf(false) }

    val stats = PlayerStatsCalculator.compute(
        player = player,
        skills = playerSkills,
        loadout = playerLoadout,
        tribeBuildings = tribeBuildings,
        achievementBonuses = achievementBonuses,
        homesteadPerks = homesteadPerks,
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Derived RPG Combat & Trail Stats Card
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
                    Text(
                        text = "${player.displayName} • Loadout Stats",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.HearthAmber,
                    )
                    Text(
                        text = "Lv. ${player.level}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.MossGreen,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatBadge(
                        label = "Steps/Act",
                        value = "${stats.stepsPerAction}",
                        modifier = Modifier.weight(1f),
                    )
                    StatBadge(
                        label = "ATK",
                        value = "${stats.baseAttack}",
                        modifier = Modifier.weight(1f),
                    )
                    StatBadge(
                        label = "DEF",
                        value = "${stats.baseDefense}",
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatBadge(
                        label = "Max HP",
                        value = "${stats.maxHp}",
                        modifier = Modifier.weight(1f),
                    )
                    StatBadge(
                        label = "Crit / Rare",
                        value = "+${(stats.critRareDropChance * 100.0).roundToInt()}%",
                        modifier = Modifier.weight(1f),
                    )
                    StatBadge(
                        label = "Pet Bond",
                        value = "${(stats.petBondMultiplier * 100.0).roundToInt()}%",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // 4 Branching Equipment Slots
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
                            text = "Equipment Loadout",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Tap any slot to compare stat trade-offs and swap gear crafted in the Forge.",
                            style = MaterialTheme.typography.bodySmall,
                            color = KinhearthPalette.MutedSage,
                        )
                    }
                    if (tribeMembers.any { it.playerId != player.id }) {
                        OutlinedButton(
                            onClick = { showSendGiftSheet = true },
                            enabled = !isBusy,
                        ) {
                            Text("🎁 Send Gift")
                        }
                    }
                }

                EquipmentSlot.entries.forEach { slot ->
                    val equippedItem = playerLoadout.itemIn(slot)
                    val ownedInSlot = personalInventory.ownedEquipmentForSlot(slot)
                    EquipmentSlotRow(
                        slot = slot,
                        equippedItem = equippedItem,
                        ownedOptionsCount = ownedInSlot.size,
                        onClick = { selectedSlotForSwap = slot },
                    )
                }
            }
        }

        // Tactical Combat Gambits & Win-Rate Simulator
        CombatTacticsCard(
            savedGambit = player.combatGambit,
            effectiveStats = stats,
            personalInventory = personalInventory,
            activePartnerPet = activePartnerPet,
            exploredHexes = exploredHexes,
            isBusy = isBusy,
            onSaveGambit = onUpdateCombatGambit,
        )

        // 6 Usage-Based Skills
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
                Text(
                    text = "Usage-Based Skills",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = KinhearthPalette.MossGreen,
                )
                Text(
                    text = "Every walk, battle, craft, and companion treat levels your skills organically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = KinhearthPalette.MutedSage,
                )

                SkillType.entries.forEach { skillType ->
                    val skill = playerSkills.skillOf(player.id, skillType)
                    val progress = SkillCatalog.progressSnapshot(skill.xp)
                    val perkReadout = SkillCatalog.passivePerkReadout(skillType, skill.level)
                    SkillProgressCard(
                        skillType = skillType,
                        level = skill.level,
                        xpIntoLevel = progress.xpIntoCurrentLevel,
                        xpForNextLevel = progress.xpNeededForNextLevel,
                        progressFraction = progress.progressFraction,
                        perkReadout = perkReadout,
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
    }

    val swapSlot = selectedSlotForSwap
    if (swapSlot != null) {
        EquipmentSwapDialog(
            slot = swapSlot,
            currentlyEquipped = playerLoadout.itemIn(swapSlot),
            ownedItems = personalInventory.ownedEquipmentForSlot(swapSlot),
            isBusy = isBusy,
            onEquip = { itemId ->
                onEquipItem(itemId)
                selectedSlotForSwap = null
            },
            onUnequip = {
                onUnequipSlot(swapSlot)
                selectedSlotForSwap = null
            },
            onDismiss = { selectedSlotForSwap = null },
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
private fun StatBadge(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = KinhearthPalette.CardElevated,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = KinhearthPalette.Parchment,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = KinhearthPalette.MutedSage,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EquipmentSlotRow(
    slot: EquipmentSlot,
    equippedItem: EquipmentItem?,
    ownedOptionsCount: Int,
    onClick: () -> Unit,
) {
    Surface(
        color = KinhearthPalette.CardElevated,
        shape = RoundedCornerShape(14.dp),
        border = if (equippedItem != null) {
            BorderStroke(1.dp, KinhearthPalette.HearthAmber.copy(alpha = 0.45f))
        } else {
            null
        },
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${slot.icon} ${slot.displayName}: ${equippedItem?.displayName ?: "Empty"}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (equippedItem != null) KinhearthPalette.HearthAmber else KinhearthPalette.MutedSage,
                )
                Text(
                    text = "$ownedOptionsCount owned • Swap",
                    style = MaterialTheme.typography.labelSmall,
                    color = KinhearthPalette.MossGreen,
                )
            }

            if (equippedItem != null) {
                Text(
                    text = equippedItem.tradeoffSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = KinhearthPalette.Parchment,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    EquipmentCatalog.statHighlights(equippedItem).forEach { badge ->
                        Surface(
                            color = KinhearthPalette.MossGreenDark,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = KinhearthPalette.MossGreen,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = "Tap to equip gear crafted for this slot.",
                    style = MaterialTheme.typography.bodySmall,
                    color = KinhearthPalette.MutedSage,
                )
            }
        }
    }
}

@Composable
private fun SkillProgressCard(
    skillType: SkillType,
    level: Int,
    xpIntoLevel: Long,
    xpForNextLevel: Long,
    progressFraction: Float,
    perkReadout: String,
) {
    Surface(
        color = KinhearthPalette.CardElevated,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${skillType.icon} ${skillType.displayName}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Lv. $level",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = KinhearthPalette.HearthAmber,
                )
            }

            LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = KinhearthPalette.MossGreen,
                trackColor = KinhearthPalette.DeepForestBg,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = perkReadout,
                    style = MaterialTheme.typography.labelSmall,
                    color = KinhearthPalette.MossGreen,
                )
                Text(
                    text = "$xpIntoLevel / $xpForNextLevel XP",
                    style = MaterialTheme.typography.labelSmall,
                    color = KinhearthPalette.MutedSage,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EquipmentSwapDialog(
    slot: EquipmentSlot,
    currentlyEquipped: EquipmentItem?,
    ownedItems: List<EquipmentItem>,
    isBusy: Boolean,
    onEquip: (String) -> Unit,
    onUnequip: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "${slot.icon} Swap ${slot.displayName}",
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Current: ${currentlyEquipped?.displayName ?: "None equipped"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = KinhearthPalette.HearthAmber,
                )

                if (ownedItems.isEmpty()) {
                    Text(
                        text = "You don't own any ${slot.displayName.lowercase()} yet. Visit the Forge tab to craft one!",
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.MutedSage,
                    )
                } else {
                    ownedItems.forEach { candidate ->
                        val isEquipped = candidate.id == currentlyEquipped?.id
                        val deltas = compareStatDeltas(
                            currentStats = currentlyEquipped?.stats ?: EquipmentStats(),
                            candidateStats = candidate.stats,
                        )
                        Surface(
                            color = KinhearthPalette.CardElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = if (isEquipped) {
                                BorderStroke(1.dp, KinhearthPalette.HearthAmber)
                            } else {
                                null
                            },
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
                                        text = "${candidate.displayName} (T${candidate.tier})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    if (!isEquipped) {
                                        Button(
                                            onClick = { onEquip(candidate.id) },
                                            enabled = !isBusy,
                                        ) {
                                            Text("Equip")
                                        }
                                    } else {
                                        Text(
                                            text = "Equipped",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = KinhearthPalette.HearthAmber,
                                        )
                                    }
                                }
                                Text(
                                    text = candidate.tradeoffSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KinhearthPalette.MutedSage,
                                )
                                if (!isEquipped && deltas.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        deltas.forEach { delta ->
                                            Surface(
                                                color = if (delta.isPositive) {
                                                    KinhearthPalette.MossGreenDark
                                                } else {
                                                    KinhearthPalette.ErrorCrimson.copy(alpha = 0.2f)
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                            ) {
                                                Text(
                                                    text = delta.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (delta.isPositive) {
                                                        KinhearthPalette.MossGreen
                                                    } else {
                                                        KinhearthPalette.ErrorCrimson
                                                    },
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (currentlyEquipped != null) {
                OutlinedButton(onClick = onUnequip, enabled = !isBusy) {
                    Text("Unequip")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}

private data class StatDeltaBadge(
    val label: String,
    val isPositive: Boolean,
)

private fun compareStatDeltas(
    currentStats: EquipmentStats,
    candidateStats: EquipmentStats,
): List<StatDeltaBadge> = buildList {
    fun addIntDelta(label: String, delta: Int, positiveIsGood: Boolean = true) {
        if (delta == 0) return
        val sign = if (delta > 0) "+$delta" else "$delta"
        val good = if (positiveIsGood) delta > 0 else delta < 0
        add(StatDeltaBadge("$sign $label", good))
    }

    fun addPctDelta(label: String, delta: Double) {
        val pct = (delta * 100.0).roundToInt()
        if (pct == 0) return
        val sign = if (pct > 0) "+$pct%" else "$pct%"
        add(StatDeltaBadge("$sign $label", pct > 0))
    }

    addIntDelta("ATK", candidateStats.attack - currentStats.attack)
    addIntDelta("DEF", candidateStats.defense - currentStats.defense)
    addIntDelta("Max HP", candidateStats.maxHpBonus - currentStats.maxHpBonus)
    val stepsDiff = currentStats.stepsPerActionReduction - candidateStats.stepsPerActionReduction
    if (stepsDiff != 0) {
        val sign = if (stepsDiff > 0) "+$stepsDiff" else "$stepsDiff"
        add(StatDeltaBadge("$sign Steps/Act", stepsDiff < 0))
    }
    addPctDelta("Crit/Rare", candidateStats.critRareDropChanceBonus - currentStats.critRareDropChanceBonus)
    addPctDelta("Beast Dmg", candidateStats.beastDamageBonusPct - currentStats.beastDamageBonusPct)
    addPctDelta("Monster DEF", candidateStats.monsterZoneDefenseBonusPct - currentStats.monsterZoneDefenseBonusPct)
    addPctDelta("Foraging", candidateStats.foragingYieldBonusPct - currentStats.foragingYieldBonusPct)
    addPctDelta("Mining", candidateStats.miningYieldBonusPct - currentStats.miningYieldBonusPct)
    addPctDelta("Woodcutting", candidateStats.woodcuttingYieldBonusPct - currentStats.woodcuttingYieldBonusPct)
    addPctDelta("Loot Cap", candidateStats.lootCapacityBonusPct - currentStats.lootCapacityBonusPct)
    addPctDelta("Pet XP", candidateStats.petXpBonusPct - currentStats.petXpBonusPct)
}
