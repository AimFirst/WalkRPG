package com.aimfirststudios.walkrpg.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.domain.engine.CombatGambitEvaluator
import com.aimfirststudios.walkrpg.domain.engine.EffectivePlayerStats
import com.aimfirststudios.walkrpg.domain.engine.TierWinRateSimulation
import com.aimfirststudios.walkrpg.domain.model.CombatGambit
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.catalog.ConsumableCatalog
import com.kinhearth.domain.catalog.PetElement
import kotlin.math.roundToInt

@Composable
fun CombatTacticsCard(
    savedGambit: CombatGambit,
    effectiveStats: EffectivePlayerStats,
    personalInventory: InventoryMap,
    activePartnerPet: Pet?,
    exploredHexes: List<ExploredHex>,
    isBusy: Boolean,
    onSaveGambit: (CombatGambit) -> Unit,
    modifier: Modifier = Modifier,
) {
    var draftGambit by remember(savedGambit) { mutableStateOf(savedGambit.sanitized()) }

    LaunchedEffect(savedGambit) {
        draftGambit = savedGambit.sanitized()
    }

    val isDirty = draftGambit != savedGambit.sanitized()
    val simulations = remember(
        draftGambit,
        effectiveStats,
        personalInventory,
        activePartnerPet,
        exploredHexes,
    ) {
        CombatGambitEvaluator.simulateUnlockedTierWinRates(
            stats = effectiveStats,
            gambit = draftGambit,
            personalInventory = personalInventory,
            activePartnerPet = activePartnerPet,
            exploredHexes = exploredHexes,
        )
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier,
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Combat Tactics & Gambits",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.SunberryCoral,
                    )
                    Text(
                        text = "Tune Tier II+ auto-potions and elemental rune focus to survive tough monster hexes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.MutedSage,
                    )
                }
                if (isDirty) {
                    Button(
                        onClick = { onSaveGambit(draftGambit) },
                        enabled = !isBusy,
                    ) {
                        Text("Save")
                    }
                }
            }

            // Brewed Potions Stock Summary
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ConsumableCatalog.allPotions.forEach { potion ->
                    val qty = personalInventory.quantityOf(potion.id)
                    Surface(
                        color = KinhearthPalette.CardElevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "🧪 ${potion.displayName}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "$qty in pack (+${potion.healPercent}% HP)",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (qty > 0L) KinhearthPalette.MossGreen else KinhearthPalette.MutedSage,
                            )
                        }
                    }
                }
            }

            // Auto-Drink Potion Toggle & Threshold Slider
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Auto-Drink Healing Potion",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Drink when HP drops to ${draftGambit.healThresholdPercent}% or below",
                                style = MaterialTheme.typography.labelSmall,
                                color = KinhearthPalette.HearthAmber,
                            )
                        }
                        Switch(
                            checked = draftGambit.autoDrinkPotion,
                            onCheckedChange = { checked ->
                                draftGambit = draftGambit.copy(autoDrinkPotion = checked)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = KinhearthPalette.HearthAmber,
                                checkedTrackColor = KinhearthPalette.HearthAmberDark,
                            ),
                        )
                    }

                    Slider(
                        value = draftGambit.healThresholdPercent.toFloat(),
                        onValueChange = { raw ->
                            val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(
                                CombatGambit.MIN_THRESHOLD_PERCENT,
                                CombatGambit.MAX_THRESHOLD_PERCENT,
                            )
                            draftGambit = draftGambit.copy(healThresholdPercent = snapped)
                        },
                        valueRange = CombatGambit.MIN_THRESHOLD_PERCENT.toFloat()..CombatGambit.MAX_THRESHOLD_PERCENT.toFloat(),
                        enabled = draftGambit.autoDrinkPotion,
                        colors = SliderDefaults.colors(
                            thumbColor = KinhearthPalette.HearthAmber,
                            activeTrackColor = KinhearthPalette.HearthAmber,
                        ),
                    )
                }
            }

            // Elemental Advantage Toggle & Rune Selector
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Prioritize Elemental Advantage",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "+15% combat power matching hex element (+30% with partner synergy)",
                                style = MaterialTheme.typography.labelSmall,
                                color = KinhearthPalette.MossGreen,
                            )
                        }
                        Switch(
                            checked = draftGambit.prioritizeElementalAdvantage,
                            onCheckedChange = { checked ->
                                draftGambit = draftGambit.copy(prioritizeElementalAdvantage = checked)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = KinhearthPalette.MossGreen,
                                checkedTrackColor = KinhearthPalette.MossGreenDark,
                            ),
                        )
                    }

                    if (draftGambit.prioritizeElementalAdvantage) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = draftGambit.preferredRuneElement == null,
                                onClick = { draftGambit = draftGambit.copy(preferredRuneElement = null) },
                                label = { Text("✨ Auto Match") },
                            )
                            PetElement.entries.forEach { element ->
                                FilterChip(
                                    selected = draftGambit.preferredRuneElement == element,
                                    onClick = { draftGambit = draftGambit.copy(preferredRuneElement = element) },
                                    label = { Text("${element.icon} ${element.displayName}") },
                                )
                            }
                        }
                    }
                }
            }

            // Simulated Win-Rate Breakdown per Unlocked Tier
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Simulated Win-Rate by Unlocked Tier",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = KinhearthPalette.HearthAmber,
                )
                simulations.forEach { sim ->
                    TierSimulationRow(simulation = sim)
                }
            }

            if (isDirty) {
                Button(
                    onClick = { onSaveGambit(draftGambit) },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Save Combat Tactics")
                }
            }
        }
    }
}

@Composable
private fun TierSimulationRow(simulation: TierWinRateSimulation) {
    val animatedWinFraction by animateFloatAsState(
        targetValue = (simulation.tacticalWinRatePct / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 350),
        label = "winRateBar",
    )
    val delta = simulation.tacticalWinRatePct - simulation.baseWinRatePct
    val barColor = when {
        simulation.tacticalWinRatePct >= 70 -> KinhearthPalette.MossGreen
        simulation.tacticalWinRatePct >= 45 -> KinhearthPalette.HearthAmber
        else -> KinhearthPalette.SunberryCoral
    }

    Surface(
        color = KinhearthPalette.CardElevated,
        shape = RoundedCornerShape(12.dp),
        border = if (simulation.hasPartnerSynergy || simulation.potionSustained) {
            BorderStroke(1.dp, barColor.copy(alpha = 0.45f))
        } else {
            null
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Tier ${simulation.tier} • ${simulation.sampleBiome.displayName} (Pwr ${simulation.monsterPower})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                val deltaText = if (delta > 0) " (+$delta%)" else ""
                Text(
                    text = "${simulation.tacticalWinRatePct}% Win$deltaText",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = barColor,
                )
            }
            LinearProgressIndicator(
                progress = { animatedWinFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = barColor,
                trackColor = KinhearthPalette.DeepForestBg,
            )
            val tags = buildList {
                simulation.activeRuneElement?.let { element ->
                    val syn = if (simulation.hasPartnerSynergy) " + Partner Synergy" else ""
                    add("${element.icon} ${element.displayName} Rune$syn")
                }
                if (simulation.potionSustained) {
                    add("🧪 Auto-Potion Active")
                } else if (simulation.tier >= 2) {
                    add("Brew potions for Tier ${simulation.tier} safety")
                }
            }
            if (tags.isNotEmpty()) {
                Text(
                    text = tags.joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = KinhearthPalette.MutedSage,
                )
            }
        }
    }
}
