package com.aimfirststudios.walkrpg.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.catalog.ArmoryTierStatus
import com.kinhearth.domain.catalog.CollectionCategoryProgress
import com.kinhearth.domain.catalog.CollectionLogBonuses
import com.kinhearth.domain.catalog.CollectionLogSnapshot
import com.kinhearth.domain.catalog.ProgressionTierCatalog
import kotlin.math.roundToInt

/**
 * Collection Log screen tracking completion across Hex Mastery (T1-T5),
 * Armory Sets (T1-T5), Standard Pets (30), and Ascended Pets (30), with
 * permanent global stat perks wired into [HeroStatCalculator].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CodexScreen(
    collectionLog: CollectionLogSnapshot,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CollectionOverviewCard(collectionLog = collectionLog)

        collectionLog.allCategories.forEach { categoryProgress ->
            CollectionCategoryCard(progress = categoryProgress)
        }

        ArmorySetsChecklistCard(statuses = collectionLog.armoryTierStatuses)

        HexMasteryChecklistCard(masteredTiers = collectionLog.masteredHexTiers)

        Spacer(Modifier.height(12.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CollectionOverviewCard(collectionLog: CollectionLogSnapshot) {
    val bonuses = collectionLog.totalBonuses
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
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
                        text = "Kinhearth Collection Log",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = KinhearthPalette.HearthAmber,
                    )
                    Text(
                        text = "Complete realm milestones to unlock permanent account-wide perks.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.MutedSage,
                    )
                }
                Surface(
                    color = KinhearthPalette.CardElevated,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(
                        text = "${collectionLog.totalEntriesCompleted} / ${collectionLog.totalEntriesTarget}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.Parchment,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            LinearProgressIndicator(
                progress = { collectionLog.overallFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = KinhearthPalette.HearthAmber,
                trackColor = KinhearthPalette.CardElevated,
            )

            val perkBadges = activePerkLabels(bonuses)
            if (perkBadges.isEmpty()) {
                Text(
                    text = "Active Global Perks: None yet — reach any first milestone below!",
                    style = MaterialTheme.typography.labelSmall,
                    color = KinhearthPalette.MutedSage,
                )
            } else {
                Text(
                    text = "Active Global Stat Perks",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = KinhearthPalette.MossGreen,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    perkBadges.forEach { badge ->
                        Surface(
                            color = KinhearthPalette.MossGreenDark,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = KinhearthPalette.MossGreen,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CollectionCategoryCard(progress: CollectionCategoryProgress) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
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
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${progress.category.icon} ${progress.category.displayName}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = KinhearthPalette.Parchment,
                )
                Text(
                    text = "${progress.completedCount} / ${progress.targetCount}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = KinhearthPalette.HearthAmber,
                )
            }

            LinearProgressIndicator(
                progress = { progress.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = KinhearthPalette.MossGreen,
                trackColor = KinhearthPalette.CardElevated,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                progress.milestones.forEach { milestone ->
                    val unlocked = progress.completedCount >= milestone.requiredCount
                    Surface(
                        color = if (unlocked) KinhearthPalette.MossGreenDark else KinhearthPalette.CardElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (unlocked) KinhearthPalette.MossGreen else KinhearthPalette.CardPine,
                        ),
                    ) {
                        Text(
                            text = "${if (unlocked) "✓" else "🔒"} ${milestone.requiredCount}: ${milestone.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (unlocked) KinhearthPalette.MossGreen else KinhearthPalette.MutedSage,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArmorySetsChecklistCard(statuses: List<ArmoryTierStatus>) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "🛡️ Tier 1–5 Armory Set Completion",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = KinhearthPalette.HearthAmber,
            )
            statuses.forEach { status ->
                val tierTitle = ProgressionTierCatalog.forTier(status.tier).title
                Surface(
                    color = KinhearthPalette.CardElevated,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Tier ${status.tier} • $tierTitle",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = KinhearthPalette.Parchment,
                        )
                        Text(
                            text = if (status.isSetComplete) {
                                "✓ All 4 Slots"
                            } else {
                                "${status.coveredSlots.size} / 4 Slots"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (status.isSetComplete) KinhearthPalette.MossGreen else KinhearthPalette.MutedSage,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HexMasteryChecklistCard(masteredTiers: Set<Int>) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "🗺️ Realm Tier 3★ Hex Mastery",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = KinhearthPalette.HearthAmber,
            )
            ProgressionTierCatalog.all.forEach { tier ->
                val done = tier.tierNumber in masteredTiers
                Surface(
                    color = KinhearthPalette.CardElevated,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "T${tier.tierNumber} • ${tier.title}",
                            style = MaterialTheme.typography.labelLarge,
                            color = KinhearthPalette.Parchment,
                        )
                        Text(
                            text = if (done) "★★★ Mastered" else "0/1 (3★ Needed)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (done) Color(0xFFFFD54F) else KinhearthPalette.MutedSage,
                        )
                    }
                }
            }
        }
    }
}

private fun activePerkLabels(bonuses: CollectionLogBonuses): List<String> = buildList {
    if (bonuses.mightBonusPct > 0.0) add("+${(bonuses.mightBonusPct * 100.0).roundToInt()}% Might")
    if (bonuses.foragingFlatBonus > 0) add("+${bonuses.foragingFlatBonus} Foraging")
    if (bonuses.spiritFlatBonus > 0) add("+${bonuses.spiritFlatBonus} Spirit")
    if (bonuses.petBondXpBonusPct > 0.0) add("+${(bonuses.petBondXpBonusPct * 100.0).roundToInt()}% Pet Bond XP")
    if (bonuses.resourceYieldBonusPct > 0.0) add("+${(bonuses.resourceYieldBonusPct * 100.0).roundToInt()}% Resource Yield")
    if (bonuses.critRareDropBonusPct > 0.0) add("+${(bonuses.critRareDropBonusPct * 100.0).roundToInt()}% Crit & Rare Drop")
    if (bonuses.stepsPerActionReduction > 0) add("-${bonuses.stepsPerActionReduction} Steps/Action")
    if (bonuses.maxStaminaFlatBonus > 0) add("+${bonuses.maxStaminaFlatBonus} Max Stamina")
}
