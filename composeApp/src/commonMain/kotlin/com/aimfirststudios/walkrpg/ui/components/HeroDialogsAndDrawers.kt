package com.aimfirststudios.walkrpg.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.domain.model.HeroBodyType
import com.aimfirststudios.walkrpg.domain.model.HeroCustomizationPalette
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.catalog.EquipmentCatalog
import com.kinhearth.domain.catalog.EquipmentItem
import com.kinhearth.domain.catalog.EquipmentSlot
import com.kinhearth.domain.catalog.EquipmentStats
import com.kinhearth.domain.catalog.RuneCatalog
import com.kinhearth.domain.stats.StatBreakdown
import com.kinhearth.ui.sprites.AdventureSprites
import com.kinhearth.ui.sprites.SpriteStripAnimator
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HeroCustomizationSheet(
    currentBodyType: HeroBodyType,
    currentAccentHex: String,
    isBusy: Boolean,
    onSave: (HeroBodyType, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedBody by remember(currentBodyType) { mutableStateOf(currentBodyType) }
    var selectedHex by remember(currentAccentHex) {
        mutableStateOf(HeroCustomizationPalette.sanitizeAccentHex(currentAccentHex))
    }
    val previewColor = remember(selectedHex) { parseHexColor(selectedHex) }
    val previewSpec = remember(selectedBody) { AdventureSprites.heroFor(selectedBody).idle }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Customize Hero Look",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = KinhearthPalette.HearthAmber,
            )

            // Live Animated Preview Pedestal
            Surface(
                color = KinhearthPalette.DeepForestBg,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, previewColor.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawOval(
                            color = previewColor.copy(alpha = 0.55f),
                            topLeft = Offset(size.width * 0.5f - 34.dp.toPx(), size.height * 0.72f),
                            size = Size(68.dp.toPx(), 14.dp.toPx()),
                            style = Stroke(width = 2.dp.toPx()),
                        )
                    }
                    SpriteStripAnimator(
                        spec = previewSpec,
                        modifier = Modifier.size(72.dp),
                        fallbackTint = previewColor,
                        contentDescription = "Preview of ${selectedBody.displayName} hero",
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Hero Preset",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    HeroBodyType.entries.forEachIndexed { index, preset ->
                        SegmentedButton(
                            selected = selectedBody == preset,
                            onClick = { selectedBody = preset },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = HeroBodyType.entries.size,
                            ),
                        ) {
                            Text(preset.displayName, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Cloak & Aura Accent",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HeroCustomizationPalette.options.forEach { option ->
                        val optionColor = parseHexColor(option.hex)
                        val isSelected = selectedHex.equals(option.hex, ignoreCase = true)
                        Surface(
                            color = KinhearthPalette.CardElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) optionColor else KinhearthPalette.DeepForestBg,
                            ),
                            modifier = Modifier.clickable { selectedHex = option.hex },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(optionColor)
                                        .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape),
                                )
                                Text(
                                    text = option.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = KinhearthPalette.Parchment,
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = { onSave(selectedBody, selectedHex) },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KinhearthPalette.HearthAmber,
                        contentColor = KinhearthPalette.DeepForestBg,
                    ),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Save Look", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatBreakdownSheet(
    breakdown: StatBreakdown,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${breakdown.icon} ${breakdown.label}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = KinhearthPalette.HearthAmber,
                )
                Surface(
                    color = KinhearthPalette.MossGreenDark,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(
                        text = breakdown.totalDisplay,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = KinhearthPalette.MossGreen,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            if (breakdown.shortDescription.isNotBlank()) {
                Text(
                    text = breakdown.shortDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = KinhearthPalette.MutedSage,
                )
            }

            Surface(
                color = KinhearthPalette.CardElevated,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Base",
                            style = MaterialTheme.typography.bodyMedium,
                            color = KinhearthPalette.MutedSage,
                        )
                        Text(
                            text = breakdown.baseDisplay,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = KinhearthPalette.Parchment,
                        )
                    }

                    if (breakdown.modifiers.isEmpty()) {
                        Text(
                            text = "No active modifiers yet. Equip gear, upgrade your Homestead, or bring a Partner Pet!",
                            style = MaterialTheme.typography.bodySmall,
                            color = KinhearthPalette.MutedSage,
                        )
                    } else {
                        breakdown.modifiers.forEach { mod ->
                            val isGood = if (breakdown.lowerIsBetter) {
                                mod.numericDelta < 0
                            } else {
                                mod.numericDelta >= 0
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = mod.sourceName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = KinhearthPalette.Parchment,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = mod.bonusDisplay,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isGood) KinhearthPalette.MossGreen else KinhearthPalette.HearthAmber,
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = KinhearthPalette.DeepForestBg)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Total",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = KinhearthPalette.HearthAmber,
                        )
                        Text(
                            text = breakdown.totalDisplay,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = KinhearthPalette.HearthAmber,
                        )
                    }
                }
            }

            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(bottom = 12.dp),
            ) {
                Text("Close")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EquipmentSlotDrawer(
    slot: EquipmentSlot,
    currentlyEquipped: EquipmentItem?,
    ownedItems: List<EquipmentItem>,
    isBusy: Boolean,
    onEquip: (String) -> Unit,
    onUnequip: () -> Unit,
    onDismiss: () -> Unit,
    personalInventory: InventoryMap = InventoryMap(),
    socketedRuneIds: List<String> = emptyList(),
    onSocketRune: (Int, String) -> Unit = { _, _ -> },
    onUnsocketRune: (Int) -> Unit = {},
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${slot.icon} ${slot.paperDollLabel()}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = KinhearthPalette.HearthAmber,
                )
                if (currentlyEquipped != null) {
                    OutlinedButton(onClick = onUnequip, enabled = !isBusy) {
                        Text("Unequip")
                    }
                }
            }

            Text(
                text = "Equipped: ${currentlyEquipped?.displayName ?: "Empty Slot"}",
                style = MaterialTheme.typography.labelMedium,
                color = KinhearthPalette.MutedSage,
            )

            if (currentlyEquipped != null && currentlyEquipped.runeSocketCount > 0) {
                Surface(
                    color = KinhearthPalette.CardElevated,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Rune Sockets (${socketedRuneIds.size}/${currentlyEquipped.runeSocketCount})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = KinhearthPalette.HearthAmber,
                        )
                        val ownedRunes = RuneCatalog.all.filter { personalInventory.quantityOf(it.id) > 0L }
                        for (socketIdx in 0 until currentlyEquipped.runeSocketCount) {
                            val runeId = socketedRuneIds.getOrNull(socketIdx)
                            val socketedRune = runeId?.let { RuneCatalog.byId(it) }
                            if (socketedRune != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        SpriteStripAnimator(
                                            spec = socketedRune.sprite,
                                            modifier = Modifier.size(28.dp),
                                            fallbackTint = Color(socketedRune.element.accentColorHex),
                                        )
                                        Column {
                                            Text(
                                                text = socketedRune.displayName,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = KinhearthPalette.Parchment,
                                            )
                                            Text(
                                                text = EquipmentCatalog.statHighlights(socketedRune.stats).joinToString(" • "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = KinhearthPalette.MossGreen,
                                            )
                                        }
                                    }
                                    TextButton(
                                        onClick = { onUnsocketRune(socketIdx) },
                                        enabled = !isBusy,
                                    ) {
                                        Text("Remove")
                                    }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Socket ${socketIdx + 1}: Empty",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = KinhearthPalette.MutedSage,
                                    )
                                    if (ownedRunes.isEmpty()) {
                                        Text(
                                            text = "Craft Elemental Runes in Forge & Alchemy to socket here.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = KinhearthPalette.MutedSage,
                                        )
                                    } else {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            ownedRunes.forEach { rune ->
                                                val qty = personalInventory.quantityOf(rune.id)
                                                OutlinedButton(
                                                    onClick = { onSocketRune(socketIdx, rune.id) },
                                                    enabled = !isBusy,
                                                ) {
                                                    Text("${rune.element.icon} ${rune.displayName} (x$qty)")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (ownedItems.isEmpty()) {
                Surface(
                    color = KinhearthPalette.CardElevated,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "You don't own any ${slot.paperDollLabel().lowercase()} yet. Visit the Forge tab to craft gear!",
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.MutedSage,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            } else {
                ownedItems.forEach { candidate ->
                    val isEquipped = candidate.id == currentlyEquipped?.id
                    val deltas = compareStatDeltas(
                        currentStats = currentlyEquipped?.stats ?: EquipmentStats(),
                        candidateStats = candidate.stats,
                    )
                    Surface(
                        color = KinhearthPalette.CardElevated,
                        shape = RoundedCornerShape(14.dp),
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
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                SpriteStripAnimator(
                                    entity = candidate,
                                    modifier = Modifier.size(36.dp),
                                    fallbackBadgeText = "T${candidate.tier}",
                                    contentDescription = candidate.displayName,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${candidate.displayName} (Tier ${candidate.tier})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = candidate.tradeoffSummary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = KinhearthPalette.MutedSage,
                                    )
                                }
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
                                        fontWeight = FontWeight.Bold,
                                        color = KinhearthPalette.HearthAmber,
                                    )
                                }
                            }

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

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

private data class StatDeltaBadge(
    val label: String,
    val isPositive: Boolean,
)

private fun compareStatDeltas(
    currentStats: EquipmentStats,
    candidateStats: EquipmentStats,
): List<StatDeltaBadge> = buildList {
    fun addIntDelta(label: String, delta: Int) {
        if (delta == 0) return
        val sign = if (delta > 0) "+$delta" else "$delta"
        add(StatDeltaBadge("$sign $label", delta > 0))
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
