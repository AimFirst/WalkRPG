package com.aimfirststudios.walkrpg.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.PlayerHomestead
import com.aimfirststudios.walkrpg.domain.model.TribeMemberProfile
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.catalog.HomesteadCatalog
import com.kinhearth.ui.sprites.SpriteStripAnimator
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun TribeHomesteadsCard(
    currentPlayerId: String,
    tribeMembers: List<TribeMemberProfile>,
    isLocalSandboxMode: Boolean,
    isBusy: Boolean,
    onInspectHomestead: (TribeMemberProfile) -> Unit,
    onOpenSendGift: (String?) -> Unit,
    onAddSandboxDemoNeighbor: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val orderedMembers = tribeMembers.sortedWith(
        compareByDescending<TribeMemberProfile> { it.playerId == currentPlayerId }
            .thenByDescending { it.homestead.cabinTier }
            .thenBy { it.displayName }
    )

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
                        text = "Personal Homesteads",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.HearthAmber,
                    )
                    Text(
                        text = "Upgrade your cabin, mount earned trophies, or visit a family member's plot.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.MutedSage,
                    )
                }
                if (tribeMembers.any { it.playerId != currentPlayerId }) {
                    OutlinedButton(
                        onClick = { onOpenSendGift(null) },
                        enabled = !isBusy,
                    ) {
                        Text("🎁 Gift")
                    }
                }
            }

            if (orderedMembers.isEmpty()) {
                Text(
                    text = "No Tribe homestead plots loaded yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = KinhearthPalette.MutedSage,
                )
            } else {
                orderedMembers.forEach { member ->
                    val isOwn = member.playerId == currentPlayerId
                    val tierInfo = HomesteadCatalog.tierInfo(member.homestead.cabinTier)
                    val trophyIcons = member.homestead.placedTrophies
                        .mapNotNull { HomesteadCatalog.trophyByKey(it)?.icon }
                        .joinToString(" ")

                    Surface(
                        color = KinhearthPalette.CardElevated,
                        shape = RoundedCornerShape(14.dp),
                        border = if (isOwn) {
                            BorderStroke(1.5.dp, KinhearthPalette.HearthAmber.copy(alpha = 0.65f))
                        } else {
                            null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onInspectHomestead(member) },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = if (isOwn) {
                                        "🏡 ${member.displayName}'s Homestead (You)"
                                    } else {
                                        "🏘️ ${member.displayName}'s Homestead"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isOwn) KinhearthPalette.HearthAmber else KinhearthPalette.Parchment,
                                )
                                Text(
                                    text = "Tier ${tierInfo.tier} ${tierInfo.title} • Lv.${member.level} • ${member.homestead.placedTrophies.size}/${tierInfo.maxTrophies} Trophies",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KinhearthPalette.MutedSage,
                                )
                                if (trophyIcons.isNotBlank()) {
                                    Text(
                                        text = "Displayed: $trophyIcons",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KinhearthPalette.MossGreen,
                                    )
                                }
                            }
                            Text(
                                text = if (isOwn) "Decorate →" else "Visit →",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = KinhearthPalette.MossGreen,
                            )
                        }
                    }
                }
            }

            if (isLocalSandboxMode && tribeMembers.size <= 1) {
                OutlinedButton(
                    onClick = onAddSandboxDemoNeighbor,
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("+ Add Demo Family Neighbor (Test Visits & Gifts)")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomesteadCabinBottomSheet(
    member: TribeMemberProfile,
    isOwnPlot: Boolean,
    personalInventory: InventoryMap,
    unlockedTrophyKeys: Set<String>,
    isBusy: Boolean,
    onUpgradeCabin: () -> Unit,
    onToggleTrophy: (String) -> Unit,
    onSendGiftToMember: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        HomesteadCabinSheetContent(
            member = member,
            isOwnPlot = isOwnPlot,
            personalInventory = personalInventory,
            unlockedTrophyKeys = unlockedTrophyKeys,
            isBusy = isBusy,
            onUpgradeCabin = onUpgradeCabin,
            onToggleTrophy = onToggleTrophy,
            onSendGiftToMember = onSendGiftToMember,
            onDismiss = onDismiss,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomesteadCabinSheetContent(
    member: TribeMemberProfile,
    isOwnPlot: Boolean,
    personalInventory: InventoryMap,
    unlockedTrophyKeys: Set<String>,
    isBusy: Boolean,
    onUpgradeCabin: () -> Unit,
    onToggleTrophy: (String) -> Unit,
    onSendGiftToMember: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val homestead = member.homestead
    val tierInfo = HomesteadCatalog.tierInfo(homestead.cabinTier)
    val upgradeCosts = HomesteadCatalog.upgradeCost(homestead.cabinTier)
    val canAffordUpgrade = upgradeCosts != null && personalInventory.canAfford(upgradeCosts)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${member.displayName}'s ${tierInfo.title}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = KinhearthPalette.HearthAmber,
                )
                Text(
                    text = "Cabin Tier ${tierInfo.tier}/${HomesteadCatalog.MAX_CABIN_TIER} • ${homestead.placedTrophies.size}/${tierInfo.maxTrophies} Trophies Mounted",
                    style = MaterialTheme.typography.labelSmall,
                    color = KinhearthPalette.MutedSage,
                )
            }
            if (!isOwnPlot) {
                Button(
                    onClick = {
                        onDismiss()
                        onSendGiftToMember(member.playerId)
                    },
                    enabled = !isBusy,
                ) {
                    Text("🎁 Send Gift")
                }
            }
        }

        HomesteadCabinCanvas(
            homestead = homestead,
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp),
        )

        Text(
            text = tierInfo.description,
            style = MaterialTheme.typography.bodySmall,
            color = KinhearthPalette.Parchment,
        )

        if (isOwnPlot) {
            if (upgradeCosts != null) {
                val nextTierInfo = HomesteadCatalog.tierInfo(homestead.cabinTier + 1)
                val costSummary = upgradeCosts.entries.joinToString(" • ") { (key, qty) ->
                    "${personalInventory.quantityOf(key)}/$qty ${key.displayName}"
                }
                Surface(
                    color = KinhearthPalette.CardElevated,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Next Upgrade: Tier ${nextTierInfo.tier} ${nextTierInfo.title} (${nextTierInfo.maxTrophies} Trophy Pedestals)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = KinhearthPalette.MossGreen,
                        )
                        Text(
                            text = "Personal Cost: $costSummary",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (canAffordUpgrade) KinhearthPalette.Parchment else KinhearthPalette.ErrorCrimson,
                        )
                        Button(
                            onClick = onUpgradeCabin,
                            enabled = !isBusy && canAffordUpgrade,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Upgrade Cabin to Tier ${nextTierInfo.tier}")
                        }
                    }
                }
            } else {
                Text(
                    text = "Maximum Homestead Tier Reached!",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = KinhearthPalette.HearthAmber,
                )
            }

            Text(
                text = "Trophy Shelf (${homestead.placedTrophies.size}/${tierInfo.maxTrophies} Placed)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )

            HomesteadCatalog.allTrophies.forEach { trophy ->
                val isUnlocked = trophy.key in unlockedTrophyKeys
                val isPlaced = trophy.key in homestead.placedTrophies
                Surface(
                    color = if (isPlaced) KinhearthPalette.MossGreenDark else KinhearthPalette.CardElevated,
                    shape = RoundedCornerShape(12.dp),
                    border = if (isPlaced) BorderStroke(1.dp, KinhearthPalette.MossGreen) else null,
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
                                text = "${trophy.icon} ${trophy.displayName}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isUnlocked) KinhearthPalette.Parchment else KinhearthPalette.MutedSage,
                            )
                            Text(
                                text = if (isUnlocked) "Earned • Ready to mount" else "Locked: ${trophy.unlockRequirement}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isUnlocked) KinhearthPalette.MossGreen else KinhearthPalette.MutedSage,
                            )
                        }
                        if (isUnlocked) {
                            OutlinedButton(
                                onClick = { onToggleTrophy(trophy.key) },
                                enabled = !isBusy && (isPlaced || homestead.placedTrophies.size < tierInfo.maxTrophies),
                            ) {
                                Text(if (isPlaced) "Remove" else "Place")
                            }
                        }
                    }
                }
            }
        } else {
            Text(
                text = "Placed Trophies",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            if (homestead.placedTrophies.isEmpty()) {
                Text(
                    text = "${member.displayName} hasn't mounted any trophies yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = KinhearthPalette.MutedSage,
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    homestead.placedTrophies.mapNotNull { HomesteadCatalog.trophyByKey(it) }.forEach { trophy ->
                        Surface(
                            color = KinhearthPalette.HearthAmberDark,
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(
                                text = "${trophy.icon} ${trophy.displayName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = KinhearthPalette.HearthAmber,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun HomesteadCabinCanvas(
    homestead: PlayerHomestead,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "homesteadScene")
    val animPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "smokeAndStars",
    )
    val tier = homestead.cabinTier.coerceIn(1, 5)
    val tierInfo = HomesteadCatalog.tierInfo(tier)
    val cabinTint = when {
        tier >= 5 -> Color(0xFF7B5AC8)
        tier >= 4 -> Color(0xFF3E8E68)
        tier >= 3 -> Color(0xFF9C5E3B)
        tier == 2 -> Color(0xFFB57845)
        else -> Color(0xFFC98B4B)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0E1D28),
                        Color(0xFF152922),
                        Color(0xFF1C3527),
                    )
                )
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val groundY = size.height * 0.78f

            // Starry night sky motes
            for (i in 0 until 7) {
                val sx = size.width * (0.10f + 0.13f * i)
                val sy = size.height * (0.14f + (i % 3) * 0.08f)
                val twinkle = 0.4f + 0.5f * ((sin(animPhase + i) + 1f) * 0.5f)
                drawCircle(
                    color = Color(0xFFFFE7A3).copy(alpha = twinkle),
                    radius = if (tier >= 5) 3.2f else 2.2f,
                    center = Offset(sx, sy),
                )
            }

            // Ground clearing
            drawOval(
                color = Color(0xFF234732),
                topLeft = Offset(size.width * 0.10f, groundY - 12f),
                size = Size(size.width * 0.80f, 44f),
            )

            // Chimney smoke particles for Tier 3+
            if (tier >= 3) {
                val chimX = cx + 28f
                for (i in 0 until 3) {
                    val lift = ((animPhase / (2f * PI.toFloat())) + i * 0.33f) % 1f
                    drawCircle(
                        color = Color(0xFFD8E4EC).copy(alpha = (1f - lift) * 0.45f),
                        radius = 4f + lift * 7f,
                        center = Offset(chimX + sin(animPhase + i) * 6f, size.height * 0.34f - lift * 28f),
                    )
                }
            }
        }

        // Data-driven cabin sprite (or safe fallback badge)
        SpriteStripAnimator(
            entity = tierInfo,
            fallbackTint = cabinTint,
            fallbackBadgeText = "T$tier",
            contentDescription = tierInfo.title,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 14.dp)
                .size(92.dp),
        )

        // Placed trophy sprites along the front pedestals
        if (homestead.placedTrophies.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                homestead.placedTrophies.forEach { key ->
                    val trophy = HomesteadCatalog.trophyByKey(key)
                    if (trophy != null) {
                        val badgeColor = when (key) {
                            "world_boss_slayer_banner" -> KinhearthPalette.SunberryCoral
                            "master_forager_wreath" -> KinhearthPalette.MossGreen
                            "guardian_hatcher_statue" -> KinhearthPalette.QuarrySlate
                            "frontier_trailblazer_compass" -> KinhearthPalette.HearthAmber
                            "master_artisan_anvil" -> Color(0xFFD0A9F5)
                            else -> Color(0xFFFFD166)
                        }
                        SpriteStripAnimator(
                            entity = trophy,
                            fallbackTint = badgeColor,
                            fallbackBadgeText = trophy.icon,
                            contentDescription = trophy.displayName,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }
    }
}
