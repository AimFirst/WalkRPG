package com.aimfirststudios.walkrpg.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.ItemDisplayResolver
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.PetExpedition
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
import com.aimfirststudios.walkrpg.ui.animation.AnimatedCounterText
import com.aimfirststudios.walkrpg.ui.animation.AnimatedLongCounterText
import com.aimfirststudios.walkrpg.ui.animation.TactileActionButton
import com.aimfirststudios.walkrpg.ui.animation.TactileOutlinedActionButton
import com.aimfirststudios.walkrpg.ui.components.HomesteadCabinSheetContent
import com.aimfirststudios.walkrpg.ui.components.SendGiftBottomSheet
import com.aimfirststudios.walkrpg.ui.components.TribeActivityFeedCard
import com.aimfirststudios.walkrpg.ui.components.TribeMailboxBottomSheet
import com.aimfirststudios.walkrpg.ui.components.TribeVillageCanvas
import com.aimfirststudios.walkrpg.ui.components.VillageTimeOfDay
import com.aimfirststudios.walkrpg.ui.components.WorldBossCard
import com.aimfirststudios.walkrpg.ui.components.buildingVisualTier
import com.aimfirststudios.walkrpg.ui.components.resolveLocalTimeOfDay
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.catalog.ArenaRewardItem
import com.kinhearth.domain.catalog.BuildingCatalog
import com.kinhearth.domain.catalog.BuildingType
import com.kinhearth.domain.catalog.HomesteadFurnitureType

private sealed interface VillageSelection {
    data class BuildingSheet(
        val buildingType: BuildingType,
        val expandDonations: Boolean = buildingType == BuildingType.STOREHOUSE,
    ) : VillageSelection

    data class HomesteadSheet(val memberId: String) : VillageSelection
}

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
    onDonateItem: (String, Long) -> Unit = { itemId, amount ->
        ItemKey.fromDbKey(itemId)?.let { onDonateResource(it, amount) }
    },
    onClaimBossChest: () -> Unit,
    onUpgradeHomestead: () -> Unit = {},
    onUpgradeHomesteadFurniture: (HomesteadFurnitureType) -> Unit = {},
    onSendGift: (String, String, Long, String) -> Unit = { _, _, _, _ -> },
    onClaimGift: (String) -> Unit = {},
    onAddSandboxDemoNeighbor: () -> Unit = {},
    activeAdventureHex: ExploredHex? = null,
    activeExpeditions: List<PetExpedition> = emptyList(),
    recentBossDamage: Long = 0L,
    recentBossDamageTriggerKey: Long = 0L,
    modifier: Modifier = Modifier,
) {
    var selection by remember { mutableStateOf<VillageSelection?>(null) }
    var timeOverride by remember { mutableStateOf<VillageTimeOfDay?>(null) }
    var showSendGiftDrawer by remember { mutableStateOf(false) }
    var giftInitialRecipientId by remember { mutableStateOf<String?>(null) }
    var showMailboxDrawer by remember { mutableStateOf(false) }
    var showWorldBossSheet by remember { mutableStateOf(false) }
    var showChronicleSheet by remember { mutableStateOf(false) }

    val selectedBuildingType = (selection as? VillageSelection.BuildingSheet)?.buildingType
    val selectedMemberId = (selection as? VillageSelection.HomesteadSheet)?.memberId

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(KinhearthPalette.DeepForestBg),
    ) {
        VillageTopHudStrip(
            tribe = tribe,
            membership = membership,
            tribeBuildings = tribeBuildings,
            tribeInventory = tribeInventory,
            unclaimedGiftCount = incomingGifts.count { !it.claimed },
            timeOverride = timeOverride,
            isBusy = isBusy,
            onCycleTimeOfDay = {
                timeOverride = when (timeOverride) {
                    null -> VillageTimeOfDay.DAY
                    VillageTimeOfDay.DAY -> VillageTimeOfDay.SUNSET
                    VillageTimeOfDay.SUNSET -> VillageTimeOfDay.NIGHT
                    VillageTimeOfDay.NIGHT -> null
                }
            },
            onOpenMailbox = { showMailboxDrawer = true },
            onOpenStorehouseDonate = {
                selection = VillageSelection.BuildingSheet(
                    buildingType = BuildingType.STOREHOUSE,
                    expandDonations = true,
                )
            },
        )

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            val isWideScreen = maxWidth >= 840.dp
            val sheetMaxHeight = maxHeight * 0.56f

            // Interactive 2D Living Village Canvas
            TribeVillageCanvas(
                currentPlayerId = playerId,
                tribeBuildings = tribeBuildings,
                tribeInventory = tribeInventory,
                tribeMembers = tribeMembers,
                tribePets = tribePets,
                exploredHexes = exploredHexes,
                activeAdventureHex = activeAdventureHex,
                activeExpeditions = activeExpeditions,
                tribeActivityFeed = tribeActivityFeed,
                selectedBuilding = selectedBuildingType,
                selectedMemberId = selectedMemberId,
                timeOfDayOverride = timeOverride,
                onSelectBuilding = { buildingType ->
                    selection = VillageSelection.BuildingSheet(
                        buildingType = buildingType,
                        expandDonations = buildingType == BuildingType.STOREHOUSE,
                    )
                },
                onSelectHomestead = { member ->
                    selection = VillageSelection.HomesteadSheet(member.playerId)
                },
                onTapEmptyGround = { selection = null },
                onTapCampfire = {
                    selection = VillageSelection.BuildingSheet(
                        buildingType = BuildingType.CENTRAL_CAMPFIRE,
                        expandDonations = false,
                    )
                },
                modifier = Modifier.fillMaxSize(),
            )

            // Compact Floating Utility Chips (top-left sky corner, unobtrusive)
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (activeWorldBoss != null) {
                    val claimReady = activeWorldBoss.defeated && !activeWorldBoss.hasClaimedReward(playerId)
                    Surface(
                        onClick = { showWorldBossSheet = true },
                        color = if (claimReady) KinhearthPalette.HearthAmberDark else Color(0xCC111F18),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (claimReady) KinhearthPalette.HearthAmber else Color(0xFF314D3D),
                        ),
                    ) {
                        Text(
                            text = if (claimReady) "🐉 Boss Chest!" else "🐉 Boss",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (claimReady) KinhearthPalette.HearthAmber else KinhearthPalette.Parchment,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }

                Surface(
                    onClick = { showChronicleSheet = true },
                    color = Color(0xCC111F18),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFF314D3D)),
                ) {
                    Text(
                        text = if (isRealtimeConnected) "📜 Live Feed" else "📜 Chronicle",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = KinhearthPalette.MossGreen,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }

                if (isLocalSandboxMode && tribeMembers.size <= 1) {
                    Surface(
                        onClick = { if (!isBusy) onAddSandboxDemoNeighbor() },
                        color = Color(0xCC111F18),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, KinhearthPalette.HearthAmber.copy(alpha = 0.65f)),
                    ) {
                        Text(
                            text = "+ Neighbor",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = KinhearthPalette.HearthAmber,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            // Subtle interaction prompt when no building or cabin is open
            if (selection == null) {
                Surface(
                    color = Color(0xC8101C16),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFF2B4637)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp),
                ) {
                    Text(
                        text = "Tap any building, homestead cabin, or roaming pet",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.MutedSage,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            // Contextual Side Drawer (Wide Desktop / Web)
            if (isWideScreen) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = selection != null,
                    enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
                    exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(12.dp)
                        .width(368.dp)
                        .fillMaxHeight(),
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.5.dp, Color(0xFF335241)),
                        tonalElevation = 8.dp,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        ContextualSelectionPanel(
                            selection = selection,
                            playerId = playerId,
                            tribe = tribe,
                            tribeMembers = tribeMembers,
                            personalInventory = personalInventory,
                            tribeInventory = tribeInventory,
                            tribeBuildings = tribeBuildings,
                            isBusy = isBusy,
                            onUpdateSelection = { selection = it },
                            onUpgradeBuilding = onUpgradeBuilding,
                            onDonateResource = onDonateResource,
                            onDonateItem = onDonateItem,
                            onUpgradeHomestead = onUpgradeHomestead,
                            onUpgradeHomesteadFurniture = onUpgradeHomesteadFurniture,
                            onOpenSendGift = { recipientId ->
                                giftInitialRecipientId = recipientId
                                showSendGiftDrawer = true
                            },
                            onClose = { selection = null },
                        )
                    }
                }
            } else {
                // Contextual Bottom Sheet (Mobile / Compact Viewports)
                androidx.compose.animation.AnimatedVisibility(
                    visible = selection != null,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                    modifier = Modifier.align(Alignment.BottomCenter),
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                        border = BorderStroke(1.dp, Color(0xFF335241)),
                        tonalElevation = 8.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = sheetMaxHeight),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp, bottom = 2.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Surface(
                                    color = KinhearthPalette.MutedSage.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier
                                        .width(38.dp)
                                        .height(4.dp),
                                ) {}
                            }
                            ContextualSelectionPanel(
                                selection = selection,
                                playerId = playerId,
                                tribe = tribe,
                                tribeMembers = tribeMembers,
                                personalInventory = personalInventory,
                                tribeInventory = tribeInventory,
                                tribeBuildings = tribeBuildings,
                                isBusy = isBusy,
                                onUpdateSelection = { selection = it },
                                onUpgradeBuilding = onUpgradeBuilding,
                                onDonateResource = onDonateResource,
                                onDonateItem = onDonateItem,
                                onUpgradeHomestead = onUpgradeHomestead,
                                onUpgradeHomesteadFurniture = onUpgradeHomesteadFurniture,
                                onOpenSendGift = { recipientId ->
                                    giftInitialRecipientId = recipientId
                                    showSendGiftDrawer = true
                                },
                                onClose = { selection = null },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showWorldBossSheet && activeWorldBoss != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showWorldBossSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                WorldBossCard(
                    boss = activeWorldBoss,
                    playerId = playerId,
                    isBusy = isBusy,
                    onClaimChest = onClaimBossChest,
                    compact = false,
                    recentDamageDealt = recentBossDamage,
                    recentDamageTriggerKey = recentBossDamageTriggerKey,
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showChronicleSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showChronicleSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                TribeActivityFeedCard(
                    events = tribeActivityFeed,
                    isRealtimeConnected = isRealtimeConnected,
                    isLocalSandboxMode = isLocalSandboxMode,
                    maxVisibleCount = 40,
                    maxListHeight = 320.dp,
                )
                Spacer(Modifier.height(16.dp))
            }
        }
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
private fun VillageTopHudStrip(
    tribe: Tribe,
    membership: TribeMembership?,
    tribeBuildings: TribeBuildingsMap,
    tribeInventory: InventoryMap,
    unclaimedGiftCount: Int,
    timeOverride: VillageTimeOfDay?,
    isBusy: Boolean,
    onCycleTimeOfDay: () -> Unit,
    onOpenMailbox: () -> Unit,
    onOpenStorehouseDonate: () -> Unit,
) {
    val activeTime = timeOverride ?: remember { resolveLocalTimeOfDay() }
    val timeChipLabel = if (timeOverride == null) {
        "Auto • ${activeTime.label}"
    } else {
        activeTime.label
    }

    Surface(
        color = KinhearthPalette.CardPine,
        border = BorderStroke(1.dp, KinhearthPalette.CardElevated),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${tribe.name} Village",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.MossGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AnimatedCounterText(
                            targetValue = tribeBuildings.totalVillageLevel,
                            prefix = "Village Lv. ",
                            style = MaterialTheme.typography.labelSmall,
                            color = KinhearthPalette.MutedSage,
                        )
                        AnimatedLongCounterText(
                            targetValue = membership?.contributedScoutingSteps ?: 0L,
                            prefix = "• Scouting: ",
                            suffix = " steps",
                            style = MaterialTheme.typography.labelSmall,
                            color = KinhearthPalette.MutedSage,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        onClick = onCycleTimeOfDay,
                        color = KinhearthPalette.CardElevated,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(
                            text = timeChipLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = KinhearthPalette.Parchment,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenMailbox,
                        enabled = !isBusy,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = if (unclaimedGiftCount > 0) "📬 ($unclaimedGiftCount)" else "📬",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    TactileActionButton(
                        onClick = onOpenStorehouseDonate,
                        enabled = !isBusy,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text("Donate", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                CompactHudResourceBadge(
                    label = "Wood",
                    quantity = tribeInventory.quantityOf(ItemKey.OAK_WOOD),
                    accent = KinhearthPalette.HearthAmber,
                    modifier = Modifier.weight(1f),
                )
                CompactHudResourceBadge(
                    label = "Stone",
                    quantity = tribeInventory.quantityOf(ItemKey.RIVER_STONE),
                    accent = KinhearthPalette.QuarrySlate,
                    modifier = Modifier.weight(1f),
                )
                CompactHudResourceBadge(
                    label = "Ore",
                    quantity = tribeInventory.quantityOf(ItemKey.IRON_ORE),
                    accent = KinhearthPalette.Parchment,
                    modifier = Modifier.weight(1f),
                )
                CompactHudResourceBadge(
                    label = "Berries",
                    quantity = tribeInventory.quantityOf(ItemKey.SUNBERRY),
                    accent = KinhearthPalette.SunberryCoral,
                    modifier = Modifier.weight(1f),
                )
                CompactHudResourceBadge(
                    label = "Shards",
                    quantity = tribeInventory.quantityOf(ArenaRewardItem.StarlightShard.id),
                    accent = KinhearthPalette.MossGreen,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun CompactHudResourceBadge(
    label: String,
    quantity: Long,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = KinhearthPalette.CardElevated,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = KinhearthPalette.MutedSage,
                maxLines = 1,
            )
            AnimatedLongCounterText(
                targetValue = quantity,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
            )
        }
    }
}

@Composable
private fun ContextualSelectionPanel(
    selection: VillageSelection?,
    playerId: String,
    tribe: Tribe,
    tribeMembers: List<TribeMemberProfile>,
    personalInventory: InventoryMap,
    tribeInventory: InventoryMap,
    tribeBuildings: TribeBuildingsMap,
    isBusy: Boolean,
    onUpdateSelection: (VillageSelection) -> Unit,
    onUpgradeBuilding: (BuildingType) -> Unit,
    onDonateResource: (ItemKey, Long) -> Unit,
    onDonateItem: (String, Long) -> Unit,
    onUpgradeHomestead: () -> Unit,
    onUpgradeHomesteadFurniture: (HomesteadFurnitureType) -> Unit,
    onOpenSendGift: (String?) -> Unit,
    onClose: () -> Unit,
) {
    when (selection) {
        null -> Unit

        is VillageSelection.BuildingSheet -> {
            BuildingContextualSheetContent(
                buildingType = selection.buildingType,
                expandDonations = selection.expandDonations,
                tribe = tribe,
                personalInventory = personalInventory,
                tribeInventory = tribeInventory,
                tribeBuildings = tribeBuildings,
                isBusy = isBusy,
                onToggleDonations = {
                    onUpdateSelection(
                        selection.copy(expandDonations = !selection.expandDonations)
                    )
                },
                onUpgradeBuilding = { onUpgradeBuilding(selection.buildingType) },
                onDonateResource = onDonateResource,
                onDonateItem = onDonateItem,
                onClose = onClose,
            )
        }

        is VillageSelection.HomesteadSheet -> {
            val member = tribeMembers.firstOrNull { it.playerId == selection.memberId }
            if (member == null) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Homestead unavailable", style = MaterialTheme.typography.titleSmall)
                        TextButton(onClick = onClose) { Text("Close") }
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (member.playerId == playerId) "Your Homestead Plot" else "Tribe Neighbor Plot",
                            style = MaterialTheme.typography.labelMedium,
                            color = KinhearthPalette.MossGreen,
                            fontWeight = FontWeight.Bold,
                        )
                        TextButton(onClick = onClose) {
                            Text("✕ Close")
                        }
                    }
                    HomesteadCabinSheetContent(
                        member = member,
                        isOwnPlot = member.playerId == playerId,
                        personalInventory = personalInventory,
                        isBusy = isBusy,
                        onUpgradeCabin = onUpgradeHomestead,
                        onUpgradeFurniture = onUpgradeHomesteadFurniture,
                        onSendGiftToMember = { recipientId -> onOpenSendGift(recipientId) },
                        onDismiss = onClose,
                    )
                }
            }
        }
    }
}

@Composable
private fun BuildingContextualSheetContent(
    buildingType: BuildingType,
    expandDonations: Boolean,
    tribe: Tribe,
    personalInventory: InventoryMap,
    tribeInventory: InventoryMap,
    tribeBuildings: TribeBuildingsMap,
    isBusy: Boolean,
    onToggleDonations: () -> Unit,
    onUpgradeBuilding: () -> Unit,
    onDonateResource: (ItemKey, Long) -> Unit,
    onDonateItem: (String, Long) -> Unit,
    onClose: () -> Unit,
) {
    val currentLevel = tribeBuildings.levelOf(buildingType)
    val visualTier = buildingVisualTier(currentLevel)
    val upgradeCost = BuildingCatalog.upgradeCost(buildingType, currentLevel)
    val isMaxLevel = currentLevel >= BuildingCatalog.MAX_LEVEL
    val canAfford = !isMaxLevel && tribeInventory.canAffordItems(upgradeCost.allItemCosts)
    val activeBuff = BuildingCatalog.currentBuffSummary(buildingType, currentLevel)
    val nextPreview = BuildingCatalog.nextLevelPreview(buildingType, currentLevel)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${buildingType.icon} ${buildingType.displayName}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = KinhearthPalette.HearthAmber,
                )
                Text(
                    text = "Lv. $currentLevel • ${visualTier.label} Tier",
                    style = MaterialTheme.typography.labelSmall,
                    color = KinhearthPalette.MutedSage,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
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
                TextButton(onClick = onClose) {
                    Text("✕")
                }
            }
        }

        // Current Perks Card
        Surface(
            color = KinhearthPalette.CardElevated,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "Active Perk: $activeBuff",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = KinhearthPalette.MossGreen,
                )
                Text(
                    text = buildingType.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = KinhearthPalette.Parchment,
                )
            }
        }

        // Upgrade Cost & Action
        Surface(
            color = KinhearthPalette.CardElevated,
            shape = RoundedCornerShape(14.dp),
            border = if (canAfford) BorderStroke(1.dp, KinhearthPalette.HearthAmber.copy(alpha = 0.7f)) else null,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!isMaxLevel) {
                    Text(
                        text = "Next (Lv. ${upgradeCost.toLevel}): $nextPreview",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.HearthAmber,
                    )

                    val costParts = upgradeCost.allItemCosts.entries.joinToString(" • ") { (itemId, qty) ->
                        "${tribeInventory.quantityOf(itemId)}/$qty ${ItemDisplayResolver.resolve(itemId).displayName}"
                    }
                    Text(
                        text = "Storehouse Cost: $costParts",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (canAfford) KinhearthPalette.Parchment else KinhearthPalette.ErrorCrimson,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TactileActionButton(
                            onClick = onUpgradeBuilding,
                            enabled = !isBusy && canAfford,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Upgrade to Lv. ${upgradeCost.toLevel}")
                        }
                        if (buildingType != BuildingType.STOREHOUSE) {
                            OutlinedButton(
                                onClick = onToggleDonations,
                                enabled = !isBusy,
                            ) {
                                Text(if (expandDonations) "Hide Donate" else "Donate Resources")
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Maximum Level Reached",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.HearthAmber,
                    )
                    if (buildingType != BuildingType.STOREHOUSE) {
                        OutlinedButton(
                            onClick = onToggleDonations,
                            enabled = !isBusy,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(if (expandDonations) "Hide Donate" else "Donate Resources")
                        }
                    }
                }
            }
        }

        // Donate Resources Section (always expanded on Storehouse, toggleable elsewhere)
        if (expandDonations) {
            if (buildingType == BuildingType.STOREHOUSE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ResourcePill(
                        label = "Wood",
                        quantity = tribeInventory.quantityOf(ItemKey.OAK_WOOD),
                        accent = KinhearthPalette.HearthAmber,
                        modifier = Modifier.weight(1f),
                    )
                    ResourcePill(
                        label = "Stone",
                        quantity = tribeInventory.quantityOf(ItemKey.RIVER_STONE),
                        accent = KinhearthPalette.QuarrySlate,
                        modifier = Modifier.weight(1f),
                    )
                    ResourcePill(
                        label = "Ore",
                        quantity = tribeInventory.quantityOf(ItemKey.IRON_ORE),
                        accent = KinhearthPalette.Parchment,
                        modifier = Modifier.weight(1f),
                    )
                    ResourcePill(
                        label = "Sunberry",
                        quantity = tribeInventory.quantityOf(ItemKey.SUNBERRY),
                        accent = KinhearthPalette.SunberryCoral,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Text(
                text = "Donate Personal Resources to ${tribe.name}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = KinhearthPalette.MossGreen,
            )
            Text(
                text = "Shared materials & Starlight Shards remain in the Tribe Storehouse for everyone to upgrade village buildings.",
                style = MaterialTheme.typography.bodySmall,
                color = KinhearthPalette.MutedSage,
            )
            ItemKey.personalResources.forEach { itemKey ->
                DonationDrawerRow(
                    displayName = itemKey.displayName,
                    available = personalInventory.quantityOf(itemKey),
                    isBusy = isBusy,
                    onDonate = { amount -> onDonateResource(itemKey, amount) },
                )
            }
            DonationDrawerRow(
                displayName = ArenaRewardItem.StarlightShard.displayName,
                available = personalInventory.quantityOf(ArenaRewardItem.StarlightShard.id),
                isBusy = isBusy,
                onDonate = { amount -> onDonateItem(ArenaRewardItem.StarlightShard.id, amount) },
            )
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun DonationDrawerRow(
    displayName: String,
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
                    text = displayName,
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
                TactileOutlinedActionButton(
                    onClick = { onDonate(1L) },
                    enabled = !isBusy && available >= 1L,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("+1")
                }
                TactileOutlinedActionButton(
                    onClick = { onDonate(5L) },
                    enabled = !isBusy && available >= 5L,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("+5")
                }
                TactileOutlinedActionButton(
                    onClick = { onDonate(10L) },
                    enabled = !isBusy && available >= 10L,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("+10")
                }
                TactileActionButton(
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
