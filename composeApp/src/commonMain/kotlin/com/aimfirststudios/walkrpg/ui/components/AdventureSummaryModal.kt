package com.aimfirststudios.walkrpg.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.domain.engine.HexMasteryRules
import com.aimfirststudios.walkrpg.domain.model.AdventureSummary
import com.aimfirststudios.walkrpg.domain.model.HatchedPetSummary
import com.aimfirststudios.walkrpg.domain.model.ItemDisplayResolver
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.LootStack
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.SkillProgressDelta
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.catalog.EquipmentCatalog
import com.kinhearth.domain.catalog.PetSpeciesCatalog
import com.kinhearth.domain.catalog.ResourceNodeCatalog
import com.kinhearth.domain.catalog.SkillType
import com.kinhearth.domain.catalog.WorldBossCatalog
import com.kinhearth.ui.sprites.SpriteRegistry
import com.kinhearth.ui.sprites.SpriteSpec
import com.kinhearth.ui.sprites.SpriteStripAnimator
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdventureSummaryModal(
    summary: AdventureSummary,
    onDismiss: () -> Unit,
    onVisitSanctuary: () -> Unit,
    onViewWorldBoss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val countAnim = remember(summary.summaryId) { Animatable(0f) }
    val masteryAnim = remember(summary.summaryId) { Animatable(summary.hexMasteryBefore.coerceIn(0f, 1f)) }
    LaunchedEffect(summary.summaryId) {
        countAnim.snapTo(0f)
        countAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        )
    }
    LaunchedEffect(summary.summaryId, summary.hexMasteryAfter) {
        masteryAnim.snapTo(summary.hexMasteryBefore.coerceIn(0f, 1f))
        masteryAnim.animateTo(
            targetValue = summary.hexMasteryAfter.coerceIn(0f, 1f),
            animationSpec = tween(durationMillis = 900, delayMillis = 160, easing = FastOutSlowInEasing),
        )
    }

    val shownSteps = (summary.stepsWalked.toDouble() * countAnim.value).roundToInt()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = KinhearthPalette.CardPine,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            HeroStepMasteryBlock(
                summary = summary,
                shownSteps = shownSteps,
                masteryProgress = masteryAnim.value,
            )

            if (summary.itemsGathered.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "LOOT GATHERED",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = KinhearthPalette.MutedSage,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        summary.itemsGathered.forEach { stack ->
                            LootSpriteTile(
                                stack = stack,
                                animFraction = countAnim.value,
                            )
                        }
                    }
                }
            }

            if (summary.skillGains.isNotEmpty() || summary.petXpGained > 0) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "PROGRESSION",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = KinhearthPalette.MutedSage,
                    )
                    Surface(
                        color = KinhearthPalette.CardElevated,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            summary.skillGains.forEach { delta ->
                                AnimatedSkillDeltaRow(
                                    summaryId = summary.summaryId,
                                    delta = delta,
                                )
                            }
                            if (summary.petXpGained > 0) {
                                AnimatedPetBondRow(summary = summary)
                            }
                        }
                    }
                }
            }

            summary.hatchedPets.forEach { hatched ->
                HatchedPetSpotlightCard(
                    hatched = hatched,
                    onVisitSanctuary = onVisitSanctuary,
                )
            }

            if (summary.bonusEggSpecies != null) {
                RareEggSpotlightCard(
                    speciesName = summary.bonusEggSpecies,
                    speciesKey = summary.bonusEggSpeciesKey,
                    onVisitSanctuary = onVisitSanctuary,
                )
            }

            if (summary.worldBossDamage > 0) {
                val shownBossDmg = (summary.worldBossDamage.toDouble() * countAnim.value).roundToInt()
                WorldBossSpotlightCard(
                    summaryId = summary.summaryId,
                    bossName = summary.worldBossName ?: "World Boss",
                    bossKey = summary.worldBossKey.orEmpty(),
                    shownDamage = shownBossDmg,
                    defeated = summary.worldBossDefeated,
                    onViewWorldBoss = onViewWorldBoss,
                )
            }

            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = KinhearthPalette.MossGreen,
                    contentColor = KinhearthPalette.DeepForestBg,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Collect & Continue",
                    fontWeight = FontWeight.ExtraBold,
                )
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun HeroStepMasteryBlock(
    summary: AdventureSummary,
    shownSteps: Int,
    masteryProgress: Float,
) {
    val overdrivePulse = rememberInfiniteTransition(label = "overdriveGlow")
    val glowAlpha by overdrivePulse.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "overdriveBorderAlpha",
    )

    Surface(
        color = KinhearthPalette.CardElevated,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = 1.5.dp,
            color = if (summary.overdriveStepsUsed > 0) {
                KinhearthPalette.HearthAmber.copy(alpha = glowAlpha)
            } else {
                KinhearthPalette.MossGreen.copy(alpha = 0.65f)
            },
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "RETURN FROM THE WILDS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = KinhearthPalette.HearthAmber,
                )
                Surface(
                    color = KinhearthPalette.DeepForestBg.copy(alpha = 0.75f),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = summary.source.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = KinhearthPalette.MutedSage,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = formatCommaInt(shownSteps),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = KinhearthPalette.Parchment,
                        )
                        Text(
                            text = "STEPS",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = KinhearthPalette.MossGreen,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                    Text(
                        text = summary.hexName,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = KinhearthPalette.MutedSage,
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (summary.overdriveStepsUsed > 0) {
                        Surface(
                            color = KinhearthPalette.HearthAmberDark,
                            shape = RoundedCornerShape(9.dp),
                            border = BorderStroke(1.2.dp, KinhearthPalette.HearthAmber.copy(alpha = glowAlpha)),
                        ) {
                            Text(
                                text = "⚡ OVERDRIVE • ${formatCommaInt(summary.overdriveStepsUsed)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = KinhearthPalette.HearthAmber,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                    summary.leveledUpTo?.let { lvl ->
                        Surface(
                            color = KinhearthPalette.MossGreenDark,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = "LEVEL UP! Lv.$lvl",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = KinhearthPalette.MossGreen,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }

            // 3-Star Hex Mastery Bar
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Hex Mastery ${HexMasteryRules.starTrackText(summary.hexMasteryStarsAfter)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (summary.hexMasteryStarsAfter > 0) {
                            KinhearthPalette.HearthAmber
                        } else {
                            KinhearthPalette.MutedSage
                        },
                    )
                    if (summary.newMasteryStars > 0) {
                        Surface(
                            color = KinhearthPalette.HearthAmberDark,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = "+${summary.newMasteryStars}★ UNLOCKED",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = KinhearthPalette.HearthAmber,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                SegmentedMasteryBar(progress = masteryProgress)
            }
        }
    }
}

@Composable
private fun SegmentedMasteryBar(progress: Float) {
    val clamped = progress.coerceIn(0f, 1f)
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp)),
    ) {
        drawRect(color = KinhearthPalette.DeepForestBg)
        if (clamped > 0f) {
            drawRect(
                color = KinhearthPalette.HearthAmber,
                size = Size(width = size.width * clamped, height = size.height),
            )
        }
        val notch1 = size.width / 3f
        val notch2 = (size.width * 2f) / 3f
        drawRect(
            color = KinhearthPalette.CardElevated,
            topLeft = Offset(notch1 - 1.dp.toPx(), 0f),
            size = Size(2.dp.toPx(), size.height),
        )
        drawRect(
            color = KinhearthPalette.CardElevated,
            topLeft = Offset(notch2 - 1.dp.toPx(), 0f),
            size = Size(2.dp.toPx(), size.height),
        )
    }
}

@Composable
private fun LootSpriteTile(
    stack: LootStack,
    animFraction: Float,
) {
    val shownQty = (stack.quantity.toDouble() * animFraction)
        .roundToInt()
        .coerceAtLeast(if (animFraction > 0f && stack.quantity > 0) 1 else 0)
    val (spec, tint, badge) = resolveLootVisuals(stack)

    Surface(
        color = KinhearthPalette.CardElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.4f)),
        modifier = Modifier.width(92.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                SpriteStripAnimator(
                    spec = spec,
                    fallbackTint = tint,
                    fallbackBadgeText = badge,
                    contentDescription = stack.displayName,
                    modifier = Modifier
                        .size(44.dp)
                        .align(Alignment.Center),
                )
                Surface(
                    color = KinhearthPalette.MossGreenDark,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.align(Alignment.TopEnd),
                ) {
                    Text(
                        text = "+$shownQty",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = KinhearthPalette.MossGreen,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    )
                }
            }
            Text(
                text = stack.displayName,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = KinhearthPalette.Parchment,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AnimatedSkillDeltaRow(
    summaryId: String,
    delta: SkillProgressDelta,
) {
    val barProgress = remember(summaryId, delta.skillKey) {
        Animatable(delta.progressFractionBefore.coerceIn(0f, 1f))
    }
    LaunchedEffect(summaryId, delta.skillKey, delta.progressFractionAfter) {
        barProgress.snapTo(delta.progressFractionBefore.coerceIn(0f, 1f))
        if (delta.leveledUp) {
            barProgress.animateTo(1f, animationSpec = tween(420, easing = FastOutSlowInEasing))
            barProgress.snapTo(0f)
        }
        barProgress.animateTo(
            targetValue = delta.progressFractionAfter.coerceIn(0f, 1f),
            animationSpec = tween(550, easing = FastOutSlowInEasing),
        )
    }

    val icon = SkillType.fromDbKey(delta.skillKey)?.icon ?: "✦"
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "$icon ${delta.displayName}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = KinhearthPalette.Parchment,
                )
                Text(
                    text = "Lv.${delta.levelAfter}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = KinhearthPalette.MutedSage,
                )
                if (delta.leveledUp) {
                    LevelUpPill()
                }
            }
            Text(
                text = "+${formatCommaInt(delta.xpGained)} XP",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = KinhearthPalette.MossGreen,
            )
        }
        LinearProgressIndicator(
            progress = { barProgress.value.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = if (delta.leveledUp) KinhearthPalette.HearthAmber else KinhearthPalette.MossGreen,
            trackColor = KinhearthPalette.DeepForestBg,
        )
    }
}

@Composable
private fun AnimatedPetBondRow(summary: AdventureSummary) {
    val startFraction = summary.petProgressFractionBefore.coerceIn(0f, 1f)
    val endFraction = summary.petProgressFractionAfter.coerceIn(0f, 1f)
    val leveledUp = (summary.petLevelBefore != null && summary.petLevelAfter != null &&
        summary.petLevelAfter > summary.petLevelBefore)

    val barProgress = remember(summary.summaryId) { Animatable(startFraction) }
    LaunchedEffect(summary.summaryId, endFraction) {
        barProgress.snapTo(startFraction)
        if (leveledUp) {
            barProgress.animateTo(1f, animationSpec = tween(420, easing = FastOutSlowInEasing))
            barProgress.snapTo(0f)
        }
        barProgress.animateTo(endFraction, animationSpec = tween(550, easing = FastOutSlowInEasing))
    }

    val petSpec = resolveRegisteredPetSpec(summary.petSpriteKey, null)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SpriteStripAnimator(
            spec = petSpec,
            fallbackTint = KinhearthPalette.SunberryCoral,
            fallbackBadgeText = "PET",
            contentDescription = summary.petName ?: "Partner Pet",
            modifier = Modifier.size(36.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = summary.petName ?: "Partner Pet",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.Parchment,
                    )
                    summary.petLevelAfter?.let { lvl ->
                        Text(
                            text = "Lv.$lvl",
                            style = MaterialTheme.typography.labelSmall,
                            color = KinhearthPalette.MutedSage,
                        )
                    }
                    if (leveledUp) {
                        LevelUpPill()
                    }
                }
                Text(
                    text = "+${formatCommaInt(summary.petXpGained)} Bond",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = KinhearthPalette.SunberryCoral,
                )
            }
            LinearProgressIndicator(
                progress = { barProgress.value.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = KinhearthPalette.SunberryCoral,
                trackColor = KinhearthPalette.DeepForestBg,
            )
        }
    }
}

@Composable
private fun HatchedPetSpotlightCard(
    hatched: HatchedPetSummary,
    onVisitSanctuary: () -> Unit,
) {
    val petSpec = resolveRegisteredPetSpec(hatched.spriteKey, hatched.speciesKey)
    Surface(
        color = KinhearthPalette.HearthAmberDark.copy(alpha = 0.6f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, KinhearthPalette.HearthAmber),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SpriteStripAnimator(
                spec = petSpec,
                fallbackTint = KinhearthPalette.HearthAmber,
                fallbackBadgeText = "PET",
                contentDescription = hatched.petName,
                modifier = Modifier.size(52.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = if (hatched.fromIncubator) "INCUBATOR EGG HATCHED!" else "EGG HATCHED!",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = KinhearthPalette.HearthAmber,
                )
                Text(
                    text = "${hatched.petName} • ${hatched.speciesDisplayName}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = KinhearthPalette.Parchment,
                )
            }
            OutlinedButton(
                onClick = onVisitSanctuary,
                border = BorderStroke(1.dp, KinhearthPalette.HearthAmber),
            ) {
                Text(
                    text = "Visit Sanctuary",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = KinhearthPalette.HearthAmber,
                )
            }
        }
    }
}

@Composable
private fun RareEggSpotlightCard(
    speciesName: String,
    speciesKey: String?,
    onVisitSanctuary: () -> Unit,
) {
    val eggSpec = PetSpeciesCatalog.infoFor(speciesKey ?: speciesName).spriteForStage(PetStage.EGG)
    Surface(
        color = KinhearthPalette.MossGreenDark.copy(alpha = 0.85f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, KinhearthPalette.MossGreen),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SpriteStripAnimator(
                spec = eggSpec,
                fallbackTint = KinhearthPalette.MossGreen,
                fallbackBadgeText = "EGG",
                contentDescription = speciesName,
                modifier = Modifier.size(48.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "RARE EGG FOUND!",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = KinhearthPalette.MossGreen,
                )
                Text(
                    text = "$speciesName Egg",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = KinhearthPalette.Parchment,
                )
            }
            OutlinedButton(onClick = onVisitSanctuary) {
                Text(
                    text = "Visit Sanctuary",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun WorldBossSpotlightCard(
    summaryId: String,
    bossName: String,
    bossKey: String,
    shownDamage: Int,
    defeated: Boolean,
    onViewWorldBoss: () -> Unit,
) {
    val template = WorldBossCatalog.byKey(bossKey)
    val accent = if (defeated) KinhearthPalette.MossGreen else KinhearthPalette.SunberryCoral
    var hitPulseCount by remember(summaryId) { mutableIntStateOf(0) }
    LaunchedEffect(summaryId) {
        hitPulseCount++
    }

    Surface(
        color = accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, accent),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WorldBossAnimatedSprite(
                template = template,
                spriteSize = 96.dp,
                defeated = defeated,
                hitPulseCount = hitPulseCount,
                hitDelayMillis = 180L,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = if (defeated) "WORLD BOSS DEFEATED!" else "WORLD BOSS STRIKE",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent,
                )
                Text(
                    text = "$bossName • -${formatCommaInt(shownDamage)} HP",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = KinhearthPalette.Parchment,
                )
                OutlinedButton(
                    onClick = onViewWorldBoss,
                    border = BorderStroke(1.dp, accent),
                ) {
                    Text(
                        text = if (defeated) "Claim Chest" else "View Boss",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                    )
                }
            }
        }
    }
}

@Composable
private fun LevelUpPill() {
    Surface(
        color = KinhearthPalette.HearthAmberDark,
        shape = RoundedCornerShape(6.dp),
    ) {
        Text(
            text = "LEVEL UP!",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = KinhearthPalette.HearthAmber,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

private fun resolveLootVisuals(stack: LootStack): Triple<SpriteSpec, Color, String> {
    EquipmentCatalog.byId(stack.itemKey)?.let { gear ->
        return Triple(gear.sprite, KinhearthPalette.HearthAmber, "T${gear.tier}")
    }
    val itemKey = ItemKey.fromDbKey(stack.itemKey)
    val tint = when (itemKey) {
        ItemKey.OAK_WOOD -> KinhearthPalette.HearthAmber
        ItemKey.RIVER_STONE -> KinhearthPalette.QuarrySlate
        ItemKey.IRON_ORE -> KinhearthPalette.Parchment
        ItemKey.SUNBERRY -> KinhearthPalette.SunberryCoral
        ItemKey.SCOUTING_POINTS -> KinhearthPalette.MossGreen
        null -> KinhearthPalette.MossGreen
    }
    val badge = when (itemKey) {
        ItemKey.OAK_WOOD -> "WOOD"
        ItemKey.RIVER_STONE -> "STONE"
        ItemKey.IRON_ORE -> "ORE"
        ItemKey.SUNBERRY -> "BERRY"
        ItemKey.SCOUTING_POINTS -> "SCOUT"
        null -> stack.displayName.take(4).uppercase()
    }
    ItemDisplayResolver.resolve(stack.itemKey).sprite?.let { resolvedSprite ->
        if (SpriteRegistry.hasAsset(resolvedSprite.resourceKey)) {
            return Triple(resolvedSprite.copy(fps = 0), tint, badge)
        }
    }
    if (SpriteRegistry.hasAsset(stack.spriteKey)) {
        return Triple(
            SpriteSpec(stack.spriteKey, frameCount = 2, frameWidthPx = 24, frameHeightPx = 24, fps = 0),
            tint,
            badge,
        )
    }
    val fallbackNode = itemKey?.let { key ->
        ResourceNodeCatalog.all.firstOrNull {
            it.primaryItem == key && SpriteRegistry.hasAsset(it.sprite.resourceKey)
        }
    }
    val spec = fallbackNode?.sprite?.copy(fps = 0)
        ?: SpriteSpec(stack.spriteKey, frameCount = 2, frameWidthPx = 24, frameHeightPx = 24, fps = 0)
    return Triple(spec, tint, badge)
}

private fun resolveRegisteredPetSpec(spriteKey: String?, speciesKey: String?): SpriteSpec {
    if (!spriteKey.isNullOrBlank()) {
        if (SpriteRegistry.hasAsset(spriteKey)) {
            return SpriteSpec(spriteKey, frameCount = 4, frameWidthPx = 32, frameHeightPx = 32, fps = 6)
        }
        val adolescentAlias = spriteKey
            .replace("_teen", "_adolescent")
            .replace("_adult", "_adolescent")
        if (SpriteRegistry.hasAsset(adolescentAlias)) {
            return SpriteSpec(adolescentAlias, frameCount = 4, frameWidthPx = 32, frameHeightPx = 32, fps = 6)
        }
    }
    if (!speciesKey.isNullOrBlank()) {
        val species = PetSpeciesCatalog.infoFor(speciesKey)
        if (SpriteRegistry.hasAsset(species.sprite.resourceKey)) {
            return species.sprite
        }
    }
    return SpriteSpec(
        resourceKey = spriteKey?.takeIf { it.isNotBlank() } ?: "pet_mosskit_hatchling",
        frameCount = 4,
        frameWidthPx = 32,
        frameHeightPx = 32,
        fps = 6,
    )
}

private fun formatCommaInt(value: Int): String {
    val negative = value < 0
    val digits = kotlin.math.abs(value).toString()
    if (digits.length <= 3) return if (negative) "-$digits" else digits
    val sb = StringBuilder(digits.length + digits.length / 3 + 1)
    for (i in digits.indices) {
        if (i > 0 && (digits.length - i) % 3 == 0) {
            sb.append(',')
        }
        sb.append(digits[i])
    }
    return if (negative) "-$sb" else sb.toString()
}
