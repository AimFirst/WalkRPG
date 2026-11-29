package com.aimfirststudios.walkrpg.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aimfirststudios.walkrpg.domain.engine.CampfireStaminaEngine
import com.aimfirststudios.walkrpg.domain.engine.HexMasteryRules
import com.aimfirststudios.walkrpg.domain.model.AutoMarchOption
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.PlayerLoadout
import com.aimfirststudios.walkrpg.domain.steps.HealthSensorState
import com.aimfirststudios.walkrpg.presentation.AdventureStripFeedback
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.catalog.CraftingCalculator
import com.kinhearth.domain.catalog.MonsterCatalog
import com.kinhearth.ui.sprites.AdventureSprites
import com.kinhearth.ui.sprites.SpriteRegistry
import com.kinhearth.ui.sprites.SpriteSpec
import com.kinhearth.ui.sprites.SpriteStripAnimator
import com.kinhearth.ui.sprites.VillagePropSprites
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.delay

enum class AdventureStripMode {
    WALKING_SYNC_ACTIVE,
    AUTO_MARCHING,
    RESTING_BY_CAMPFIRE,
}

private data class BiomeDioramaPalette(
    val skyTop: Color,
    val skyBottom: Color,
    val ridgeFar: Color,
    val ridgeNear: Color,
    val ground: Color,
    val trail: Color,
    val particle: Color,
)

@OptIn(ExperimentalTime::class)
@Composable
fun AdventureStripView(
    player: Player,
    activeHex: ExploredHex,
    activePartnerPet: Pet?,
    playerLoadout: PlayerLoadout,
    cozyBedLevel: Int,
    stewCount: Long,
    healthSensorState: HealthSensorState,
    lastStripEvent: AdventureStripFeedback?,
    isAutoSyncing: Boolean,
    isBusy: Boolean,
    onStartAutoMarch: (AutoMarchOption) -> Unit,
    onConsumeStew: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var nowEpochMillis by remember { mutableLongStateOf(Clock.System.now().toEpochMilliseconds()) }
    var showAutoMarchPicker by remember { mutableStateOf(false) }

    LaunchedEffect(player.id, player.autoMarchEndsAtEpochMillis, player.staminaUpdatedAtEpochMillis) {
        while (true) {
            nowEpochMillis = Clock.System.now().toEpochMilliseconds()
            delay(1_000L)
        }
    }

    val marchEndsAt = player.autoMarchEndsAtEpochMillis
    val remainingMarchSeconds = if (marchEndsAt != null && marchEndsAt > nowEpochMillis) {
        ((marchEndsAt - nowEpochMillis + 999L) / 1_000L).coerceAtLeast(0L)
    } else {
        0L
    }
    val isAutoMarching = remainingMarchSeconds > 0L

    val mode = when {
        isAutoMarching -> AdventureStripMode.AUTO_MARCHING
        healthSensorState == HealthSensorState.READY -> AdventureStripMode.WALKING_SYNC_ACTIVE
        else -> AdventureStripMode.RESTING_BY_CAMPFIRE
    }

    val staminaSnapshot = CampfireStaminaEngine.computeCurrentStamina(
        storedStamina = player.campfireStamina,
        staminaUpdatedAtEpochMillis = player.staminaUpdatedAtEpochMillis,
        nowEpochMillis = nowEpochMillis,
        cozyBedLevel = cozyBedLevel,
    )
    val virtualStepsPerMin = CampfireStaminaEngine.virtualStepsPerMinute(
        loadout = playerLoadout,
        activePartnerPet = activePartnerPet,
    )

    val biomePalette = activeHex.biome.dioramaPalette()
    val isMoving = mode != AdventureStripMode.RESTING_BY_CAMPFIRE

    val infiniteTransition = rememberInfiniteTransition(label = "adventureStrip")
    val scrollPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4_200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "parallaxScroll",
    )
    val encounterCycle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5_200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "encounterCycle",
    )

    // Alternate visual encounter target between resource node & biome monster across cycles
    var encounterIndex by remember { mutableIntStateOf(0) }
    var prevCycle by remember { mutableStateOf(0f) }
    LaunchedEffect(encounterCycle) {
        if (encounterCycle < prevCycle) {
            encounterIndex += 1
        }
        prevCycle = encounterCycle
    }

    val biomeMonsters = remember(activeHex.biome) { MonsterCatalog.byBiome(activeHex.biome) }
    val isMonsterEncounter = encounterIndex % 2 == 1 && biomeMonsters.isNotEmpty()
    val currentMonster = if (isMonsterEncounter) {
        biomeMonsters[(encounterIndex / 2) % biomeMonsters.size]
    } else {
        null
    }
    val encounterSpec: SpriteSpec = currentMonster?.sprite ?: AdventureSprites.resourceNodeFor(activeHex.biome)
    val encounterBadge = currentMonster?.displayName?.take(3)?.uppercase() ?: activeHex.biome.shortNodeBadge()

    // Contact window when the hero meets the approaching node/monster
    val inContactWindow = isMoving && encounterCycle in 0.56f..0.76f
    val lungePx = if (inContactWindow) {
        sin(((encounterCycle - 0.56f) / 0.20f) * PI).toFloat() * 14f
    } else {
        0f
    }
    val popupPhase = if (isMoving && encounterCycle >= 0.62f) {
        ((encounterCycle - 0.62f) / 0.34f).coerceIn(0f, 1f)
    } else {
        1f
    }

    val fallbackPopup = remember(activeHex.biome, encounterIndex, currentMonster) {
        if (currentMonster != null) {
            "-${(currentMonster.basePower * activeHex.tier) + 12} HP"
        } else {
            "+${activeHex.biome.primaryDropLabel()}"
        }
    }
    val activePopups = remember(lastStripEvent?.sequenceId, fallbackPopup, inContactWindow) {
        when {
            lastStripEvent != null && lastStripEvent.popups.isNotEmpty() -> lastStripEvent.popups.take(2)
            else -> listOf(fallbackPopup, "+15 XP")
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (isAutoMarching) KinhearthPalette.HearthAmber.copy(alpha = 0.7f) else KinhearthPalette.CardElevated,
        ),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // 1. Live Scrolling Pixel-Art Diorama (~124.dp)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(124.dp)
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(biomePalette.skyTop, biomePalette.skyBottom)
                        )
                    ),
            ) {
                val widthDp = maxWidth
                val activeScroll = if (isMoving) scrollPhase else 0.15f

                // Background Canvas strictly for parallax sky/horizon, dirt path, shadows, and ambient motes
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawAdventureBackdrop(
                        palette = biomePalette,
                        scrollFraction = activeScroll,
                        isResting = !isMoving,
                    )

                    val groundY = size.height * 0.77f
                    // Hero & Partner shadows
                    drawGroundShadow(
                        centerX = size.width * 0.24f + lungePx,
                        groundY = groundY + 12f,
                        width = 34f,
                    )
                    if (activePartnerPet != null) {
                        drawGroundShadow(
                            centerX = size.width * 0.13f + lungePx * 0.6f,
                            groundY = groundY + 11f,
                            width = 24f,
                        )
                    }
                    if (isMoving) {
                        val targetX = size.width * (1.05f - encounterCycle * 0.85f)
                        drawGroundShadow(
                            centerX = targetX,
                            groundY = groundY + 12f,
                            width = 30f,
                        )
                    } else {
                        drawGroundShadow(
                            centerX = size.width * 0.56f,
                            groundY = groundY + 12f,
                            width = 32f,
                        )
                    }
                }

                // Partner Pet sprite (walking side-by-side or resting by campfire)
                if (activePartnerPet != null) {
                    val petBob = if (isMoving) abs(sin(scrollPhase * 6f * PI)).toFloat() * -4f else 0f
                    SpriteStripAnimator(
                        spec = activePartnerPet.resolvedStripSprite(),
                        fallbackTint = KinhearthPalette.MossGreen,
                        fallbackBadgeText = activePartnerPet.speciesInfo.displayName.take(2).uppercase(),
                        contentDescription = activePartnerPet.name,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = widthDp * 0.08f, bottom = 18.dp)
                            .size(34.dp)
                            .graphicsLayer {
                                translationX = lungePx * 0.6f
                                translationY = petBob
                            },
                    )
                }

                // Hero Trailblazer sprite
                val heroSpec = if (isMoving) {
                    AdventureSprites.HeroTrailblazerWalk
                } else {
                    AdventureSprites.HeroTrailblazerIdle
                }
                val heroBob = if (isMoving) abs(sin(scrollPhase * 6f * PI + 0.7f)).toFloat() * -4f else 0f
                SpriteStripAnimator(
                    spec = heroSpec,
                    fallbackTint = KinhearthPalette.HearthAmber,
                    fallbackBadgeText = player.displayName.take(2).uppercase().ifBlank { "HP" },
                    contentDescription = player.displayName,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = widthDp * 0.19f, bottom = 18.dp)
                        .size(44.dp)
                        .graphicsLayer {
                            translationX = lungePx
                            translationY = heroBob
                        },
                )

                // Resting Campfire OR Approaching Biome Resource Node / Monster
                if (!isMoving) {
                    SpriteStripAnimator(
                        spec = VillagePropSprites.Campfire,
                        fallbackTint = KinhearthPalette.HearthAmber,
                        fallbackBadgeText = "FIRE",
                        contentDescription = "Campfire",
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = widthDp * 0.50f, bottom = 16.dp)
                            .size(42.dp),
                    )
                } else {
                    val approachFraction = (1.05f - encounterCycle * 0.85f).coerceIn(-0.15f, 1.1f)
                    val targetAlpha = if (encounterCycle > 0.78f) {
                        (1f - ((encounterCycle - 0.78f) / 0.16f)).coerceIn(0f, 1f)
                    } else {
                        1f
                    }
                    if (targetAlpha > 0.02f) {
                        SpriteStripAnimator(
                            spec = encounterSpec,
                            alpha = targetAlpha,
                            fallbackTint = if (currentMonster != null) {
                                KinhearthPalette.SunberryCoral
                            } else {
                                KinhearthPalette.MossGreen
                            },
                            fallbackBadgeText = encounterBadge,
                            contentDescription = currentMonster?.displayName ?: activeHex.biome.displayName,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .offset(x = widthDp * approachFraction)
                                .padding(bottom = 18.dp)
                                .size(40.dp),
                        )
                    }

                    // Crisp floating +Oak Wood / +XP / -42 HP popups on encounter contact
                    if (popupPhase < 0.98f) {
                        val popupAlpha = (1f - popupPhase).coerceIn(0f, 1f)
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .offset {
                                    IntOffset(
                                        x = (widthDp * 0.34f).roundToPx(),
                                        y = (-54.dp.roundToPx()) - (popupPhase * 26.dp.roundToPx()).roundToInt(),
                                    )
                                }
                                .graphicsLayer { alpha = popupAlpha },
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            activePopups.forEachIndexed { idx, label ->
                                val pillColor = when {
                                    label.startsWith("-") -> KinhearthPalette.ErrorCrimson
                                    idx == 0 -> KinhearthPalette.MossGreen
                                    else -> KinhearthPalette.HearthAmber
                                }
                                Surface(
                                    color = KinhearthPalette.DeepForestBg.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(6.dp),
                                ) {
                                    Text(
                                        text = label,
                                        color = pillColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Top-left Biome & Mastery Pill
                val stars = activeHex.effectiveMasteryStars
                val starsLabel = if (stars > 0) " • ${HexMasteryRules.starBadgeText(stars)}" else ""
                Surface(
                    color = KinhearthPalette.DeepForestBg.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                ) {
                    Text(
                        text = "${activeHex.displayTitle}$starsLabel",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.Parchment,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }

                // Top-right Adventure Mode Pill
                val (statusLabel, statusBg, statusFg) = when (mode) {
                    AdventureStripMode.AUTO_MARCHING -> Triple(
                        "Auto-Marching (${CraftingCalculator.formatCountdown(remainingMarchSeconds)} left)",
                        KinhearthPalette.HearthAmberDark.copy(alpha = 0.92f),
                        KinhearthPalette.HearthAmber,
                    )
                    AdventureStripMode.WALKING_SYNC_ACTIVE -> Triple(
                        if (isAutoSyncing) "Syncing Steps..." else "Walking Sync Active",
                        KinhearthPalette.MossGreenDark.copy(alpha = 0.92f),
                        KinhearthPalette.MossGreen,
                    )
                    AdventureStripMode.RESTING_BY_CAMPFIRE -> Triple(
                        if (isAutoSyncing) "Syncing..." else "Resting by Campfire",
                        KinhearthPalette.DeepForestBg.copy(alpha = 0.84f),
                        KinhearthPalette.MutedSage,
                    )
                }
                Surface(
                    color = statusBg,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            // 2. Campfire Stamina Bar & Couch Auto-March Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "🔥 Campfire Stamina: ${staminaSnapshot.currentStamina} / ${staminaSnapshot.maxStamina}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.HearthAmber,
                    )
                    val regenHint = staminaSnapshot.secondsUntilNextPoint?.let { secs ->
                        "+1 in ${CraftingCalculator.formatCountdown(secs)}"
                    } ?: "Full (Bed Lv.$cozyBedLevel)"
                    Text(
                        text = regenHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.MutedSage,
                    )
                }

                LinearProgressIndicator(
                    progress = {
                        (staminaSnapshot.currentStamina.toFloat() / staminaSnapshot.maxStamina.coerceAtLeast(1).toFloat())
                            .coerceIn(0f, 1f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = KinhearthPalette.HearthAmber,
                    trackColor = KinhearthPalette.CardElevated,
                )

                if (isAutoMarching) {
                    Surface(
                        color = KinhearthPalette.HearthAmberDark.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "🥾 Marching ~$virtualStepsPerMin steps/min • Gathering, Combat, Boss Dmg & Mastery",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = KinhearthPalette.Parchment,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = { showAutoMarchPicker = !showAutoMarchPicker },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = KinhearthPalette.HearthAmber,
                                contentColor = KinhearthPalette.DeepForestBg,
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = if (showAutoMarchPicker) "Hide Auto-March" else "Start Auto-March",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }

                        if (stewCount > 0L) {
                            OutlinedButton(
                                onClick = onConsumeStew,
                                enabled = !isBusy && staminaSnapshot.currentStamina < staminaSnapshot.maxStamina,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = "🍲 Stew +50 ($stewCount)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = KinhearthPalette.MossGreen,
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = showAutoMarchPicker) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AutoMarchOption.entries.forEach { option ->
                                val canAfford = staminaSnapshot.currentStamina >= option.staminaCost
                                val estSteps = virtualStepsPerMin * option.durationMinutes
                                OutlinedButton(
                                    onClick = {
                                        showAutoMarchPicker = false
                                        onStartAutoMarch(option)
                                    },
                                    enabled = !isBusy && canAfford,
                                    border = BorderStroke(
                                        1.dp,
                                        if (canAfford) KinhearthPalette.HearthAmber else KinhearthPalette.CardElevated,
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "${option.durationMinutes}m (${option.staminaCost} Stam)",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (canAfford) KinhearthPalette.HearthAmber else KinhearthPalette.MutedSage,
                                        )
                                        Text(
                                            text = "~$estSteps virtual steps",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = KinhearthPalette.MutedSage,
                                        )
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

private fun Pet.resolvedStripSprite(): SpriteSpec {
    if (SpriteRegistry.hasAsset(sprite.resourceKey)) return sprite
    if ((stage == PetStage.TEEN || stage == PetStage.ADULT) &&
        SpriteRegistry.hasAsset(speciesInfo.sprite.resourceKey)
    ) {
        return speciesInfo.sprite
    }
    return sprite
}

private fun HexBiome.shortNodeBadge(): String = when (this) {
    HexBiome.CITADEL -> "FIRE"
    HexBiome.WHISPERING_WOODS -> "WOOD"
    HexBiome.MOSSY_QUARRY -> "ORE"
    HexBiome.MISTY_BOG -> "HERB"
    HexBiome.CRYSTAL_CAVERN -> "GEM"
    HexBiome.FROSTPEAK_RIDGE -> "PINE"
}

private fun HexBiome.primaryDropLabel(): String = when (this) {
    HexBiome.CITADEL -> "Warmth"
    HexBiome.WHISPERING_WOODS -> "Oak Wood"
    HexBiome.MOSSY_QUARRY -> "River Stone"
    HexBiome.MISTY_BOG -> "Sunberry"
    HexBiome.CRYSTAL_CAVERN -> "River Stone"
    HexBiome.FROSTPEAK_RIDGE -> "Oak Wood"
}

private fun HexBiome.dioramaPalette(): BiomeDioramaPalette = when (this) {
    HexBiome.CITADEL -> BiomeDioramaPalette(
        skyTop = Color(0xFF1D2C24),
        skyBottom = Color(0xFF33442F),
        ridgeFar = Color(0xFF21372A),
        ridgeNear = Color(0xFF182A20),
        ground = Color(0xFF1A2D21),
        trail = Color(0xFF5D462C),
        particle = KinhearthPalette.HearthAmber,
    )
    HexBiome.WHISPERING_WOODS -> BiomeDioramaPalette(
        skyTop = Color(0xFF143124),
        skyBottom = Color(0xFF28573B),
        ridgeFar = Color(0xFF1D4630),
        ridgeNear = Color(0xFF143422),
        ground = Color(0xFF173623),
        trail = Color(0xFF59432B),
        particle = Color(0xFFA7E89E),
    )
    HexBiome.MOSSY_QUARRY -> BiomeDioramaPalette(
        skyTop = Color(0xFF1B2B36),
        skyBottom = Color(0xFF354B58),
        ridgeFar = Color(0xFF2B3D47),
        ridgeNear = Color(0xFF1F2D36),
        ground = Color(0xFF223038),
        trail = Color(0xFF5A656B),
        particle = Color(0xFF9AC5D8),
    )
    HexBiome.MISTY_BOG -> BiomeDioramaPalette(
        skyTop = Color(0xFF182924),
        skyBottom = Color(0xFF2D4A3F),
        ridgeFar = Color(0xFF203A31),
        ridgeNear = Color(0xFF162A24),
        ground = Color(0xFF1A2E26),
        trail = Color(0xFF4F4634),
        particle = Color(0xFF8BE0B5),
    )
    HexBiome.CRYSTAL_CAVERN -> BiomeDioramaPalette(
        skyTop = Color(0xFF1F1638),
        skyBottom = Color(0xFF3A2761),
        ridgeFar = Color(0xFF2C1D4B),
        ridgeNear = Color(0xFF201438),
        ground = Color(0xFF1E1633),
        trail = Color(0xFF4B3D6B),
        particle = Color(0xFFD5ADFF),
    )
    HexBiome.FROSTPEAK_RIDGE -> BiomeDioramaPalette(
        skyTop = Color(0xFF162B3D),
        skyBottom = Color(0xFF2C506E),
        ridgeFar = Color(0xFF22415B),
        ridgeNear = Color(0xFF183146),
        ground = Color(0xFF1A3347),
        trail = Color(0xFF5C7587),
        particle = Color(0xFFD4F4FF),
    )
}

private fun DrawScope.drawAdventureBackdrop(
    palette: BiomeDioramaPalette,
    scrollFraction: Float,
    isResting: Boolean,
) {
    val horizonY = size.height * 0.62f

    // Parallax far mountain/canopy silhouette
    val farShift = -((scrollFraction * size.width * 0.45f) % (size.width * 0.5f))
    val farPath = Path().apply {
        moveTo(0f, horizonY)
        var x = farShift - size.width * 0.5f
        val step = size.width * 0.25f
        var toggle = true
        while (x < size.width + step) {
            val peakY = if (toggle) horizonY - size.height * 0.22f else horizonY - size.height * 0.10f
            lineTo(x + step * 0.5f, peakY)
            lineTo(x + step, horizonY)
            x += step
            toggle = !toggle
        }
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(farPath, color = palette.ridgeFar)

    // Near ridge silhouette
    val nearShift = -((scrollFraction * size.width * 0.85f) % (size.width * 0.4f))
    val nearPath = Path().apply {
        moveTo(0f, horizonY + 8f)
        var x = nearShift - size.width * 0.4f
        val step = size.width * 0.20f
        var toggle = false
        while (x < size.width + step) {
            val peakY = if (toggle) horizonY - size.height * 0.13f else horizonY - size.height * 0.04f
            lineTo(x + step * 0.5f, peakY)
            lineTo(x + step, horizonY + 8f)
            x += step
            toggle = !toggle
        }
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(nearPath, color = palette.ridgeNear)

    // Ground strip
    drawRect(
        color = palette.ground,
        topLeft = Offset(0f, horizonY),
        size = Size(size.width, size.height - horizonY),
    )

    // Dirt trail
    val trailTop = size.height * 0.72f
    val trailHeight = size.height * 0.18f
    drawRect(
        color = palette.trail,
        topLeft = Offset(0f, trailTop),
        size = Size(size.width, trailHeight),
    )

    // Scrolling stepping stones along the trail
    val stoneSpacing = 44f
    val stoneShift = (scrollFraction * size.width * 1.4f) % stoneSpacing
    var sx = -stoneShift
    var idx = 0
    while (sx < size.width + stoneSpacing) {
        val stoneW = if (idx % 2 == 0) 14f else 10f
        val stoneY = trailTop + if (idx % 2 == 0) trailHeight * 0.34f else trailHeight * 0.58f
        drawRect(
            color = Color.Black.copy(alpha = 0.16f),
            topLeft = Offset(sx, stoneY),
            size = Size(stoneW, 4f),
        )
        sx += stoneSpacing
        idx += 1
    }

    // Ambient biome fireflies / embers / snow motes
    val moteCount = if (isResting) 5 else 7
    for (i in 0 until moteCount) {
        val baseX = ((size.width * ((i + 0.5f) / moteCount)) - scrollFraction * 36f + size.width) % size.width
        val waveY = size.height * (0.22f + 0.32f * ((i % 3) / 2f)) +
            sin(scrollFraction * 2f * PI.toFloat() + i * 1.1f) * 6f
        drawCircle(
            color = palette.particle.copy(alpha = if (isResting) 0.55f else 0.42f),
            radius = if (i % 2 == 0) 2.5f else 1.8f,
            center = Offset(baseX, waveY),
        )
    }
}

private fun DrawScope.drawGroundShadow(
    centerX: Float,
    groundY: Float,
    width: Float,
) {
    drawOval(
        color = Color.Black.copy(alpha = 0.28f),
        topLeft = Offset(centerX - width * 0.5f, groundY),
        size = Size(width, 7f),
    )
}
