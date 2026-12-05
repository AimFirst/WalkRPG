package com.aimfirststudios.walkrpg.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.ItemDisplayResolver
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.TribeFusionCodexEntry
import com.aimfirststudios.walkrpg.domain.model.TribePetWithCustody
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.catalog.PetFusionCatalog
import com.kinhearth.domain.catalog.PetFusionRecipe
import com.kinhearth.domain.catalog.PetFusionValidation
import com.kinhearth.domain.catalog.PetSpeciesCatalog
import com.kinhearth.domain.catalog.PetTraitCatalog
import com.kinhearth.ui.sprites.SpriteRegistry
import com.kinhearth.ui.sprites.SpriteStripAnimator

@Composable
fun PetFusionAltarCard(
    tribePets: List<TribePetWithCustody>,
    fusionCodex: List<TribeFusionCodexEntry>,
    personalInventory: InventoryMap = InventoryMap(),
    isBusy: Boolean,
    onOpenFusionAltar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val eligibleAdults = tribePets.filter {
        it.isAvailableInSanctuary && it.pet.stage == PetStage.ADULT
    }
    val readyToFuse = eligibleAdults.size >= 2
    val discoveredHybrids = fusionCodex
        .map { PetSpeciesCatalog.infoFor(it.resultSpecies).speciesKey }
        .toSet()
        .size

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        border = if (readyToFuse) BorderStroke(1.2.dp, KinhearthPalette.HearthAmber.copy(alpha = 0.7f)) else null,
        modifier = modifier.fillMaxWidth(),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "✨ Adult Fusion Altar",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.HearthAmber,
                    )
                    Text(
                        text = "Fuse two Sanctuary Adults (Lv. 20+) to discover Rare dual-element & Mythic companions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.MutedSage,
                    )
                }
                Surface(
                    color = if (readyToFuse) KinhearthPalette.MossGreenDark else KinhearthPalette.CardElevated,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(
                        text = "${eligibleAdults.size} Ready",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (readyToFuse) KinhearthPalette.MossGreen else KinhearthPalette.MutedSage,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            Text(
                text = "Fusion Codex: $discoveredHybrids / ${PetFusionCatalog.allRecipes.size} Fusions (${PetSpeciesCatalog.TOTAL_CODEX_ENTRIES} Total Entries)",
                style = MaterialTheme.typography.labelSmall,
                color = KinhearthPalette.Parchment,
            )

            Button(
                onClick = onOpenFusionAltar,
                enabled = !isBusy && readyToFuse,
                colors = ButtonDefaults.buttonColors(
                    containerColor = KinhearthPalette.HearthAmber,
                    contentColor = KinhearthPalette.DeepForestBg,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (readyToFuse) {
                        "Open Fusion Altar"
                    } else {
                        "Need 2 Resting Sanctuary Adults (${eligibleAdults.size}/2)"
                    },
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PetFusionBottomSheet(
    eligibleAdults: List<TribePetWithCustody>,
    fusionCodex: List<TribeFusionCodexEntry>,
    personalInventory: InventoryMap = InventoryMap(),
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onFusePets: (petAId: String, petBId: String, customName: String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedAId by remember(eligibleAdults) {
        mutableStateOf(eligibleAdults.getOrNull(0)?.pet?.id)
    }
    var selectedBId by remember(eligibleAdults) {
        mutableStateOf(eligibleAdults.getOrNull(1)?.pet?.id)
    }

    val petA = eligibleAdults.firstOrNull { it.pet.id == selectedAId }
    val petB = eligibleAdults.firstOrNull { it.pet.id == selectedBId }
    val validation = if (petA != null && petB != null) {
        PetFusionCatalog.validateFusion(petA, petB)
    } else {
        PetFusionValidation.Invalid("Select two distinct Sanctuary Adults.")
    }
    val previewRecipe = (validation as? PetFusionValidation.Valid)?.recipe
    val isDiscovered = previewRecipe != null && fusionCodex.any {
        PetSpeciesCatalog.infoFor(it.resultSpecies).speciesKey == previewRecipe.resultSpecies.speciesKey
    }

    var draftName by remember(previewRecipe?.resultSpecies?.speciesKey, isDiscovered) {
        mutableStateOf(
            when {
                previewRecipe == null -> ""
                isDiscovered -> previewRecipe.resultSpecies.defaultHatchedName
                else -> "Mystery Egg"
            }
        )
    }
    LaunchedEffect(previewRecipe?.resultSpecies?.speciesKey, isDiscovered) {
        if (previewRecipe != null && draftName.isBlank()) {
            draftName = if (isDiscovered) previewRecipe.resultSpecies.defaultHatchedName else "Mystery Egg"
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "✨ Adult Fusion Altar",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = KinhearthPalette.HearthAmber,
            )
            Text(
                text = "Choose two resting Sanctuary Adults (Lv. 20+) to merge. Slot 1 (Primary) + Slot 2 (Secondary) order determines Dual-Element hybrids!",
                style = MaterialTheme.typography.bodySmall,
                color = KinhearthPalette.MutedSage,
            )

            Text(
                text = "1. Primary Parent (Slot 1 Element)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = KinhearthPalette.MossGreen,
            )
            eligibleAdults.forEach { entry ->
                FusionCandidateRow(
                    entry = entry,
                    isSelected = entry.pet.id == selectedAId,
                    isDisabled = entry.pet.id == selectedBId,
                    onClick = { selectedAId = entry.pet.id },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "2. Secondary Parent (Slot 2 Element)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = KinhearthPalette.MossGreen,
                )
                if (selectedAId != null && selectedBId != null) {
                    TextButton(
                        onClick = {
                            val prevA = selectedAId
                            selectedAId = selectedBId
                            selectedBId = prevA
                        },
                        enabled = !isBusy,
                    ) {
                        Text("⇄ Swap Order")
                    }
                }
            }
            eligibleAdults.forEach { entry ->
                FusionCandidateRow(
                    entry = entry,
                    isSelected = entry.pet.id == selectedBId,
                    isDisabled = entry.pet.id == selectedAId,
                    onClick = { selectedBId = entry.pet.id },
                )
            }

            if (previewRecipe != null && petA != null && petB != null) {
                val fusionCosts = PetFusionCatalog.fusionCost(previewRecipe.resultSpecies.rarity)
                val canAffordFusion = personalInventory.canAffordItems(fusionCosts)
                val costText = fusionCosts.entries.joinToString(" • ") { (itemId, qty) ->
                    "${personalInventory.quantityOf(itemId)}/$qty ${ItemDisplayResolver.resolve(itemId).displayName}"
                }
                FusionResultPreviewCard(
                    recipe = previewRecipe,
                    isDiscovered = isDiscovered,
                    inheritedTraitKeys = PetFusionCatalog.inheritTraits(petA.pet, petB.pet),
                )

                Text(
                    text = "Fusion Ritual Cost: $costText",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (canAffordFusion) KinhearthPalette.MossGreen else KinhearthPalette.ErrorCrimson,
                )

                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    label = { Text("Hybrid Egg Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else if (validation is PetFusionValidation.Invalid) {
                Text(
                    text = validation.reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = KinhearthPalette.ErrorCrimson,
                )
            }

            val canAffordSelectedFusion = previewRecipe == null ||
                personalInventory.canAffordItems(PetFusionCatalog.fusionCost(previewRecipe.resultSpecies.rarity))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isBusy,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        if (petA != null && petB != null && previewRecipe != null) {
                            onFusePets(petA.pet.id, petB.pet.id, draftName)
                            onDismiss()
                        }
                    },
                    enabled = !isBusy && previewRecipe != null && canAffordSelectedFusion && draftName.trim().isNotBlank(),
                    modifier = Modifier.weight(1.4f),
                ) {
                    Text("Fuse Adults")
                }
            }

            Spacer(Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FusionResultPreviewCard(
    recipe: PetFusionRecipe,
    isDiscovered: Boolean,
    inheritedTraitKeys: List<String>,
) {
    val hybrid = recipe.resultSpecies
    val eggSpec = hybrid.spriteForStage(PetStage.EGG).let { spec ->
        if (SpriteRegistry.hasAsset(spec.resourceKey)) spec else PetSpeciesCatalog.BramblePup.spriteForStage(PetStage.EGG)
    }
    val elemBadges = hybrid.elements.joinToString(" + ") { "${it.icon} ${it.displayName}" }
    val inheritedTraits = inheritedTraitKeys.mapNotNull { PetTraitCatalog.byKey(it) }

    Surface(
        color = if (isDiscovered) KinhearthPalette.MossGreenDark else Color(0xFF1F1B2E),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            1.4.dp,
            if (isDiscovered) KinhearthPalette.MossGreen else KinhearthPalette.HearthAmber,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0E1813)),
                    contentAlignment = Alignment.Center,
                ) {
                    SpriteStripAnimator(
                        spec = eggSpec,
                        fallbackTint = if (isDiscovered) hybrid.element.badgeColor() else Color(0xFF1A2220),
                        fallbackBadgeText = if (isDiscovered) hybrid.displayName.take(3).uppercase() else "???",
                        colorFilter = if (isDiscovered) null else ColorFilter.tint(Color(0xFF0A120E), BlendMode.SrcIn),
                        contentDescription = if (isDiscovered) "${hybrid.displayName} Egg" else "Mystery Hybrid Egg",
                        modifier = Modifier
                            .size(52.dp)
                            .padding(2.dp),
                    )
                    if (!isDiscovered) {
                        Text(
                            text = "???",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = KinhearthPalette.HearthAmber,
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (!isDiscovered) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "??? Mystery Egg",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = KinhearthPalette.Parchment,
                            )
                            Surface(
                                color = KinhearthPalette.HearthAmber,
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    text = "New Discovery!",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = KinhearthPalette.DeepForestBg,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "${hybrid.displayName} Egg (${hybrid.rarity.displayName})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = KinhearthPalette.HearthAmber,
                        )
                    }

                    Text(
                        text = "$elemBadges • ${hybrid.rarity.displayName} (${hybrid.rarity.hatchSteps} steps)",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.MossGreen,
                    )

                    if (isDiscovered) {
                        Text(
                            text = hybrid.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = KinhearthPalette.Parchment,
                        )
                    } else {
                        Text(
                            text = "Undiscovered species! Hatch this egg to reveal its form and unlock it in your Tribe Fusion Codex.",
                            style = MaterialTheme.typography.bodySmall,
                            color = KinhearthPalette.MutedSage,
                        )
                    }
                }
            }

            if (inheritedTraits.isNotEmpty()) {
                Text(
                    text = "Inherited Passive Traits:",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = KinhearthPalette.HearthAmber,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    inheritedTraits.forEach { trait ->
                        Surface(
                            color = KinhearthPalette.CardElevated,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = "${trait.displayName}: ${trait.description}",
                                style = MaterialTheme.typography.labelSmall,
                                color = KinhearthPalette.Parchment,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            Text(
                text = "Note: Both chosen Adults will merge into this ${hybrid.rarity.hatchSteps}-step Hybrid Egg.",
                style = MaterialTheme.typography.labelSmall,
                color = KinhearthPalette.SunberryCoral,
            )
        }
    }
}

@Composable
private fun FusionCandidateRow(
    entry: TribePetWithCustody,
    isSelected: Boolean,
    isDisabled: Boolean,
    onClick: () -> Unit,
) {
    val pet = entry.pet
    val elementsText = pet.speciesInfo.elements.joinToString("/") { "${it.icon} ${it.displayName}" }
    val traitNames = pet.unlockedTraits.take(2).joinToString(" • ") { it.displayName }
    Surface(
        color = when {
            isSelected -> KinhearthPalette.HearthAmberDark
            isDisabled -> KinhearthPalette.CardPine
            else -> KinhearthPalette.CardElevated
        },
        shape = RoundedCornerShape(12.dp),
        border = if (isSelected) BorderStroke(1.5.dp, KinhearthPalette.HearthAmber) else null,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isDisabled, onClick = onClick),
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
                    text = "${pet.name} (${pet.speciesInfo.displayName} • Lv. ${pet.level})",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDisabled) KinhearthPalette.MutedSage else KinhearthPalette.Parchment,
                )
                Text(
                    text = "$elementsText • ${pet.speciesInfo.rarity.displayName}${if (traitNames.isNotEmpty()) " • $traitNames" else ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = KinhearthPalette.MutedSage,
                )
            }
            Text(
                text = when {
                    isSelected -> "Selected"
                    isDisabled -> "In Other Slot"
                    else -> "Select"
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) KinhearthPalette.HearthAmber else KinhearthPalette.MossGreen,
            )
        }
    }
}
