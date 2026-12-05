package com.aimfirststudios.walkrpg.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.domain.model.CraftingJob
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.ItemDisplayResolver
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.PlayerSkillsMap
import com.aimfirststudios.walkrpg.domain.model.TribeBuildingsMap
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.catalog.AchievementStatBonuses
import com.kinhearth.domain.catalog.ArenaRewardItem
import com.kinhearth.domain.catalog.BuildingType
import com.kinhearth.domain.catalog.CraftRecipe
import com.kinhearth.domain.catalog.CraftingCalculator
import com.kinhearth.domain.catalog.EquipmentCatalog
import com.kinhearth.domain.catalog.HomesteadPerkBonuses
import com.kinhearth.domain.catalog.ProgressionMaterialItem
import com.kinhearth.domain.catalog.RecipeCatalog
import com.kinhearth.domain.catalog.RecipeCategory
import com.kinhearth.domain.catalog.SkillType
import com.kinhearth.ui.sprites.SpriteStripAnimator
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.delay

@OptIn(ExperimentalTime::class)
@Composable
fun ForgeCraftingScreen(
    playerSkills: PlayerSkillsMap,
    tribeBuildings: TribeBuildingsMap,
    personalInventory: InventoryMap,
    activeCraftingJobs: List<CraftingJob>,
    achievementBonuses: AchievementStatBonuses = AchievementStatBonuses.NONE,
    homesteadPerks: HomesteadPerkBonuses = HomesteadPerkBonuses.NONE,
    isBusy: Boolean,
    onStartCraft: (String) -> Unit,
    onClaimCraft: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedCategory by remember { mutableStateOf(RecipeCategory.ALL) }
    var unlockedOnly by remember { mutableStateOf(false) }
    var nowEpochMillis by remember { mutableLongStateOf(Clock.System.now().toEpochMilliseconds()) }

    LaunchedEffect(activeCraftingJobs) {
        nowEpochMillis = Clock.System.now().toEpochMilliseconds()
        while (activeCraftingJobs.any { !it.isReadyAt(nowEpochMillis) }) {
            delay(1_000L)
            nowEpochMillis = Clock.System.now().toEpochMilliseconds()
        }
    }

    val blacksmithLv = tribeBuildings.levelOf(BuildingType.BLACKSMITH)
    val alchemyLv = tribeBuildings.levelOf(BuildingType.ALCHEMY_LAB)
    val craftingLv = playerSkills.levelOf(SkillType.FORGING)

    val filteredRecipes = RecipeCatalog.byCategory(selectedCategory).filter { recipe ->
        if (!unlockedOnly) {
            true
        } else {
            tribeBuildings.levelOf(recipe.station.buildingType) >= recipe.requiredBuildingLevel
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Real-Time Crafting Queue
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Crafting Queue (${activeCraftingJobs.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.HearthAmber,
                    )
                    Text(
                        text = "Crafting Lv. $craftingLv",
                        style = MaterialTheme.typography.labelMedium,
                        color = KinhearthPalette.MossGreen,
                    )
                }

                if (activeCraftingJobs.isEmpty()) {
                    Text(
                        text = "No active timers. Queue weapons, armor, boots, relics, or pet treats below!",
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.MutedSage,
                    )
                } else {
                    activeCraftingJobs.forEach { job ->
                        CraftingQueueJobRow(
                            job = job,
                            nowEpochMillis = nowEpochMillis,
                            isBusy = isBusy,
                            onClaim = { onClaimCraft(job.id) },
                        )
                    }
                }
            }
        }

        // Personal Pack & Station Levels
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Personal Materials",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Blacksmith Lv.$blacksmithLv • Alchemy Lv.$alchemyLv",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.HearthAmber,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ResourcePill(
                        label = "Oak Wood",
                        quantity = personalInventory.quantityOf(ItemKey.OAK_WOOD),
                        accent = KinhearthPalette.HearthAmber,
                        modifier = Modifier.weight(1f),
                    )
                    ResourcePill(
                        label = "River Stone",
                        quantity = personalInventory.quantityOf(ItemKey.RIVER_STONE),
                        accent = KinhearthPalette.QuarrySlate,
                        modifier = Modifier.weight(1f),
                    )
                    ResourcePill(
                        label = "Iron Ore",
                        quantity = personalInventory.quantityOf(ItemKey.IRON_ORE),
                        accent = KinhearthPalette.Parchment,
                        modifier = Modifier.weight(1f),
                    )
                    ResourcePill(
                        label = "Sunberry",
                        quantity = personalInventory.quantityOf(ItemKey.SUNBERRY),
                        accent = KinhearthPalette.SunberryCoral,
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ResourcePill(
                        label = "T2 Ess",
                        quantity = personalInventory.quantityOf(ProgressionMaterialItem.Tier2Essence.id),
                        accent = KinhearthPalette.MossGreen,
                        modifier = Modifier.weight(1f),
                    )
                    ResourcePill(
                        label = "T3 Ess",
                        quantity = personalInventory.quantityOf(ProgressionMaterialItem.Tier3Essence.id),
                        accent = KinhearthPalette.MossGreen,
                        modifier = Modifier.weight(1f),
                    )
                    ResourcePill(
                        label = "T4 Ess",
                        quantity = personalInventory.quantityOf(ProgressionMaterialItem.Tier4Essence.id),
                        accent = KinhearthPalette.SunberryCoral,
                        modifier = Modifier.weight(1f),
                    )
                    ResourcePill(
                        label = "T5 Ess",
                        quantity = personalInventory.quantityOf(ProgressionMaterialItem.Tier5Essence.id),
                        accent = androidx.compose.ui.graphics.Color(0xFFC59BFF),
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ResourcePill(
                        label = "Trophies (T1–T5)",
                        quantity = personalInventory.quantityOf(ArenaRewardItem.Tier1MonsterTrophy.id) +
                            personalInventory.quantityOf(ArenaRewardItem.Tier2MonsterTrophy.id) +
                            personalInventory.quantityOf(ArenaRewardItem.Tier3MonsterTrophy.id) +
                            personalInventory.quantityOf(ArenaRewardItem.Tier4MonsterTrophy.id) +
                            personalInventory.quantityOf(ArenaRewardItem.Tier5MonsterTrophy.id),
                        accent = KinhearthPalette.SunberryCoral,
                        modifier = Modifier.weight(1f),
                    )
                    ResourcePill(
                        label = "Starlight Shards",
                        quantity = personalInventory.quantityOf(ArenaRewardItem.StarlightShard.id),
                        accent = KinhearthPalette.HearthAmber,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Recipe Filters + Catalog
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
                    Text(
                        text = "Forge & Alchemy Recipes",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    FilterChip(
                        selected = unlockedOnly,
                        onClick = { unlockedOnly = !unlockedOnly },
                        label = { Text("Unlocked Only") },
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RecipeCategory.entries.forEach { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(category.label) },
                        )
                    }
                }

                filteredRecipes.forEach { recipe ->
                    val stationLevel = tribeBuildings.levelOf(recipe.station.buildingType)
                    val isUnlocked = stationLevel >= recipe.requiredBuildingLevel
                    val canAfford = personalInventory.canAffordItems(recipe.allItemCosts)
                    val effectiveSeconds = CraftingCalculator.effectiveDurationSeconds(
                        recipe = recipe,
                        craftingSkillLevel = craftingLv,
                        stationBuildingLevel = stationLevel,
                        achievementCraftReductionPct = achievementBonuses.craftDurationReductionPct,
                        homesteadAlchemyReductionPct = homesteadPerks.alchemyCraftSpeedReductionPct,
                    )
                    val ownedQty = personalInventory.quantityOf(recipe.outputItemId)

                    RecipeCard(
                        recipe = recipe,
                        effectiveSeconds = effectiveSeconds,
                        ownedQuantity = ownedQty,
                        isUnlocked = isUnlocked,
                        canAfford = canAfford,
                        isBusy = isBusy,
                        onCraft = { onStartCraft(recipe.id) },
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun CraftingQueueJobRow(
    job: CraftingJob,
    nowEpochMillis: Long,
    isBusy: Boolean,
    onClaim: () -> Unit,
) {
    val recipe = RecipeCatalog.byId(job.recipeKey)
    val isReady = job.isReadyAt(nowEpochMillis)
    val remainingSeconds = job.remainingSecondsAt(nowEpochMillis)
    val progress = job.progressAt(nowEpochMillis)

    Surface(
        color = KinhearthPalette.CardElevated,
        shape = RoundedCornerShape(14.dp),
        border = if (isReady) {
            BorderStroke(1.5.dp, KinhearthPalette.MossGreen)
        } else {
            null
        },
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
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                recipe?.let { resolvedRecipe ->
                    val displayInfo = ItemDisplayResolver.resolve(resolvedRecipe.outputItemId)
                    displayInfo.sprite?.let { outputSprite ->
                        Surface(
                            color = KinhearthPalette.DeepForestBg,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                SpriteStripAnimator(
                                    spec = outputSprite,
                                    modifier = Modifier.size(34.dp),
                                    fallbackTint = KinhearthPalette.HearthAmber,
                                    fallbackBadgeText = if (resolvedRecipe is CraftRecipe.EquipmentRecipe) {
                                        "T${resolvedRecipe.equipment.tier}"
                                    } else {
                                        displayInfo.icon
                                    },
                                    contentDescription = resolvedRecipe.displayName,
                                )
                            }
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = recipe?.let { "${it.outputQuantity}x ${it.displayName}" } ?: job.recipeKey,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (isReady) {
                            "Ready to claim!"
                        } else {
                            "Forging • ${CraftingCalculator.formatCountdown(remainingSeconds)} remaining"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isReady) KinhearthPalette.MossGreen else KinhearthPalette.HearthAmber,
                    )
                }
                Button(
                    onClick = onClaim,
                    enabled = !isBusy && isReady,
                ) {
                    Text("Claim")
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = if (isReady) KinhearthPalette.MossGreen else KinhearthPalette.HearthAmber,
                trackColor = KinhearthPalette.DeepForestBg,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecipeCard(
    recipe: CraftRecipe,
    effectiveSeconds: Long,
    ownedQuantity: Long,
    isUnlocked: Boolean,
    canAfford: Boolean,
    isBusy: Boolean,
    onCraft: () -> Unit,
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
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val displayInfo = ItemDisplayResolver.resolve(recipe.outputItemId)
                displayInfo.sprite?.let { outputSprite ->
                    Surface(
                        color = KinhearthPalette.DeepForestBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(46.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            SpriteStripAnimator(
                                spec = outputSprite,
                                modifier = Modifier.size(38.dp),
                                fallbackTint = KinhearthPalette.HearthAmber,
                                fallbackBadgeText = if (recipe is CraftRecipe.EquipmentRecipe) {
                                    "T${recipe.equipment.tier}"
                                } else {
                                    displayInfo.icon
                                },
                                contentDescription = recipe.displayName,
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (recipe.outputQuantity > 1L) {
                            "${recipe.outputQuantity}x ${recipe.displayName}"
                        } else {
                            recipe.displayName
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${recipe.station.displayName} Lv. ${recipe.requiredBuildingLevel} • Owned: $ownedQuantity",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isUnlocked) KinhearthPalette.MossGreen else KinhearthPalette.ErrorCrimson,
                    )
                }
                Button(
                    onClick = onCraft,
                    enabled = !isBusy && isUnlocked && canAfford,
                ) {
                    Text(if (isUnlocked) "Craft" else "Locked")
                }
            }

            Text(
                text = recipe.description,
                style = MaterialTheme.typography.bodySmall,
                color = KinhearthPalette.MutedSage,
            )

            when (recipe) {
                is CraftRecipe.EquipmentRecipe -> {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        EquipmentCatalog.statHighlights(recipe.equipment).forEach { badge ->
                            Surface(
                                color = KinhearthPalette.MossGreenDark,
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    text = badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KinhearthPalette.MossGreen,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }

                is CraftRecipe.TreatRecipe -> {
                    Text(
                        text = "+${recipe.treat.baseBondXp} Bond XP • +${recipe.treat.beastTamingXp} Bonding XP",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.SunberryCoral,
                    )
                }

                is CraftRecipe.RuneRecipe -> {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        EquipmentCatalog.statHighlights(recipe.rune.stats).forEach { badge ->
                            Surface(
                                color = androidx.compose.ui.graphics.Color(0xFFC59BFF).copy(alpha = 0.22f),
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    text = badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KinhearthPalette.Parchment,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }

                is CraftRecipe.StaminaRecipe -> {
                    Text(
                        text = "Restores +${recipe.consumable.staminaRestore} Campfire Stamina immediately for Arena Skirmishes",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.HearthAmber,
                    )
                }
            }

            val costText = recipe.allItemCosts.entries.joinToString(" • ") { (itemId, qty) ->
                "$qty ${ItemDisplayResolver.resolve(itemId).displayName}"
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Cost: $costText",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (canAfford) KinhearthPalette.Parchment else KinhearthPalette.ErrorCrimson,
                )
                Text(
                    text = "Time: ${CraftingCalculator.formatCountdown(effectiveSeconds)} • +${recipe.craftingXpReward} XP",
                    style = MaterialTheme.typography.labelSmall,
                    color = KinhearthPalette.HearthAmber,
                )
            }
        }
    }
}
