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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aimfirststudios.walkrpg.domain.engine.CampfireStaminaEngine
import com.aimfirststudios.walkrpg.domain.engine.HexMasteryRules
import com.aimfirststudios.walkrpg.domain.model.AutoMarchOption
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.ItemDisplayResolver
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.PlayerLoadout
import com.aimfirststudios.walkrpg.domain.steps.HealthSensorState
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.adventure.AdventureEncounter
import com.kinhearth.domain.adventure.EncounterKind
import com.kinhearth.domain.catalog.CraftingCalculator
import com.kinhearth.domain.catalog.EnemyCatalog
import com.kinhearth.domain.catalog.ResourceNodeCatalog
import com.kinhearth.domain.catalog.SkillType
import com.kinhearth.ui.sprites.AdventureSprites
import com.kinhearth.ui.sprites.HeroAnimationState
import com.kinhearth.ui.sprites.SpriteSpec
import com.kinhearth.ui.sprites.VillagePropSprites
import com.kinhearth.ui.sprites.drawSpriteFrame
import com.kinhearth.ui.sprites.rememberSpriteBitmaps
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.delay

enum class AdventureStripMode {
    PLAYING_ENCOUNTER,
    AUTO_MARCHING,
    SYNCING_STEPS,
    RESTING_BY_CAMPFIRE,
}

internal enum class EncounterPopupStyle {
    DAMAGE,
    LOOT,
    XP,
}

internal data class EncounterPopupLine(
    val text: String,
    val style: EncounterPopupStyle,
)

internal fun buildEncounterPopups(encounter: AdventureEncounter): List<EncounterPopupLine> = buildList {
    if (encounter.kind == EncounterKind.COMBAT && encounter.damageDealt > 0) {
        add(
            EncounterPopupLine(
                text = "-${encounter.damageDealt} HP",
                style = EncounterPopupStyle.DAMAGE,
            )
        )
    }
    val lootKey = encounter.lootItemKey
    if (lootKey != null && encounter.lootQuantity > 0) {
        val itemName = ItemDisplayResolver.resolve(lootKey).displayName
        add(
            EncounterPopupLine(
                text = "+${encounter.lootQuantity} $itemName",
                style = EncounterPopupStyle.LOOT,
            )
        )
    }
    if (encounter.xpGained > 0) {
        val skillName = SkillType.fromDbKey(encounter.skillKey)?.displayName ?: encounter.skillKey
        add(
            EncounterPopupLine(
                text = "+${encounter.xpGained} XP • $skillName",
                style = EncounterPopupStyle.XP,
            )
        )
    }
}

internal fun resolveEncounterSpriteSpec(encounter: AdventureEncounter): SpriteSpec =
    when (encounter.kind) {
        EncounterKind.HARVEST -> ResourceNodeCatalog.bySpriteKey(encounter.targetSpriteKey)?.sprite
            ?: SpriteSpec(
                resourceKey = encounter.targetSpriteKey,
                frameCount = 2,
                frameWidthPx = 32,
                frameHeightPx = 32,
                fps = 2,
            )
        EncounterKind.COMBAT -> EnemyCatalog.bySpriteKey(encounter.targetSpriteKey)?.sprite
            ?: SpriteSpec(
                resourceKey = encounter.targetSpriteKey,
                frameCount = 4,
                frameWidthPx = 32,
                frameHeightPx = 32,
                fps = 6,
            )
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

private const val ENCOUNTER_PLAYBACK_MILLIS = 3_000L
private const val HERO_ACT_START_FRACTION = 0.48f
private const val HERO_ACT_END_FRACTION = 0.70f
private const val HERO_ACT_DURATION_FRACTION = HERO_ACT_END_FRACTION - HERO_ACT_START_FRACTION
private const val IMPACT_FRACTION = 0.57f
private const val FADE_OUT_START_FRACTION = 0.78f
private const val FADE_OUT_END_FRACTION = 0.96f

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
    encounterQueue: List<AdventureEncounter>,
    isAutoSyncing: Boolean,
    isBusy: Boolean,
    onEncounterConsumed: (String) -> Unit,
    onStartAutoMarch: (AutoMarchOption) -> Unit,
    onConsumeStew: () -> Unit,
    strideRemainderSteps: Int = 0,
    pendingDebugSteps: Long = 0L,
    stepsPerAction: Int = 50,
    bootsStepsReduction: Int = 0,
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

    var elapsedSeconds by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val startNanos = withFrameNanos { it }
        while (true) {
            withFrameNanos { nowNanos ->
                elapsedSeconds = ((nowNanos - startNanos) / 1_000_000_000.0).toFloat()
            }
        }
    }

    val marchEndsAt = player.autoMarchEndsAtEpochMillis
    val remainingMarchSeconds = if (marchEndsAt != null && marchEndsAt > nowEpochMillis) {
        ((marchEndsAt - nowEpochMillis + 999L) / 1_000L).coerceAtLeast(0L)
    } else {
        0L
    }
    val isAutoMarching = remainingMarchSeconds > 0L

    val currentEncounter = encounterQueue.firstOrNull()
    val isPlayingEncounter = currentEncounter != null

    val mode = when {
        isPlayingEncounter -> AdventureStripMode.PLAYING_ENCOUNTER
        isAutoMarching -> AdventureStripMode.AUTO_MARCHING
        isAutoSyncing -> AdventureStripMode.SYNCING_STEPS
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
    val isTravelling = mode != AdventureStripMode.RESTING_BY_CAMPFIRE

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

    // Event-driven playback clock keyed by the head encounter ID in the FIFO queue
    var playbackProgress by remember(currentEncounter?.id) { mutableFloatStateOf(0f) }
    val latestOnEncounterConsumed by rememberUpdatedState(onEncounterConsumed)
    LaunchedEffect(currentEncounter?.id) {
        val encounter = currentEncounter ?: return@LaunchedEffect
        playbackProgress = 0f
        val startNanos = withFrameNanos { it }
        val durationNanos = ENCOUNTER_PLAYBACK_MILLIS * 1_000_000L
        while (true) {
            val fraction = withFrameNanos { nowNanos ->
                ((nowNanos - startNanos).toDouble() / durationNanos.toDouble()).toFloat().coerceIn(0f, 1f)
            }
            playbackProgress = fraction
            if (fraction >= 1f) break
        }
        latestOnEncounterConsumed(encounter.id)
    }

    val currentEncounterSpec = remember(currentEncounter?.id, currentEncounter?.targetSpriteKey, currentEncounter?.kind) {
        currentEncounter?.let(::resolveEncounterSpriteSpec)
    }
    val heroSpriteSet = remember(player.heroBodyType) {
        AdventureSprites.heroFor(player.heroBodyType)
    }
    val heroAccentColor = remember(player.heroAccentHex) {
        parseHexColor(player.heroAccentHex)
    }
    val partnerSpec = activePartnerPet?.resolvedStripSprite()
    val sceneSpecs = remember(heroSpriteSet, partnerSpec, currentEncounterSpec) {
        buildList {
            add(heroSpriteSet.idle)
            add(heroSpriteSet.walk)
            add(heroSpriteSet.act)
            add(VillagePropSprites.Campfire)
            partnerSpec?.let { add(it) }
            ResourceNodeCatalog.all.forEach { add(it.sprite) }
            EnemyCatalog.monsters.forEach { add(it.sprite) }
            currentEncounterSpec?.let { add(it) }
        }
    }
    val sceneBitmaps = rememberSpriteBitmaps(sceneSpecs)

    val isActing = isPlayingEncounter && playbackProgress in HERO_ACT_START_FRACTION..HERO_ACT_END_FRACTION
    val heroState = when {
        !isTravelling -> HeroAnimationState.IDLE
        isActing -> HeroAnimationState.ACT
        else -> HeroAnimationState.WALK
    }
    val heroSpec = heroSpriteSet.spriteFor(heroState)

    val popupPhase = if (isPlayingEncounter && playbackProgress >= IMPACT_FRACTION) {
        ((playbackProgress - IMPACT_FRACTION) / (0.98f - IMPACT_FRACTION)).coerceIn(0f, 1f)
    } else {
        1f
    }

    val activePopups = remember(currentEncounter) {
        currentEncounter?.let(::buildEncounterPopups).orEmpty()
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
                val activeScroll = if (isTravelling) scrollPhase else 0.15f

                // Diorama Canvas: parallax sky/horizon, dirt path, shadows, motes, and nearest-neighbor sprite strips
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawAdventureBackdrop(
                        palette = biomePalette,
                        scrollFraction = activeScroll,
                        isResting = !isTravelling,
                    )

                    val groundLineY = size.height * 0.84f
                    val lungePx = if (isActing) {
                        val actProgress = ((playbackProgress - HERO_ACT_START_FRACTION) / HERO_ACT_DURATION_FRACTION)
                            .coerceIn(0f, 1f)
                        sin(actProgress * PI).toFloat() * 6.dp.toPx()
                    } else {
                        0f
                    }

                    // Partner Pet (left of hero, grounded on trail)
                    if (partnerSpec != null) {
                        val petCenterX = size.width * 0.13f + lungePx * 0.5f
                        val petSizePx = 34.dp.toPx().roundToInt().coerceAtLeast(1)
                        val petBobPx = if (isTravelling) {
                            abs(sin(scrollPhase * 6f * PI)).toFloat() * 3.dp.toPx()
                        } else {
                            0f
                        }
                        drawGroundShadow(
                            centerX = petCenterX,
                            groundY = groundLineY - 3f,
                            width = 24f,
                        )
                        drawSpriteFrame(
                            spec = partnerSpec,
                            imageBitmap = sceneBitmaps[partnerSpec.resourceKey],
                            frameIndex = partnerSpec.frameIndexAt(elapsedSeconds),
                            dstOffset = IntOffset(
                                x = (petCenterX - petSizePx * 0.5f).roundToInt(),
                                y = (groundLineY - petSizePx - petBobPx).roundToInt(),
                            ),
                            dstSize = IntSize(petSizePx, petSizePx),
                            fallbackTint = KinhearthPalette.MossGreen,
                        )
                    }

                    // Player Hero Trailblazer (idle / walk / act swing)
                    val heroCenterX = size.width * 0.25f + lungePx
                    val heroSizePx = 44.dp.toPx().roundToInt().coerceAtLeast(1)
                    val heroBobPx = if (heroState == HeroAnimationState.WALK) {
                        abs(sin(scrollPhase * 6f * PI + 0.7f)).toFloat() * 2.5.dp.toPx()
                    } else {
                        0f
                    }
                    val heroFrame = if (heroState == HeroAnimationState.ACT) {
                        val p = ((playbackProgress - HERO_ACT_START_FRACTION) / HERO_ACT_DURATION_FRACTION)
                            .coerceIn(0f, 0.999f)
                        (p * heroSpec.frameCount).toInt()
                    } else {
                        heroSpec.frameIndexAt(elapsedSeconds)
                    }
                    drawGroundShadow(
                        centerX = heroCenterX,
                        groundY = groundLineY - 3f,
                        width = 34f,
                    )
                    drawOval(
                        color = heroAccentColor.copy(alpha = 0.55f),
                        topLeft = Offset(heroCenterX - 16f, groundLineY - 4f),
                        size = Size(32f, 8f),
                        style = Stroke(width = 1.6.dp.toPx()),
                    )
                    drawSpriteFrame(
                        spec = heroSpec,
                        imageBitmap = sceneBitmaps[heroSpec.resourceKey],
                        frameIndex = heroFrame,
                        dstOffset = IntOffset(
                            x = (heroCenterX - heroSizePx * 0.5f).roundToInt(),
                            y = (groundLineY - heroSizePx - heroBobPx).roundToInt(),
                        ),
                        dstSize = IntSize(heroSizePx, heroSizePx),
                        fallbackTint = heroAccentColor,
                    )

                    // Resting Campfire OR Real Queued Encounter Target
                    if (!isTravelling) {
                        val campfireCenterX = size.width * 0.56f
                        val campfireSizePx = 42.dp.toPx().roundToInt().coerceAtLeast(1)
                        // Warm hearth light overlay on ground
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    KinhearthPalette.HearthAmber.copy(alpha = 0.26f),
                                    Color.Transparent,
                                ),
                                center = Offset(campfireCenterX, groundLineY - campfireSizePx * 0.35f),
                                radius = campfireSizePx * 1.15f,
                            ),
                            radius = campfireSizePx * 1.15f,
                            center = Offset(campfireCenterX, groundLineY - campfireSizePx * 0.35f),
                        )
                        drawGroundShadow(
                            centerX = campfireCenterX,
                            groundY = groundLineY - 3f,
                            width = 32f,
                        )
                        val campfireSpec = VillagePropSprites.Campfire
                        drawSpriteFrame(
                            spec = campfireSpec,
                            imageBitmap = sceneBitmaps[campfireSpec.resourceKey],
                            frameIndex = campfireSpec.frameIndexAt(elapsedSeconds),
                            dstOffset = IntOffset(
                                x = (campfireCenterX - campfireSizePx * 0.5f).roundToInt(),
                                y = (groundLineY - campfireSizePx).roundToInt(),
                            ),
                            dstSize = IntSize(campfireSizePx, campfireSizePx),
                            fallbackTint = KinhearthPalette.HearthAmber,
                        )
                    } else if (currentEncounter != null && currentEncounterSpec != null) {
                        val approachProgress = (playbackProgress / HERO_ACT_START_FRACTION).coerceIn(0f, 1f)
                        val baseTargetX = size.width * (1.06f - approachProgress * (1.06f - 0.41f))
                        val recoilPx = if (playbackProgress in IMPACT_FRACTION..(IMPACT_FRACTION + 0.14f)) {
                            val recoilPhase = ((playbackProgress - IMPACT_FRACTION) / 0.14f).coerceIn(0f, 1f)
                            sin(recoilPhase * PI).toFloat() * 4.dp.toPx()
                        } else {
                            0f
                        }
                        val targetCenterX = baseTargetX + recoilPx
                        val targetAlpha = if (playbackProgress > FADE_OUT_START_FRACTION) {
                            (1f - ((playbackProgress - FADE_OUT_START_FRACTION) / (FADE_OUT_END_FRACTION - FADE_OUT_START_FRACTION)))
                                .coerceIn(0f, 1f)
                        } else {
                            1f
                        }
                        if (targetAlpha > 0.02f) {
                            val targetSizePx = 40.dp.toPx().roundToInt().coerceAtLeast(1)
                            val targetFrame = when {
                                playbackProgress >= IMPACT_FRACTION ->
                                    1.coerceAtMost(currentEncounterSpec.frameCount - 1)
                                currentEncounter.kind == EncounterKind.HARVEST -> 0
                                else -> currentEncounterSpec.frameIndexAt(elapsedSeconds)
                            }
                            drawGroundShadow(
                                centerX = targetCenterX,
                                groundY = groundLineY - 3f,
                                width = 30f * targetAlpha,
                            )
                            drawSpriteFrame(
                                spec = currentEncounterSpec,
                                imageBitmap = sceneBitmaps[currentEncounterSpec.resourceKey],
                                frameIndex = targetFrame,
                                dstOffset = IntOffset(
                                    x = (targetCenterX - targetSizePx * 0.5f).roundToInt(),
                                    y = (groundLineY - targetSizePx).roundToInt(),
                                ),
                                dstSize = IntSize(targetSizePx, targetSizePx),
                                alpha = targetAlpha,
                                fallbackTint = if (currentEncounter.kind == EncounterKind.COMBAT) {
                                    KinhearthPalette.SunberryCoral
                                } else {
                                    KinhearthPalette.MossGreen
                                },
                            )
                        }
                    }
                }

                // Floating exact loot / XP / damage popups on real encounter impact
                if (isPlayingEncounter && playbackProgress >= IMPACT_FRACTION && popupPhase < 0.98f && activePopups.isNotEmpty()) {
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
                        activePopups.forEach { line ->
                            val pillColor = when (line.style) {
                                EncounterPopupStyle.DAMAGE -> KinhearthPalette.ErrorCrimson
                                EncounterPopupStyle.LOOT -> KinhearthPalette.MossGreen
                                EncounterPopupStyle.XP -> KinhearthPalette.HearthAmber
                            }
                            Surface(
                                color = KinhearthPalette.DeepForestBg.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = line.text,
                                    color = pillColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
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
                    AdventureStripMode.PLAYING_ENCOUNTER -> Triple(
                        currentEncounter?.targetDisplayName ?: "Encounter",
                        if (currentEncounter?.kind == EncounterKind.COMBAT) {
                            KinhearthPalette.SunberryCoral.copy(alpha = 0.28f)
                        } else {
                            KinhearthPalette.MossGreenDark.copy(alpha = 0.92f)
                        },
                        if (currentEncounter?.kind == EncounterKind.COMBAT) {
                            KinhearthPalette.SunberryCoral
                        } else {
                            KinhearthPalette.MossGreen
                        },
                    )
                    AdventureStripMode.AUTO_MARCHING -> Triple(
                        "Auto-Marching (${CraftingCalculator.formatCountdown(remainingMarchSeconds)} left)",
                        KinhearthPalette.HearthAmberDark.copy(alpha = 0.92f),
                        KinhearthPalette.HearthAmber,
                    )
                    AdventureStripMode.SYNCING_STEPS -> Triple(
                        "Syncing Steps...",
                        KinhearthPalette.MossGreenDark.copy(alpha = 0.92f),
                        KinhearthPalette.MossGreen,
                    )
                    AdventureStripMode.RESTING_BY_CAMPFIRE -> Triple(
                        if (healthSensorState == HealthSensorState.READY) "Camp • Step Sync Ready" else "Resting by Campfire",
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

                // Live Step-to-Action Stride Meter
                val safeStepsPerAction = stepsPerAction.coerceAtLeast(10)
                val liveMarchSteps = if (isAutoMarching && marchEndsAt != null) {
                    CampfireStaminaEngine.computeAutoMarchSteps(
                        lastSyncEpochMillis = player.lastStepSyncEpochMillis,
                        autoMarchEndsAtEpochMillis = marchEndsAt,
                        nowEpochMillis = nowEpochMillis,
                        loadout = playerLoadout,
                        activePartnerPet = activePartnerPet,
                    ).virtualSteps
                } else {
                    0L
                }
                val livePartialSteps = (
                    (strideRemainderSteps.coerceAtLeast(0).toLong() +
                        pendingDebugSteps.coerceAtLeast(0L) +
                        liveMarchSteps.coerceAtLeast(0L)) % safeStepsPerAction.toLong()
                    ).toInt()
                val nextPreview = remember(activeHex, encounterQueue.firstOrNull()?.id, encounterQueue.getOrNull(1)?.id, safeStepsPerAction) {
                    resolveNextActionPreview(
                        activeHex = activeHex,
                        encounterQueue = encounterQueue,
                        stepsPerAction = safeStepsPerAction,
                    )
                }
                AdventureStrideMeter(
                    partialSteps = livePartialSteps,
                    stepsPerAction = safeStepsPerAction,
                    bootsStepsReduction = bootsStepsReduction,
                    nextActionPreview = nextPreview,
                    isOverdriveActive = player.overdriveStepsRemaining > 0,
                )
            }
        }
    }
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
