package com.aimfirststudios.walkrpg.ui.screens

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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.PlayerLoadout
import com.aimfirststudios.walkrpg.domain.model.PlayerSkillsMap
import com.aimfirststudios.walkrpg.domain.model.Tribe
import com.aimfirststudios.walkrpg.domain.model.TribeActivityEvent
import com.aimfirststudios.walkrpg.domain.model.TribeBuildingsMap
import com.aimfirststudios.walkrpg.domain.model.TribeGift
import com.aimfirststudios.walkrpg.domain.model.TribeMemberProfile
import com.aimfirststudios.walkrpg.domain.model.TribeMembership
import com.aimfirststudios.walkrpg.domain.model.TribePetWithCustody
import com.aimfirststudios.walkrpg.domain.model.TribeWorldBoss
import com.aimfirststudios.walkrpg.ui.components.HomesteadCabinBottomSheet
import com.aimfirststudios.walkrpg.ui.components.SendGiftBottomSheet
import com.aimfirststudios.walkrpg.ui.components.TribeActivityFeedCard
import com.aimfirststudios.walkrpg.ui.components.TribeHomesteadsCard
import com.aimfirststudios.walkrpg.ui.components.TribeMailboxBottomSheet
import com.aimfirststudios.walkrpg.ui.components.WorldBossCard
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.catalog.BuildingCatalog
import com.kinhearth.domain.catalog.BuildingType
import com.kinhearth.domain.catalog.BuildingUpgradeCost
import com.kinhearth.domain.catalog.HomesteadCatalog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TribeVillageScreen(
    playerId: String,
    player: Player? = null,
    playerSkills: PlayerSkillsMap = PlayerSkillsMap(),
    playerLoadout: PlayerLoadout = PlayerLoadout.empty(),
    tribe: Tribe,
    membership: TribeMembership?,
    personalInventory: InventoryMap,
    tribeInventory: InventoryMap,
    tribeBuildings: TribeBuildingsMap,
    tribePets: List<TribePetWithCustody> = emptyList(),
    exploredHexes: List<ExploredHex> = emptyList(),
    activeWorldBoss: TribeWorldBoss?,
    tribeActivityFeed: List<TribeActivityEvent>,
    tribeMembers: List<TribeMemberProfile> = emptyList(),
    incomingGifts: List<TribeGift> = emptyList(),
    sentGifts: List<TribeGift> = emptyList(),
    isRealtimeConnected: Boolean,
    isLocalSandboxMode: Boolean,
    isBusy: Boolean,
    onUpgradeBuilding: (BuildingType) -> Unit,
    onDonateResource: (ItemKey, Long) -> Unit,
    onClaimBossChest: () -> Unit,
    onUpgradeHomestead: () -> Unit = {},
    onToggleHomesteadTrophy: (String) -> Unit = {},
    onSendGift: (String, String, Long, String) -> Unit = { _, _, _, _ -> },
    onClaimGift: (String) -> Unit = {},
    onAddSandboxDemoNeighbor: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var showDonationDrawer by remember { mutableStateOf(false) }
    var inspectedMemberId by remember { mutableStateOf<String?>(null) }
    var showSendGiftDrawer by remember { mutableStateOf(false) }
    var giftInitialRecipientId by remember { mutableStateOf<String?>(null) }
    var showMailboxDrawer by remember { mutableStateOf(false) }

    val inspectedMember = inspectedMemberId?.let { targetId ->
        tribeMembers.firstOrNull { it.playerId == targetId }
    }
    val unlockedTrophyKeys = remember(
        player,
        playerSkills,
        playerLoadout,
        membership,
        tribePets,
        exploredHexes,
        activeWorldBoss,
        tribeActivityFeed,
    ) {
        if (player == null) {
            emptySet()
        } else {
            HomesteadCatalog.unlockedTrophyKeys(
                player = player,
                skills = playerSkills,
                loadout = playerLoadout,
                membership = membership,
                tribePets = tribePets,
                exploredHexes = exploredHexes,
                activeWorldBoss = activeWorldBoss,
                activityFeed = tribeActivityFeed,
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Tribe Village & Shared Storehouse Card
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
                            text = "${tribe.name} Village",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = KinhearthPalette.MossGreen,
                        )
                        Text(
                            text = "Village Lv. ${tribeBuildings.totalVillageLevel} • Your Scouting: ${membership?.contributedScoutingSteps ?: 0L} steps",
                            style = MaterialTheme.typography.labelSmall,
                            color = KinhearthPalette.MutedSage,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showMailboxDrawer = true },
                            enabled = !isBusy,
                        ) {
                            val badge = incomingGifts.count { !it.claimed }
                            Text(if (badge > 0) "📬 ($badge)" else "📬 Mail")
                        }
                        Button(
                            onClick = { showDonationDrawer = true },
                            enabled = !isBusy,
                        ) {
                            Text("Donate")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ResourcePill(
                        label = "Oak Wood",
                        quantity = tribeInventory.quantityOf(ItemKey.OAK_WOOD),
                        accent = KinhearthPalette.HearthAmber,
                        modifier = Modifier.weight(1f),
                    )
                    ResourcePill(
                        label = "River Stone",
                        quantity = tribeInventory.quantityOf(ItemKey.RIVER_STONE),
                        accent = KinhearthPalette.QuarrySlate,
                        modifier = Modifier.weight(1f),
                    )
                    ResourcePill(
                        label = "Sunberry",
                        quantity = tribeInventory.quantityOf(ItemKey.SUNBERRY),
                        accent = KinhearthPalette.SunberryCoral,
                        modifier = Modifier.weight(1f),
                    )
                }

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
                    ) {
                        Text(
                            text = "Shared Tribe Scouting Points",
                            style = MaterialTheme.typography.bodySmall,
                            color = KinhearthPalette.MutedSage,
                        )
                        Text(
                            text = "${tribeInventory.quantityOf(ItemKey.SCOUTING_POINTS)} pts",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = KinhearthPalette.MossGreen,
                        )
                    }
                }
            }
        }

        // Personal Homesteads (View & Upgrade Own Cabin, Visit Family Cabins)
        TribeHomesteadsCard(
            currentPlayerId = playerId,
            tribeMembers = tribeMembers,
            isLocalSandboxMode = isLocalSandboxMode,
            isBusy = isBusy,
            onInspectHomestead = { member -> inspectedMemberId = member.playerId },
            onOpenSendGift = { targetId ->
                giftInitialRecipientId = targetId
                showSendGiftDrawer = true
            },
            onAddSandboxDemoNeighbor = onAddSandboxDemoNeighbor,
        )

        // Weekly Co-op Tribe World Boss
        if (activeWorldBoss != null) {
            WorldBossCard(
                boss = activeWorldBoss,
                playerId = playerId,
                isBusy = isBusy,
                onClaimChest = onClaimBossChest,
                compact = false,
            )
        }

        // Individual Upgradeable Tribe Buildings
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
                    text = "Village Buildings",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = KinhearthPalette.HearthAmber,
                )
                Text(
                    text = "Upgrade buildings from the shared Tribe Storehouse to unlock recipes and Tribe-wide passive buffs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = KinhearthPalette.MutedSage,
                )

                BuildingType.entries.forEach { buildingType ->
                    val currentLevel = tribeBuildings.levelOf(buildingType)
                    val upgradeCost = BuildingCatalog.upgradeCost(buildingType, currentLevel)
                    val isMaxLevel = currentLevel >= BuildingCatalog.MAX_LEVEL
                    val canAfford = !isMaxLevel && tribeInventory.canAfford(upgradeCost.costsByItem)

                    TribeBuildingCard(
                        buildingType = buildingType,
                        currentLevel = currentLevel,
                        upgradeCost = upgradeCost,
                        tribeInventory = tribeInventory,
                        isMaxLevel = isMaxLevel,
                        canAfford = canAfford,
                        isBusy = isBusy,
                        onUpgrade = { onUpgradeBuilding(buildingType) },
                    )
                }
            }
        }

        // Live Tribe Chronicle Feed
        TribeActivityFeedCard(
            events = tribeActivityFeed,
            isRealtimeConnected = isRealtimeConnected,
            isLocalSandboxMode = isLocalSandboxMode,
            maxVisibleCount = 40,
            maxListHeight = 280.dp,
        )

        Spacer(Modifier.height(12.dp))
    }

    if (showDonationDrawer) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showDonationDrawer = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Donate Personal Resources to ${tribe.name}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = KinhearthPalette.MossGreen,
                )
                Text(
                    text = "Shared materials remain in the Tribe Storehouse for everyone to upgrade village buildings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = KinhearthPalette.MutedSage,
                )

                ItemKey.personalResources.forEach { itemKey ->
                    DonationDrawerRow(
                        itemKey = itemKey,
                        available = personalInventory.quantityOf(itemKey),
                        isBusy = isBusy,
                        onDonate = { amount -> onDonateResource(itemKey, amount) },
                    )
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (inspectedMember != null) {
        HomesteadCabinBottomSheet(
            member = inspectedMember,
            isOwnPlot = inspectedMember.playerId == playerId,
            personalInventory = personalInventory,
            unlockedTrophyKeys = unlockedTrophyKeys,
            isBusy = isBusy,
            onUpgradeCabin = onUpgradeHomestead,
            onToggleTrophy = onToggleHomesteadTrophy,
            onSendGiftToMember = { recipientId ->
                giftInitialRecipientId = recipientId
                showSendGiftDrawer = true
            },
            onDismiss = { inspectedMemberId = null },
        )
    }

    if (showMailboxDrawer) {
        TribeMailboxBottomSheet(
            incomingGifts = incomingGifts,
            sentGifts = sentGifts,
            tribeMembers = tribeMembers,
            isBusy = isBusy,
            onClaimGift = onClaimGift,
            onOpenSendGift = {
                giftInitialRecipientId = null
                showSendGiftDrawer = true
            },
            onDismiss = { showMailboxDrawer = false },
        )
    }

    if (showSendGiftDrawer) {
        SendGiftBottomSheet(
            currentPlayerId = playerId,
            tribeMembers = tribeMembers,
            personalInventory = personalInventory,
            initialRecipientId = giftInitialRecipientId,
            isBusy = isBusy,
            onSendGift = onSendGift,
            onDismiss = { showSendGiftDrawer = false },
        )
    }
}

@Composable
private fun TribeBuildingCard(
    buildingType: BuildingType,
    currentLevel: Int,
    upgradeCost: BuildingUpgradeCost,
    tribeInventory: InventoryMap,
    isMaxLevel: Boolean,
    canAfford: Boolean,
    isBusy: Boolean,
    onUpgrade: () -> Unit,
) {
    val activeBuff = BuildingCatalog.currentBuffSummary(buildingType, currentLevel)
    val nextPreview = BuildingCatalog.nextLevelPreview(buildingType, currentLevel)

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
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${buildingType.icon} ${buildingType.displayName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = buildingType.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.MutedSage,
                    )
                }
                Surface(
                    color = KinhearthPalette.HearthAmberDark,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(
                        text = "Lv. $currentLevel",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = KinhearthPalette.HearthAmber,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Text(
                text = "Active: $activeBuff",
                style = MaterialTheme.typography.labelMedium,
                color = KinhearthPalette.MossGreen,
            )

            if (!isMaxLevel) {
                Text(
                    text = "Next (Lv. ${upgradeCost.toLevel}): $nextPreview",
                    style = MaterialTheme.typography.labelSmall,
                    color = KinhearthPalette.HearthAmber,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val woodHave = tribeInventory.quantityOf(ItemKey.OAK_WOOD)
                    val stoneHave = tribeInventory.quantityOf(ItemKey.RIVER_STONE)
                    val berryHave = tribeInventory.quantityOf(ItemKey.SUNBERRY)
                    Text(
                        text = "Cost: $woodHave/${upgradeCost.oakWood} Wood • $stoneHave/${upgradeCost.riverStone} Stone • $berryHave/${upgradeCost.sunberry} Berries",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (canAfford) KinhearthPalette.Parchment else KinhearthPalette.ErrorCrimson,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = onUpgrade,
                        enabled = !isBusy && canAfford,
                    ) {
                        Text("Upgrade")
                    }
                }
            } else {
                Text(
                    text = "Maximum Level Reached",
                    style = MaterialTheme.typography.labelMedium,
                    color = KinhearthPalette.HearthAmber,
                )
            }
        }
    }
}

@Composable
private fun DonationDrawerRow(
    itemKey: ItemKey,
    available: Long,
    isBusy: Boolean,
    onDonate: (Long) -> Unit,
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
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = itemKey.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "In Pack: $available",
                    style = MaterialTheme.typography.labelMedium,
                    color = KinhearthPalette.MutedSage,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { onDonate(1L) },
                    enabled = !isBusy && available >= 1L,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("+1")
                }
                OutlinedButton(
                    onClick = { onDonate(5L) },
                    enabled = !isBusy && available >= 5L,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("+5")
                }
                OutlinedButton(
                    onClick = { onDonate(10L) },
                    enabled = !isBusy && available >= 10L,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("+10")
                }
                Button(
                    onClick = { onDonate(available) },
                    enabled = !isBusy && available > 0L,
                    modifier = Modifier.weight(1.2f),
                ) {
                    Text("All")
                }
            }
        }
    }
}
