package com.aimfirststudios.walkrpg.ui.animation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.domain.model.ItemDisplayResolver
import com.aimfirststudios.walkrpg.domain.model.LootStack
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.catalog.DailyChallengeCatalog
import com.kinhearth.ui.sprites.SpriteSpec
import com.kinhearth.ui.sprites.SpriteStripAnimator
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Reusable celebration modal overlay (`1.2-1.6s` choreography settle, tap anywhere to dismiss immediately).
 */
@Composable
fun MilestoneCelebrationOverlay(
    event: MilestoneCelebrationEvent?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = event != null,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(150)),
        modifier = modifier,
    ) {
        val active = event ?: return@AnimatedVisibility
        val haptics = rememberPlatformHaptics()

        val cardScale = remember(active.eventId) { Animatable(0.88f) }
        val spriteScale = remember(active.eventId) { Animatable(0.85f) }
        val wobbleDeg = remember(active.eventId) { Animatable(0f) }
        val flashAlpha = remember(active.eventId) { Animatable(0f) }
        val burstProgress = remember(active.eventId) { Animatable(0f) }
        var showTransformedSprite by remember(active.eventId) { mutableStateOf(false) }
        var burstTriggerKey by remember(active.eventId) { mutableIntStateOf(0) }
        var revealedPillsCount by remember(active.eventId) { mutableIntStateOf(0) }

        val totalRewardPills = when (active) {
            is MilestoneCelebrationEvent.ApexWardenDefeated -> active.rewards.size
            is MilestoneCelebrationEvent.DailySupplyChestOpened ->
                active.rewards.size + if (active.scoutingPoints > 0L) 1 else 0
            is MilestoneCelebrationEvent.HeroLevelUp -> active.statHighlights.size
            is MilestoneCelebrationEvent.PetHatchedOrEvolved ->
                if (active.unlockedTraitName != null) 1 else 0
            is MilestoneCelebrationEvent.TribeVillageLevelUp -> 1
        }

        LaunchedEffect(active.eventId) {
            cardScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }

        LaunchedEffect(active.eventId) {
            when (active) {
                is MilestoneCelebrationEvent.DailySupplyChestOpened,
                is MilestoneCelebrationEvent.ApexWardenDefeated -> {
                    val beats = if (active is MilestoneCelebrationEvent.ApexWardenDefeated) 7f else 6f
                    val targets = listOf(beats, -beats, beats, -beats, beats, -beats * 0.5f, 0f)
                    for (deg in targets) {
                        wobbleDeg.animateTo(deg, tween(70, easing = FastOutSlowInEasing))
                    }
                    haptics.tick()
                    showTransformedSprite = true
                    burstTriggerKey += 1
                    launch {
                        flashAlpha.snapTo(0.85f)
                        flashAlpha.animateTo(0f, tween(340))
                    }
                    launch {
                        burstProgress.snapTo(0f)
                        burstProgress.animateTo(1f, tween(850, easing = FastOutSlowInEasing))
                    }
                    spriteScale.snapTo(0.6f)
                    spriteScale.animateTo(1.12f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
                    spriteScale.animateTo(1.0f, tween(180))
                }

                is MilestoneCelebrationEvent.PetHatchedOrEvolved -> {
                    val angles = listOf(-6f, 6f, -8f, 8f, -5f, 0f)
                    for (deg in angles) {
                        wobbleDeg.animateTo(deg, tween(65, easing = FastOutSlowInEasing))
                    }
                    haptics.tick()
                    launch {
                        flashAlpha.snapTo(0.9f)
                        flashAlpha.animateTo(0f, tween(380))
                    }
                    showTransformedSprite = true
                    burstTriggerKey += 1
                    launch {
                        burstProgress.snapTo(0f)
                        burstProgress.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
                    }
                    spriteScale.snapTo(0.5f)
                    spriteScale.animateTo(1.08f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow))
                    spriteScale.animateTo(1.0f, tween(180))
                }

                is MilestoneCelebrationEvent.HeroLevelUp,
                is MilestoneCelebrationEvent.TribeVillageLevelUp -> {
                    haptics.tick()
                    showTransformedSprite = true
                    burstTriggerKey += 1
                    launch {
                        flashAlpha.snapTo(0.55f)
                        flashAlpha.animateTo(0f, tween(320))
                    }
                    launch {
                        burstProgress.snapTo(0f)
                        burstProgress.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
                    }
                    spriteScale.snapTo(0.6f)
                    spriteScale.animateTo(1.06f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
                    spriteScale.animateTo(1.0f, tween(180))
                }
            }

            // Stagger reward/stat pills (90ms each) within the 1.2-1.6s settle window
            for (i in 1..totalRewardPills) {
                delay(90L)
                revealedPillsCount = i
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.76f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = KinhearthPalette.CardPine),
                border = BorderStroke(1.8.dp, active.palette.primary.copy(alpha = 0.85f)),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 400.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = cardScale.value
                        scaleY = cardScale.value
                    },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CelebrationHeader(event = active)

                    // Centerpiece Sprite + Radial Burst + Elemental Particles + Flash
                    Box(
                        modifier = Modifier
                            .size(164.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        RadialBurstCanvas(
                            progress = burstProgress.value,
                            palette = active.palette,
                        )
                        if (burstTriggerKey > 0) {
                            ParticleBurstEffect(
                                triggerKey = "${active.eventId}-$burstTriggerKey",
                                palette = active.palette,
                            )
                        }

                        val displaySprite = resolveDisplaySprite(active, showTransformedSprite)
                        Surface(
                            color = KinhearthPalette.CardElevated.copy(alpha = 0.88f),
                            shape = CircleShape,
                            border = BorderStroke(2.dp, active.palette.primary.copy(alpha = 0.75f)),
                            modifier = Modifier
                                .size(116.dp)
                                .graphicsLayer {
                                    rotationZ = wobbleDeg.value
                                    scaleX = spriteScale.value
                                    scaleY = spriteScale.value
                                },
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(
                                                active.palette.glow.copy(alpha = 0.25f),
                                                Color.Transparent,
                                            )
                                        )
                                    ),
                            ) {
                                SpriteStripAnimator(
                                    spec = displaySprite,
                                    fallbackTint = active.palette.primary,
                                    contentDescription = "Celebration visual",
                                    modifier = Modifier.size(80.dp),
                                )
                            }
                        }

                        if (flashAlpha.value > 0.01f) {
                            Box(
                                modifier = Modifier
                                    .size(124.dp)
                                    .clip(CircleShape)
                                    .background(active.palette.highlight.copy(alpha = flashAlpha.value)),
                            )
                        }
                    }

                    CelebrationBody(
                        event = active,
                        revealedPillsCount = revealedPillsCount,
                    )

                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Tap anywhere to continue",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.MutedSage,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

private fun resolveDisplaySprite(
    event: MilestoneCelebrationEvent,
    showTransformed: Boolean,
): SpriteSpec = when (event) {
    is MilestoneCelebrationEvent.ApexWardenDefeated -> DailyChallengeCatalog.supplyChestSprite
    is MilestoneCelebrationEvent.DailySupplyChestOpened -> DailyChallengeCatalog.supplyChestSprite
    is MilestoneCelebrationEvent.PetHatchedOrEvolved ->
        if (showTransformed) event.toSprite else event.fromSprite
    is MilestoneCelebrationEvent.HeroLevelUp -> event.heroSprite
    is MilestoneCelebrationEvent.TribeVillageLevelUp -> event.buildingSprite
}

@Composable
private fun CelebrationHeader(event: MilestoneCelebrationEvent) {
    val (eyebrow, title, subtitle) = when (event) {
        is MilestoneCelebrationEvent.ApexWardenDefeated -> Triple(
            "WARDEN CHEST UNLOCKED",
            "${event.wardenName} Felled!",
            "Lv. ${event.defeatedLevel} Defeated • Respawned at Lv. ${event.nextRespawnLevel}",
        )
        is MilestoneCelebrationEvent.DailySupplyChestOpened -> Triple(
            "DAILY CHALLENGES COMPLETE",
            "Daily Supply Chest!",
            "All 3 daily trails conquered",
        )
        is MilestoneCelebrationEvent.PetHatchedOrEvolved -> {
            val hatched = event.fromStage == PetStage.EGG
            Triple(
                if (hatched) "MYSTERY EGG HATCHED" else "COMPANION EVOLUTION",
                if (hatched) "${event.petName} Hatched!" else "${event.petName} Evolved!",
                "${event.speciesDisplayName} • Lv. ${event.level} ${event.toStage.displayName}",
            )
        }
        is MilestoneCelebrationEvent.HeroLevelUp -> Triple(
            "HERO LEVEL UP",
            "${event.heroName} Reached Lv. ${event.newLevel}!",
            if (event.levelsGained > 1) "+${event.levelsGained} Levels Gained" else "Stronger on every trail",
        )
        is MilestoneCelebrationEvent.TribeVillageLevelUp -> Triple(
            "VILLAGE MILESTONE",
            "${event.tribeName} Village Lv. ${event.newVillageLevel}!",
            "${event.upgradedBuildingName} upgraded to Lv. ${event.buildingNewLevel}",
        )
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Surface(
            color = event.palette.primary.copy(alpha = 0.18f),
            shape = RoundedCornerShape(10.dp),
        ) {
            Text(
                text = eyebrow,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = event.palette.highlight,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = KinhearthPalette.Parchment,
            textAlign = TextAlign.Center,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelMedium,
            color = event.palette.primary,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CelebrationBody(
    event: MilestoneCelebrationEvent,
    revealedPillsCount: Int,
) {
    when (event) {
        is MilestoneCelebrationEvent.ApexWardenDefeated -> {
            if (event.xpGained > 0L) {
                Text(
                    text = "+${event.xpGained} Hero XP",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = KinhearthPalette.MossGreen,
                )
            }
            StaggeredLootRow(stacks = event.rewards, revealedCount = revealedPillsCount, accent = event.palette.primary)
        }

        is MilestoneCelebrationEvent.DailySupplyChestOpened -> {
            val allPills = buildList {
                addAll(event.rewards)
                if (event.scoutingPoints > 0L) {
                    val info = ItemDisplayResolver.resolve("scouting_points")
                    add(
                        LootStack(
                            itemKey = "scouting_points",
                            displayName = info.displayName,
                            quantity = event.scoutingPoints.toInt(),
                            spriteKey = info.sprite?.resourceKey ?: "item_scouting_points",
                        )
                    )
                }
            }
            StaggeredLootRow(stacks = allPills, revealedCount = revealedPillsCount, accent = event.palette.primary)
        }

        is MilestoneCelebrationEvent.PetHatchedOrEvolved -> {
            val trait = event.unlockedTraitName
            if (trait != null && revealedPillsCount >= 1) {
                PopRevealBox {
                    HighlightPill(
                        text = "★ Unlocked Trait: $trait",
                        accent = event.palette.primary,
                    )
                }
            }
        }

        is MilestoneCelebrationEvent.HeroLevelUp -> {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                event.statHighlights.forEachIndexed { index, label ->
                    if (index < revealedPillsCount) {
                        PopRevealBox {
                            HighlightPill(text = label, accent = event.palette.primary)
                        }
                    }
                }
            }
        }

        is MilestoneCelebrationEvent.TribeVillageLevelUp -> {
            if (revealedPillsCount >= 1) {
                PopRevealBox {
                    HighlightPill(
                        text = event.perkSummary,
                        accent = event.palette.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun PopRevealBox(content: @Composable () -> Unit) {
    val popScale = remember { Animatable(0.72f) }
    val popAlpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { popAlpha.animateTo(1f, tween(140)) }
        popScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium,
            ),
        )
    }
    Box(
        modifier = Modifier.graphicsLayer {
            scaleX = popScale.value
            scaleY = popScale.value
            alpha = popAlpha.value
        },
    ) {
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StaggeredLootRow(
    stacks: List<LootStack>,
    revealedCount: Int,
    accent: Color,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        stacks.forEachIndexed { index, stack ->
            if (index < revealedCount) {
                val info = ItemDisplayResolver.resolve(stack.itemKey)
                PopRevealBox {
                    Surface(
                        color = KinhearthPalette.CardElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            info.sprite?.let { sprite ->
                                SpriteStripAnimator(
                                    spec = sprite,
                                    fallbackTint = accent,
                                    fallbackBadgeText = info.icon,
                                    contentDescription = stack.displayName,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Text(
                                text = "+${stack.quantity} ${stack.displayName}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HighlightPill(
    text: String,
    accent: Color,
) {
    Surface(
        color = KinhearthPalette.CardElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = accent,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}
