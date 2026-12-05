package com.aimfirststudios.walkrpg.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.domain.model.CombatGambit
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.HeroBodyType
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.PlayerHomestead
import com.aimfirststudios.walkrpg.domain.model.PlayerLoadout
import com.aimfirststudios.walkrpg.domain.model.PlayerSkillsMap
import com.aimfirststudios.walkrpg.domain.model.TribeBuildingsMap
import com.aimfirststudios.walkrpg.domain.model.TribeMemberProfile
import com.aimfirststudios.walkrpg.domain.model.UnlockedAchievement
import com.aimfirststudios.walkrpg.ui.animation.AnimatedCounterText
import com.aimfirststudios.walkrpg.ui.animation.AnimatedLongCounterText
import com.aimfirststudios.walkrpg.ui.animation.FloatingLevelUpPill
import com.aimfirststudios.walkrpg.ui.animation.ShimmerProgressBar
import com.aimfirststudios.walkrpg.ui.components.AppVersionFooter
import com.aimfirststudios.walkrpg.ui.components.CombatTacticsCard
import com.aimfirststudios.walkrpg.ui.components.EquipmentSlotDrawer
import com.aimfirststudios.walkrpg.ui.components.HeroCustomizationSheet
import com.aimfirststudios.walkrpg.ui.components.HeroGearInventoryCard
import com.aimfirststudios.walkrpg.ui.components.HeroPaperDollSection
import com.aimfirststudios.walkrpg.ui.components.HeroStatBreakdownGrid
import com.aimfirststudios.walkrpg.ui.components.SendGiftBottomSheet
import com.aimfirststudios.walkrpg.ui.components.StatBreakdownSheet
import com.aimfirststudios.walkrpg.ui.components.parseHexColor
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.catalog.CollectionLogBonuses
import com.kinhearth.domain.catalog.EquipmentSlot
import com.kinhearth.domain.catalog.SkillCatalog
import com.kinhearth.domain.catalog.SkillType
import com.kinhearth.domain.stats.HeroStatCalculator
import com.kinhearth.domain.stats.StatBreakdown

@Composable
fun HeroScreen(
    player: Player,
    playerSkills: PlayerSkillsMap,
    playerLoadout: PlayerLoadout,
    tribeBuildings: TribeBuildingsMap,
    personalInventory: InventoryMap,
    exploredHexes: List<ExploredHex> = emptyList(),
    activeAdventureHex: ExploredHex? = null,
    activePartnerPet: Pet? = null,
    tribeMembers: List<TribeMemberProfile> = emptyList(),
    playerHomestead: PlayerHomestead? = null,
    unlockedAchievements: List<UnlockedAchievement> = emptyList(),
    collectionBonuses: CollectionLogBonuses = CollectionLogBonuses.NONE,
    skillLevelUpCounts: Map<SkillType, Int> = emptyMap(),
    isBusy: Boolean,
    onEquipItem: (String) -> Unit,
    onUnequipSlot: (EquipmentSlot) -> Unit,
    onSocketRune: (EquipmentSlot, Int, String) -> Unit = { _, _, _ -> },
    onUnsocketRune: (EquipmentSlot, Int) -> Unit = { _, _ -> },
    onUpdateCombatGambit: (CombatGambit) -> Unit = {},
    onUpdateHeroCustomization: (HeroBodyType, String) -> Unit = { _, _ -> },
    onSendGift: (String, String, Long, String) -> Unit = { _, _, _, _ -> },
    modifier: Modifier = Modifier,
) {
    var selectedSlotForSwap by remember { mutableStateOf<EquipmentSlot?>(null) }
    var selectedStatBreakdown by remember { mutableStateOf<StatBreakdown?>(null) }
    var showCustomizationSheet by remember { mutableStateOf(false) }
    var showSendGiftSheet by remember { mutableStateOf(false) }
    var gambitsExpanded by remember { mutableStateOf(false) }
    var skillsExpanded by remember { mutableStateOf(true) }

    val statSummary = remember(
        player,
        playerSkills,
        playerLoadout,
        tribeBuildings,
        playerHomestead,
        unlockedAchievements,
        activePartnerPet,
        activeAdventureHex,
        exploredHexes,
        collectionBonuses,
    ) {
        HeroStatCalculator.compute(
            player = player,
            skills = playerSkills,
            loadout = playerLoadout,
            tribeBuildings = tribeBuildings,
            playerHomestead = playerHomestead,
            unlockedAchievements = unlockedAchievements,
            activePartnerPet = activePartnerPet,
            activeBiome = activeAdventureHex?.biome,
            exploredHexes = exploredHexes,
            collectionBonuses = collectionBonuses,
        )
    }

    val accentColor = remember(player.heroAccentHex) { parseHexColor(player.heroAccentHex) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Hero Customization Header Bar
        HeroHeaderBar(
            player = player,
            accentColor = accentColor,
            hasTribemates = tribeMembers.any { it.playerId != player.id },
            isBusy = isBusy,
            onCustomizeClick = { showCustomizationSheet = true },
            onSendGiftClick = { showSendGiftSheet = true },
        )

        // 2. Classic RPG Paper Doll Pedestal & Flanking Equipment Slots
        HeroPaperDollSection(
            player = player,
            playerLoadout = playerLoadout,
            personalInventory = personalInventory,
            activePartnerPet = activePartnerPet,
            onSlotClick = { slot -> selectedSlotForSwap = slot },
        )

        // 3. Interactive Stat Breakdown Grid
        HeroStatBreakdownGrid(
            summary = statSummary,
            overdriveStepsRemaining = player.overdriveStepsRemaining,
            onSelectStat = { breakdown -> selectedStatBreakdown = breakdown },
        )

        // 4. Owned Equipment Inventory Grid
        HeroGearInventoryCard(
            personalInventory = personalInventory,
            playerLoadout = playerLoadout,
            accentColor = accentColor,
            onSelectSlot = { slot -> selectedSlotForSwap = slot },
        )

        // 5. Collapsible Combat Gambit Settings
        CollapsibleCombatGambitCard(
            savedGambit = player.combatGambit,
            expanded = gambitsExpanded,
            onToggleExpanded = { gambitsExpanded = !gambitsExpanded },
            effectiveStats = statSummary.effectiveStats,
            activePartnerPet = activePartnerPet,
            exploredHexes = exploredHexes,
            isBusy = isBusy,
            onSaveGambit = onUpdateCombatGambit,
        )

        // 5. Collapsible Usage-Based Skills Card
        CollapsibleSkillsCard(
            playerId = player.id,
            playerSkills = playerSkills,
            skillLevelUpCounts = skillLevelUpCounts,
            expanded = skillsExpanded,
            onToggleExpanded = { skillsExpanded = !skillsExpanded },
        )

        AppVersionFooter()

        Spacer(Modifier.height(12.dp))
    }

    if (showCustomizationSheet) {
        HeroCustomizationSheet(
            currentBodyType = player.heroBodyType,
            currentAccentHex = player.heroAccentHex,
            isBusy = isBusy,
            onSave = { bodyType, accentHex ->
                onUpdateHeroCustomization(bodyType, accentHex)
                showCustomizationSheet = false
            },
            onDismiss = { showCustomizationSheet = false },
        )
    }

    val swapSlot = selectedSlotForSwap
    if (swapSlot != null) {
        EquipmentSlotDrawer(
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
            personalInventory = personalInventory,
            socketedRuneIds = playerLoadout.socketedRunesIn(swapSlot).map { it.id },
            onSocketRune = { socketIdx, runeId -> onSocketRune(swapSlot, socketIdx, runeId) },
            onUnsocketRune = { socketIdx -> onUnsocketRune(swapSlot, socketIdx) },
        )
    }

    val activeBreakdown = selectedStatBreakdown
    if (activeBreakdown != null) {
        StatBreakdownSheet(
            breakdown = activeBreakdown,
            onDismiss = { selectedStatBreakdown = null },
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
private fun HeroHeaderBar(
    player: Player,
    accentColor: Color,
    hasTribemates: Boolean,
    isBusy: Boolean,
    onCustomizeClick: () -> Unit,
    onSendGiftClick: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                        .border(1.5.dp, Color.White.copy(alpha = 0.65f), CircleShape),
                )
                Column {
                    Text(
                        text = player.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = KinhearthPalette.Parchment,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            color = KinhearthPalette.MossGreenDark,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            AnimatedCounterText(
                                targetValue = player.level,
                                prefix = "Lv. ",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = KinhearthPalette.MossGreen,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        Text(
                            text = "${player.heroBodyType.displayName} Trailblazer",
                            style = MaterialTheme.typography.labelSmall,
                            color = KinhearthPalette.MutedSage,
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = onCustomizeClick,
                    enabled = !isBusy,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.7f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = "Customize",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.HearthAmber,
                    )
                }
            }
        }
    }
}

@Composable
private fun CollapsibleCombatGambitCard(
    savedGambit: CombatGambit,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    effectiveStats: com.aimfirststudios.walkrpg.domain.engine.EffectivePlayerStats,
    activePartnerPet: Pet?,
    exploredHexes: List<ExploredHex>,
    isBusy: Boolean,
    onSaveGambit: (CombatGambit) -> Unit,
) {
    val summaryText = if (savedGambit.prioritizeElementalAdvantage) {
        val rune = savedGambit.preferredRuneElement?.displayName ?: "Auto Match"
        "Elemental Focus ($rune)"
    } else {
        "Standard Strikes"
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpanded)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "⚔️ Combat Gambits",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.SunberryCoral,
                    )
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.MutedSage,
                    )
                }
                Text(
                    text = if (expanded) "Hide ▲" else "Configure ▼",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = KinhearthPalette.HearthAmber,
                )
            }

            AnimatedVisibility(visible = expanded) {
                CombatTacticsCard(
                    savedGambit = savedGambit,
                    effectiveStats = effectiveStats,
                    activePartnerPet = activePartnerPet,
                    exploredHexes = exploredHexes,
                    isBusy = isBusy,
                    onSaveGambit = onSaveGambit,
                )
            }
        }
    }
}

@Composable
private fun CollapsibleSkillsCard(
    playerId: String,
    playerSkills: PlayerSkillsMap,
    skillLevelUpCounts: Map<SkillType, Int>,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpanded),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Usage-Based Skills",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.MossGreen,
                    )
                    Text(
                        text = "Every walk, battle, craft, and treat levels skills organically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.MutedSage,
                    )
                }
                Text(
                    text = if (expanded) "Hide ▲" else "Show ▼",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = KinhearthPalette.MossGreen,
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SkillType.entries.forEach { skillType ->
                        val skill = playerSkills.skillOf(playerId, skillType)
                        val progress = SkillCatalog.progressSnapshot(skill.xp)
                        val perkReadout = SkillCatalog.passivePerkReadout(skillType, skill.level)
                        val masteryTier = SkillCatalog.masteryTier(skill.level)
                        val nextMilestone = SkillCatalog.nextMasteryMilestoneLabel(skillType, skill.level)
                        SkillProgressRow(
                            skillType = skillType,
                            level = skill.level,
                            masteryTier = masteryTier,
                            xpIntoLevel = progress.xpIntoCurrentLevel,
                            xpForNextLevel = progress.xpNeededForNextLevel,
                            progressFraction = progress.progressFraction,
                            perkReadout = "$perkReadout • $nextMilestone",
                            externalLevelUpCount = skillLevelUpCounts[skillType] ?: 0,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SkillProgressRow(
    skillType: SkillType,
    level: Int,
    masteryTier: Int,
    xpIntoLevel: Long,
    xpForNextLevel: Long,
    progressFraction: Float,
    perkReadout: String,
    externalLevelUpCount: Int,
) {
    var previousLevel by remember(skillType) { mutableIntStateOf(level) }
    var levelUpBurstCount by remember(skillType) { mutableIntStateOf(0) }
    LaunchedEffect(level) {
        if (level > previousLevel) {
            levelUpBurstCount += 1
        }
        previousLevel = level
    }
    val combinedBurstTrigger = levelUpBurstCount + externalLevelUpCount

    Surface(
        color = KinhearthPalette.CardElevated,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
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
                        text = "${skillType.icon} ${skillType.displayName} • Mastery T$masteryTier",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    AnimatedCounterText(
                        targetValue = level,
                        prefix = "Lv. ",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = KinhearthPalette.HearthAmber,
                    )
                }

                ShimmerProgressBar(
                    progress = progressFraction,
                    barColor = KinhearthPalette.MossGreen,
                    trackColor = KinhearthPalette.DeepForestBg,
                    shimmerTriggerKey = combinedBurstTrigger,
                    height = 6.dp,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = perkReadout,
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.MossGreen,
                        modifier = Modifier.weight(1f),
                    )
                    AnimatedLongCounterText(
                        targetValue = xpIntoLevel,
                        suffix = " / $xpForNextLevel XP",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.MutedSage,
                    )
                }
            }

            FloatingLevelUpPill(
                triggerKey = combinedBurstTrigger,
                text = "+1 Level",
                accentColor = KinhearthPalette.HearthAmber,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 48.dp),
            )
        }
    }
}
