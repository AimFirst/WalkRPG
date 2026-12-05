package com.aimfirststudios.walkrpg.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.domain.engine.StaminaCalculator
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.PlayerLoadout
import com.aimfirststudios.walkrpg.domain.model.PlayerSkillsMap
import com.aimfirststudios.walkrpg.domain.model.TribeBuildingsMap
import com.aimfirststudios.walkrpg.domain.model.UnlockedAchievement
import com.aimfirststudios.walkrpg.ui.animation.AnimatedCounterText
import com.aimfirststudios.walkrpg.ui.animation.TactileActionButton
import com.aimfirststudios.walkrpg.ui.animation.TactileOutlinedActionButton
import com.aimfirststudios.walkrpg.ui.components.ArenaBattleStage
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.catalog.ApexWardenDefinition
import com.kinhearth.domain.catalog.ArenaCatalog
import com.kinhearth.domain.catalog.ArenaProgressRules
import com.kinhearth.domain.catalog.BountyContractDefinition
import com.kinhearth.domain.catalog.CraftingCalculator
import com.kinhearth.domain.catalog.StaminaConsumableItem
import com.kinhearth.domain.combat.ArenaCombatResolver
import com.kinhearth.domain.combat.ArenaMode
import com.kinhearth.domain.combat.ArenaSkirmishResolution
import com.kinhearth.domain.combat.ElementalAffinityRules
import com.kinhearth.ui.sprites.SpriteStripAnimator
import kotlin.math.roundToInt
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.delay

private enum class ArenaTab(val label: String) {
    BOUNTIES("Bounty Board (${ArenaCatalog.bountyContracts.size})"),
    WARDENS("Apex Wardens"),
}

@OptIn(ExperimentalTime::class)
@Composable
fun ArenaScreen(
    player: Player,
    playerSkills: PlayerSkillsMap,
    playerLoadout: PlayerLoadout,
    tribeBuildings: TribeBuildingsMap,
    personalInventory: InventoryMap,
    exploredHexes: List<ExploredHex>,
    unlockedAchievements: List<UnlockedAchievement>,
    activePartnerPet: Pet?,
    cozyBedLevel: Int,
    bonusMaxStamina: Int = 0,
    activeSkirmish: ArenaSkirmishResolution?,
    isBusy: Boolean,
    onStartBounty: (String, Int) -> Unit,
    onStartWarden: (String) -> Unit,
    onConsumeStew: () -> Unit,
    onDismissSkirmish: () -> Unit,
    onSkirmishPlaybackFinished: (ArenaSkirmishResolution) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var activeTab by remember { mutableStateOf(ArenaTab.BOUNTIES) }
    var nowEpochMillis by remember { mutableLongStateOf(Clock.System.now().toEpochMilliseconds()) }

    LaunchedEffect(player.id, player.staminaUpdatedAtEpochMillis) {
        while (true) {
            nowEpochMillis = Clock.System.now().toEpochMilliseconds()
            delay(1_000L)
        }
    }

    val staminaSnap = StaminaCalculator.computeCurrentStamina(
        storedStamina = player.campfireStamina,
        staminaUpdatedAtEpochMillis = player.staminaUpdatedAtEpochMillis,
        nowEpochMillis = nowEpochMillis,
        cozyBedLevel = cozyBedLevel,
        stepRemainder = player.staminaStepRemainder,
        bonusMaxStamina = bonusMaxStamina,
    )
    val canAffordSkirmish = staminaSnap.currentStamina >= StaminaCalculator.SKIRMISH_STAMINA_COST
    val stewCount = personalInventory.quantityOf(StaminaConsumableItem.TrailblazersStew.id)

    val sampleCombatant = remember(
        player,
        playerSkills,
        playerLoadout,
        tribeBuildings,
        unlockedAchievements,
        activePartnerPet,
        exploredHexes,
    ) {
        ArenaCombatResolver.buildCombatantSnapshot(
            player = player,
            playerSkills = playerSkills,
            playerLoadout = playerLoadout,
            tribeBuildings = tribeBuildings,
            unlockedAchievements = unlockedAchievements,
            activePartnerPet = activePartnerPet,
            enemyElement = ArenaCatalog.bountyContracts.first().element,
            exploredHexes = exploredHexes,
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Active Skirmish Stage (when fighting or viewing post-combat breakdown)
        if (activeSkirmish != null) {
            ArenaBattleStage(
                resolution = activeSkirmish,
                canFightAgain = canAffordSkirmish,
                isBusy = isBusy,
                onFightAgain = {
                    when (activeSkirmish.mode) {
                        ArenaMode.BOUNTY -> onStartBounty(activeSkirmish.targetId, activeSkirmish.targetLevel)
                        ArenaMode.APEX_WARDEN -> onStartWarden(activeSkirmish.targetId)
                    }
                },
                onDismiss = onDismissSkirmish,
                onSkirmishPlaybackFinished = onSkirmishPlaybackFinished,
            )
            Spacer(Modifier.height(12.dp))
            return@Column
        }

        // 1. Campfire Stamina & Bounties Ready Header Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "⚔️ Bounty & Apex Warden Arena",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = KinhearthPalette.HearthAmber,
                        )
                        Text(
                            text = "Every skirmish starts at 100% HP • ${StaminaCalculator.SKIRMISH_STAMINA_COST} Stamina per fight",
                            style = MaterialTheme.typography.labelSmall,
                            color = KinhearthPalette.MutedSage,
                        )
                    }
                    Surface(
                        color = if (staminaSnap.bountiesReady > 0) KinhearthPalette.MossGreenDark else KinhearthPalette.CardElevated,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        AnimatedCounterText(
                            targetValue = staminaSnap.bountiesReady,
                            suffix = " Ready",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (staminaSnap.bountiesReady > 0) KinhearthPalette.MossGreen else KinhearthPalette.MutedSage,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    AnimatedCounterText(
                        targetValue = staminaSnap.currentStamina,
                        prefix = "🔥 Stamina: ",
                        suffix = " / ${staminaSnap.maxStamina}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.HearthAmber,
                    )
                    val regenText = staminaSnap.secondsUntilNextPoint?.let { secs ->
                        "+1 in ${CraftingCalculator.formatCountdown(secs)} • +1 / 75 steps"
                    } ?: "Full • +1 / 75 steps"
                    Text(
                        text = regenText,
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.MutedSage,
                    )
                }

                LinearProgressIndicator(
                    progress = {
                        (staminaSnap.currentStamina.toFloat() / staminaSnap.maxStamina.coerceAtLeast(1).toFloat())
                            .coerceIn(0f, 1f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = KinhearthPalette.HearthAmber,
                    trackColor = KinhearthPalette.CardElevated,
                )

                // Hero Combat Readiness Summary
                val critPct = (sampleCombatant.critChance * 100.0).roundToInt()
                val blockPct = (sampleCombatant.blockChance * 100.0).roundToInt()
                val partnerLabel = activePartnerPet?.takeIf { !it.isEgg }?.let {
                    "${it.name} (${it.speciesInfo.elements.joinToString("/") { el -> "${el.icon}${el.displayName}" }})"
                } ?: "No Hatched Partner"

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "⚔️ ${sampleCombatant.heroMight} Might ($critPct% Crit) • 🛡️ ${sampleCombatant.heroSpirit} Spirit ($blockPct% Block)",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.MossGreen,
                        modifier = Modifier.weight(1f),
                    )
                    if (stewCount > 0L && staminaSnap.currentStamina < staminaSnap.maxStamina) {
                        TactileOutlinedActionButton(
                            onClick = onConsumeStew,
                            enabled = !isBusy,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text("🍲 +50 ($stewCount)", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Text(
                    text = "🐾 Active Partner: $partnerLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = KinhearthPalette.Parchment,
                )
            }
        }

        // 2. Mode Switcher
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            ArenaTab.entries.forEachIndexed { index, tab ->
                SegmentedButton(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = ArenaTab.entries.size,
                    ),
                ) {
                    Text(tab.label)
                }
            }
        }

        when (activeTab) {
            ArenaTab.BOUNTIES -> {
                ArenaCatalog.bountyContracts.forEach { contract ->
                    BountyContractCard(
                        contract = contract,
                        maxUnlockedLevel = player.arenaProgress.maxUnlockedLevelFor(contract.contractId),
                        player = player,
                        activePartnerPet = activePartnerPet,
                        canAffordSkirmish = canAffordSkirmish,
                        isBusy = isBusy,
                        onBattle = { level -> onStartBounty(contract.contractId, level) },
                    )
                }
            }

            ArenaTab.WARDENS -> {
                ArenaCatalog.apexWardens.forEach { warden ->
                    ApexWardenCard(
                        warden = warden,
                        player = player,
                        exploredHexes = exploredHexes,
                        activePartnerPet = activePartnerPet,
                        canAffordSkirmish = canAffordSkirmish,
                        isBusy = isBusy,
                        onChallenge = { onStartWarden(warden.wardenKey) },
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BountyContractCard(
    contract: BountyContractDefinition,
    maxUnlockedLevel: Int,
    player: Player,
    activePartnerPet: Pet?,
    canAffordSkirmish: Boolean,
    isBusy: Boolean,
    onBattle: (Int) -> Unit,
) {
    var selectedLevel by remember(contract.contractId, maxUnlockedLevel) {
        mutableIntStateOf(maxUnlockedLevel)
    }
    val matchup = remember(contract.element, activePartnerPet, player.combatGambit) {
        ElementalAffinityRules.evaluateMatchup(
            enemyElement = contract.element,
            activePartnerPet = activePartnerPet,
            gambit = player.combatGambit,
        )
    }
    val enemyHp = contract.maxHpAtLevel(selectedLevel)
    val (trophy, trophyQty) = contract.trophyRewardAtLevel(selectedLevel)
    val renownQty = contract.renownRewardAtLevel(selectedLevel)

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
                    Box(contentAlignment = Alignment.Center) {
                        SpriteStripAnimator(
                            spec = contract.sprite,
                            modifier = Modifier.size(44.dp),
                            fallbackTint = KinhearthPalette.SunberryCoral,
                            fallbackBadgeText = "T${contract.tier}",
                            contentDescription = contract.monster.displayName,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${contract.monster.displayName} • Tier ${contract.tier}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.Parchment,
                    )
                    Text(
                        text = "${contract.title} • ${contract.element.icon} ${contract.element.displayName} • HP $enemyHp",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.MutedSage,
                    )
                }
            }

            // Elemental Advantage Preview Pill
            Surface(
                color = if (matchup.isAdvantageActive) KinhearthPalette.MossGreenDark else KinhearthPalette.CardElevated,
                shape = RoundedCornerShape(8.dp),
                border = if (matchup.isAdvantageActive) BorderStroke(1.dp, KinhearthPalette.MossGreen.copy(alpha = 0.6f)) else null,
            ) {
                Text(
                    text = matchup.previewPillText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (matchup.isAdvantageActive) KinhearthPalette.MossGreen else KinhearthPalette.HearthAmber,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }

            // Selectable Difficulty Levels (1..maxUnlockedLevel + next locked teaser)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (lv in 1..maxUnlockedLevel) {
                    FilterChip(
                        selected = selectedLevel == lv,
                        onClick = { selectedLevel = lv },
                        label = { Text("Lv. $lv") },
                    )
                }
                Surface(
                    color = KinhearthPalette.CardElevated,
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = "Lv. ${maxUnlockedLevel + 1} 🔒",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.MutedSage,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Drops: ${trophyQty}x ${trophy.displayName} • ${renownQty}x Renown",
                    style = MaterialTheme.typography.labelSmall,
                    color = KinhearthPalette.HearthAmber,
                    modifier = Modifier.weight(1f),
                )
                TactileActionButton(
                    onClick = { onBattle(selectedLevel) },
                    enabled = !isBusy && canAffordSkirmish,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KinhearthPalette.HearthAmber,
                        contentColor = KinhearthPalette.DeepForestBg,
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = if (canAffordSkirmish) "Battle (25 🔥)" else "Need 25 🔥",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun ApexWardenCard(
    warden: ApexWardenDefinition,
    player: Player,
    exploredHexes: List<ExploredHex>,
    activePartnerPet: Pet?,
    canAffordSkirmish: Boolean,
    isBusy: Boolean,
    onChallenge: () -> Unit,
) {
    val isUnlocked = remember(warden.tier, exploredHexes) {
        ArenaProgressRules.isWardenUnlocked(warden.tier, exploredHexes)
    }
    val bestStars = remember(warden.tier, exploredHexes) {
        ArenaProgressRules.bestMasteryStarsForTier(warden.tier, exploredHexes)
    }
    val wardenState = player.arenaProgress.stateForWarden(warden)
    val matchup = remember(warden.element, activePartnerPet, player.combatGambit) {
        ElementalAffinityRules.evaluateMatchup(
            enemyElement = warden.element,
            activePartnerPet = activePartnerPet,
            gambit = player.combatGambit,
        )
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = if (isUnlocked) BorderStroke(1.dp, KinhearthPalette.HearthAmber.copy(alpha = 0.45f)) else null,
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
                    modifier = Modifier.size(56.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        SpriteStripAnimator(
                            spec = warden.sprite,
                            modifier = Modifier.size(48.dp),
                            fallbackTint = KinhearthPalette.HearthAmber,
                            fallbackBadgeText = "T${warden.tier}",
                            contentDescription = warden.displayName,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${warden.displayName} • Lv. ${wardenState.level}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isUnlocked) KinhearthPalette.HearthAmber else KinhearthPalette.MutedSage,
                    )
                    Text(
                        text = "Tier ${warden.tier} Apex Warden • ${warden.element.icon} ${warden.element.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.Parchment,
                    )
                    Text(
                        text = warden.lore,
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.MutedSage,
                    )
                }
            }

            if (!isUnlocked) {
                Surface(
                    color = KinhearthPalette.CardElevated,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "🔒 Locked — Reach 3★ Mastery on any Tier ${warden.tier} hex to unlock (Best: $bestStars★ / 3★)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = KinhearthPalette.SunberryCoral,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                }
            } else {
                // Elemental Advantage Preview Pill
                Surface(
                    color = if (matchup.isAdvantageActive) KinhearthPalette.MossGreenDark else KinhearthPalette.CardElevated,
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = matchup.previewPillText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (matchup.isAdvantageActive) KinhearthPalette.MossGreen else KinhearthPalette.HearthAmber,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }

                // Persistent HP Bar across skirmishes
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        AnimatedCounterText(
                            targetValue = wardenState.currentHp,
                            prefix = "Persistent HP: ",
                            suffix = " / ${wardenState.maxHp}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = KinhearthPalette.SunberryCoral,
                        )
                        Text(
                            text = "Defeated ${wardenState.defeatsCount}x",
                            style = MaterialTheme.typography.labelSmall,
                            color = KinhearthPalette.MutedSage,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { wardenState.hpFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = KinhearthPalette.SunberryCoral,
                        trackColor = KinhearthPalette.CardElevated,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Warden Chest: Starlight Shards & Rare Materials",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.MossGreen,
                        modifier = Modifier.weight(1f),
                    )
                    TactileActionButton(
                        onClick = onChallenge,
                        enabled = !isBusy && canAffordSkirmish,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KinhearthPalette.HearthAmber,
                            contentColor = KinhearthPalette.DeepForestBg,
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = if (canAffordSkirmish) "Challenge (25 🔥)" else "Need 25 🔥",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
        }
    }
}
