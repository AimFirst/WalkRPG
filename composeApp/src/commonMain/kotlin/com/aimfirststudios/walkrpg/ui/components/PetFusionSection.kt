package com.aimfirststudios.walkrpg.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.TribePetWithCustody
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.catalog.PetFusionCatalog
import com.kinhearth.domain.catalog.PetFusionValidation

@Composable
fun PetFusionAltarCard(
    tribePets: List<TribePetWithCustody>,
    isBusy: Boolean,
    onOpenFusionAltar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val eligibleGuardians = tribePets.filter {
        it.isAvailableInSanctuary && it.pet.stage == PetStage.GUARDIAN
    }
    val readyToFuse = eligibleGuardians.size >= 2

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
                        text = "✨ Guardian Fusion Altar",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.HearthAmber,
                    )
                    Text(
                        text = "Fuse two Sanctuary Guardians (3,000+ Bond XP) into a rare dual-element hybrid egg.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.MutedSage,
                    )
                }
                Surface(
                    color = if (readyToFuse) KinhearthPalette.MossGreenDark else KinhearthPalette.CardElevated,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(
                        text = "${eligibleGuardians.size} Ready",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (readyToFuse) KinhearthPalette.MossGreen else KinhearthPalette.MutedSage,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            Text(
                text = "Discoveries: 🔥+🪨 Magma Drake • 🌿+❄️ Rime Stag • 🔥+✨ Solar Phoenix • ❄️+✨ Aurora Owl",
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
                        "Need 2 Resting Sanctuary Guardians (${eligibleGuardians.size}/2)"
                    },
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PetFusionBottomSheet(
    eligibleGuardians: List<TribePetWithCustody>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onFusePets: (petAId: String, petBId: String, customName: String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedAId by remember(eligibleGuardians) {
        mutableStateOf(eligibleGuardians.getOrNull(0)?.pet?.id)
    }
    var selectedBId by remember(eligibleGuardians) {
        mutableStateOf(eligibleGuardians.getOrNull(1)?.pet?.id)
    }

    val petA = eligibleGuardians.firstOrNull { it.pet.id == selectedAId }
    val petB = eligibleGuardians.firstOrNull { it.pet.id == selectedBId }
    val validation = if (petA != null && petB != null) {
        PetFusionCatalog.validateFusion(petA, petB)
    } else {
        PetFusionValidation.Invalid("Select two distinct Sanctuary Guardians.")
    }
    val previewRecipe = (validation as? PetFusionValidation.Valid)?.recipe

    var draftName by remember(previewRecipe?.resultSpecies?.speciesKey) {
        mutableStateOf(previewRecipe?.resultSpecies?.defaultHatchedName.orEmpty())
    }
    LaunchedEffect(previewRecipe?.resultSpecies?.speciesKey) {
        if (previewRecipe != null && draftName.isBlank()) {
            draftName = previewRecipe.resultSpecies.defaultHatchedName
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
                text = "✨ Guardian Fusion Altar",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = KinhearthPalette.HearthAmber,
            )
            Text(
                text = "Choose two resting Sanctuary Guardians to merge into a dual-element Hybrid Egg in the Shared Incubator.",
                style = MaterialTheme.typography.bodySmall,
                color = KinhearthPalette.MutedSage,
            )

            Text(
                text = "First Guardian",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = KinhearthPalette.MossGreen,
            )
            eligibleGuardians.forEach { entry ->
                val isSelected = entry.pet.id == selectedAId
                val isTakenByB = entry.pet.id == selectedBId
                FusionCandidateRow(
                    entry = entry,
                    isSelected = isSelected,
                    isDisabled = isTakenByB,
                    onClick = { selectedAId = entry.pet.id },
                )
            }

            Text(
                text = "Second Guardian",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = KinhearthPalette.MossGreen,
            )
            eligibleGuardians.forEach { entry ->
                val isSelected = entry.pet.id == selectedBId
                val isTakenByA = entry.pet.id == selectedAId
                FusionCandidateRow(
                    entry = entry,
                    isSelected = isSelected,
                    isDisabled = isTakenByA,
                    onClick = { selectedBId = entry.pet.id },
                )
            }

            if (previewRecipe != null) {
                val hybrid = previewRecipe.resultSpecies
                Surface(
                    color = KinhearthPalette.MossGreenDark,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, KinhearthPalette.MossGreen),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "Hybrid Preview: ${hybrid.displayName} Egg",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = KinhearthPalette.HearthAmber,
                        )
                        val elemBadges = hybrid.elements.joinToString(" + ") { "${it.icon} ${it.displayName}" }
                        Text(
                            text = "Dual Affinity: $elemBadges • Matches BOTH biomes on expeditions!",
                            style = MaterialTheme.typography.labelSmall,
                            color = KinhearthPalette.MossGreen,
                        )
                        Text(
                            text = hybrid.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = KinhearthPalette.Parchment,
                        )
                        Text(
                            text = "Note: Both chosen Guardians will merge into this 3,000-step Hybrid Egg.",
                            style = MaterialTheme.typography.labelSmall,
                            color = KinhearthPalette.SunberryCoral,
                        )
                    }
                }

                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    label = { Text("Hybrid Companion Name") },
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
                    enabled = !isBusy && previewRecipe != null && draftName.trim().isNotBlank(),
                    modifier = Modifier.weight(1.4f),
                ) {
                    Text("Fuse Guardians")
                }
            }

            Spacer(Modifier.height(14.dp))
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
                    text = "${pet.name} (${pet.speciesInfo.displayName})",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDisabled) KinhearthPalette.MutedSage else KinhearthPalette.Parchment,
                )
                Text(
                    text = "$elementsText • ${pet.bondXp} Bond XP",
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
