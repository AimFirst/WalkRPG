package com.aimfirststudios.walkrpg.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.PlayerHomestead
import com.aimfirststudios.walkrpg.domain.model.UnlockedAchievement
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.catalog.AchievementCatalog
import com.kinhearth.domain.catalog.AchievementScope
import com.kinhearth.domain.catalog.HomesteadCatalog
import com.kinhearth.domain.catalog.HomesteadFurnitureType
import com.kinhearth.ui.sprites.SpriteStripAnimator
import kotlin.math.PI
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonalHomesteadScreen(
    player: Player,
    homestead: PlayerHomestead,
    personalInventory: InventoryMap,
    unlockedAchievements: List<UnlockedAchievement>,
    isBusy: Boolean,
    onUpgradeFurniture: (HomesteadFurnitureType) -> Unit,
    onUpgradeCabin: () -> Unit,
    onOpenAchievements: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tierInfo = HomesteadCatalog.tierInfo(homestead.cabinTier)
    val cabinUpgradeCosts = HomesteadCatalog.allUpgradeCosts(homestead.cabinTier)
    val canAffordCabin = cabinUpgradeCosts != null && personalInventory.canAffordItems(cabinUpgradeCosts)
    val perkBonuses = HomesteadCatalog.computePerkBonuses(homestead)
    val personalBadges = unlockedAchievements
        .filter { it.scope == AchievementScope.PLAYER && it.ownerId == player.id }
        .groupBy { it.achievementKey }
        .mapNotNull { (key, entries) ->
            val def = AchievementCatalog.byKey(key) ?: return@mapNotNull null
            val topTier = entries.maxByOrNull { it.tier.tierNumber }?.tier ?: return@mapNotNull null
            def to topTier
        }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Cabin Interior & Achievement Points Hero Card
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${player.displayName}'s ${tierInfo.title}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = KinhearthPalette.HearthAmber,
                        )
                        Text(
                            text = "Cabin Tier ${tierInfo.tier}/${HomesteadCatalog.MAX_CABIN_TIER} • Furniture Power ${homestead.totalFurnitureLevel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = KinhearthPalette.MutedSage,
                        )
                    }
                    Surface(
                        color = KinhearthPalette.HearthAmberDark,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, KinhearthPalette.HearthAmber.copy(alpha = 0.7f)),
                    ) {
                        Text(
                            text = "⭐ ${homestead.achievementPoints} AP",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = KinhearthPalette.HearthAmber,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }

                CozyCabinInteriorShowcase(homestead = homestead)

                val perkBadges = perkBonuses.summaryBadges()
                if (perkBadges.isNotEmpty()) {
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
                                    fontWeight = FontWeight.SemiBold,
                                    color = KinhearthPalette.MossGreen,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onOpenAchievements,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Earn More Achievement Points →")
                }
            }
        }

        // 4 Functional Furnishings
        Text(
            text = "Cabin Furnishings",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = KinhearthPalette.HearthAmber,
        )

        HomesteadCatalog.allFurniture.forEach { def ->
            val level = homestead.furnitureLevel(def.type)
            val cost = def.upgradePointCost(level)
            val canAfford = cost != null && homestead.achievementPoints >= cost
            val nextPreview = def.nextLevelPreview(level)
            val tint = furnitureAccentColor(def.type)

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            color = KinhearthPalette.CardElevated,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(52.dp),
                        ) {
                            SpriteStripAnimator(
                                entity = def,
                                fallbackTint = tint,
                                fallbackBadgeText = def.type.icon,
                                contentDescription = def.type.displayName,
                                modifier = Modifier
                                    .size(52.dp)
                                    .padding(6.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = def.type.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = KinhearthPalette.Parchment,
                                )
                                Surface(
                                    color = tint.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Text(
                                        text = "Lv. $level/${def.maxLevel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = tint,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                            Text(
                                text = def.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = KinhearthPalette.MutedSage,
                            )
                        }
                    }

                    Surface(
                        color = KinhearthPalette.CardElevated,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "Active Perk: ${def.activePerkSummary(level)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = KinhearthPalette.MossGreen,
                            )
                            if (nextPreview != null) {
                                Text(
                                    text = "Next Lv. ${level + 1}: $nextPreview",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KinhearthPalette.MutedSage,
                                )
                            }
                        }
                    }

                    if (cost != null) {
                        Button(
                            onClick = { onUpgradeFurniture(def.type) },
                            enabled = !isBusy && canAfford,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = KinhearthPalette.HearthAmber,
                                contentColor = KinhearthPalette.DeepForestBg,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                if (canAfford) {
                                    "Upgrade ${def.type.displayName} ($cost AP)"
                                } else {
                                    "Need $cost AP to Upgrade"
                                }
                            )
                        }
                    } else {
                        Text(
                            text = "Masterwork Level Reached ✓",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = KinhearthPalette.HearthAmber,
                        )
                    }
                }
            }
        }

        // Explorer's Desk Displayed Personal Achievement Badges
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(18.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Explorer's Desk • Personal Badges",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = KinhearthPalette.HearthAmber,
                )
                if (personalBadges.isEmpty()) {
                    Text(
                        text = "Your Explorer's Desk will proudly display Personal Achievement badges as you earn them.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.MutedSage,
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        personalBadges.forEach { (def, topTier) ->
                            Surface(
                                color = KinhearthPalette.CardElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, KinhearthPalette.HearthAmber.copy(alpha = 0.5f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    SpriteStripAnimator(
                                        entity = def,
                                        fallbackTint = KinhearthPalette.HearthAmber,
                                        fallbackBadgeText = def.icon,
                                        contentDescription = def.title,
                                        modifier = Modifier.size(24.dp),
                                    )
                                    Text(
                                        text = "${def.title} (${topTier.displayName})",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = KinhearthPalette.Parchment,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Cabin Architecture Tier Upgrade Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(18.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Cabin Architecture (Tier ${tierInfo.tier}/${HomesteadCatalog.MAX_CABIN_TIER})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = KinhearthPalette.Parchment,
                )
                Text(
                    text = tierInfo.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = KinhearthPalette.MutedSage,
                )
                if (cabinUpgradeCosts != null) {
                    val nextTierInfo = HomesteadCatalog.tierInfo(homestead.cabinTier + 1)
                    val costSummary = cabinUpgradeCosts.entries.joinToString(" • ") { (itemId, qty) ->
                        "${personalInventory.quantityOf(itemId)}/$qty ${com.aimfirststudios.walkrpg.domain.model.ItemDisplayResolver.resolve(itemId).displayName}"
                    }
                    Text(
                        text = "Next: Tier ${nextTierInfo.tier} ${nextTierInfo.title} ($costSummary)",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (canAffordCabin) KinhearthPalette.MossGreen else KinhearthPalette.MutedSage,
                    )
                    OutlinedButton(
                        onClick = onUpgradeCabin,
                        enabled = !isBusy && canAffordCabin,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Upgrade Cabin to Tier ${nextTierInfo.tier}")
                    }
                } else {
                    Text(
                        text = "Maximum Cabin Architecture Reached ✓",
                        style = MaterialTheme.typography.labelMedium,
                        color = KinhearthPalette.HearthAmber,
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun CozyCabinInteriorShowcase(
    homestead: PlayerHomestead,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "cabinInterior")
    val emberPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "hearthEmbers",
    )
    val tierInfo = HomesteadCatalog.tierInfo(homestead.cabinTier)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(186.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1A1412),
                        Color(0xFF281D18),
                        Color(0xFF1F2B21),
                    )
                )
            ),
    ) {
        // Allowed ambient hearth ember glow & wood floor backdrop only
        Canvas(modifier = Modifier.fillMaxSize()) {
            val hearthX = size.width * 0.5f
            val hearthY = size.height * 0.34f
            drawCircle(
                color = Color(0xFFFFA947).copy(alpha = 0.14f + 0.05f * sin(emberPhase)),
                radius = size.height * 0.42f,
                center = Offset(hearthX, hearthY),
            )
            for (i in 0 until 5) {
                val lift = ((emberPhase / (2f * PI.toFloat())) + i * 0.2f) % 1f
                val ex = hearthX + sin(emberPhase + i * 1.3f) * 28f
                val ey = hearthY - lift * 36f
                drawCircle(
                    color = Color(0xFFFFC86B).copy(alpha = (1f - lift) * 0.55f),
                    radius = 2.4f,
                    center = Offset(ex, ey),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SpriteStripAnimator(
                entity = tierInfo,
                fallbackTint = KinhearthPalette.HearthAmber,
                fallbackBadgeText = "T${tierInfo.tier}",
                contentDescription = tierInfo.title,
                modifier = Modifier.size(68.dp),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HomesteadCatalog.allFurniture.forEach { def ->
                    val level = homestead.furnitureLevel(def.type)
                    val accent = furnitureAccentColor(def.type)
                    Surface(
                        color = Color(0xCC121E18),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            SpriteStripAnimator(
                                entity = def,
                                fallbackTint = accent,
                                fallbackBadgeText = def.type.icon,
                                contentDescription = def.type.displayName,
                                modifier = Modifier.size(34.dp),
                            )
                            Text(
                                text = def.type.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = KinhearthPalette.Parchment,
                            )
                            Text(
                                text = "Lv.$level",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = accent,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun furnitureAccentColor(type: HomesteadFurnitureType): Color = when (type) {
    HomesteadFurnitureType.COZY_BED -> KinhearthPalette.SunberryCoral
    HomesteadFurnitureType.ALCHEMIST_SHELF -> Color(0xFFD0A9F5)
    HomesteadFurnitureType.EXPLORERS_DESK -> KinhearthPalette.HearthAmber
    HomesteadFurnitureType.PET_CUSHION -> KinhearthPalette.MossGreen
}
