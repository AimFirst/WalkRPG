package com.aimfirststudios.walkrpg.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.domain.engine.ExpeditionResolver
import com.aimfirststudios.walkrpg.domain.engine.PetProgression
import com.aimfirststudios.walkrpg.domain.model.ExpeditionDuration
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.HexCoordinate
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetCustodyRole
import com.aimfirststudios.walkrpg.domain.model.PetExpedition
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.TribeBuildingsMap
import com.aimfirststudios.walkrpg.domain.model.TribePetWithCustody
import com.aimfirststudios.walkrpg.presentation.KinhearthViewModel
import com.aimfirststudios.walkrpg.ui.components.PetAvatarCanvas
import com.aimfirststudios.walkrpg.ui.components.PetFusionAltarCard
import com.aimfirststudios.walkrpg.ui.components.PetFusionBottomSheet
import com.aimfirststudios.walkrpg.ui.components.badgeColor
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.catalog.BuildingCatalog
import com.kinhearth.domain.catalog.BuildingType
import com.kinhearth.domain.catalog.ConsumableCatalog
import com.kinhearth.domain.catalog.CraftingCalculator
import kotlin.math.roundToInt
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalTime::class)
@Composable
fun SanctuaryScreen(
    player: Player,
    tribePets: List<TribePetWithCustody>,
    exploredHexes: List<ExploredHex>,
    activeExpeditions: List<PetExpedition>,
    personalInventory: InventoryMap,
    tribeBuildings: TribeBuildingsMap,
    isLocalSandboxMode: Boolean,
    isBusy: Boolean,
    onEquipPet: (String) -> Unit,
    onReturnPartnerPet: () -> Unit,
    onRenamePet: (String, String) -> Unit,
    onFeedTreat: (String, String) -> Unit,
    onAdoptEgg: () -> Unit,
    onDispatchExpedition: (String, HexCoordinate, ExpeditionDuration) -> Unit,
    onClaimExpedition: (String) -> Unit,
    onFastForwardSandboxExpedition: (String) -> Unit,
    onFusePets: (String, String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var renamingPet by remember { mutableStateOf<Pet?>(null) }
    var dispatchTargetPet by remember { mutableStateOf<Pet?>(null) }
    var showFusionSheet by remember { mutableStateOf(false) }
    var nowEpochMillis by remember { mutableLongStateOf(Clock.System.now().toEpochMilliseconds()) }

    LaunchedEffect(activeExpeditions) {
        nowEpochMillis = Clock.System.now().toEpochMilliseconds()
        while (activeExpeditions.any { !it.isReadyAt(nowEpochMillis) }) {
            delay(1_000L)
            nowEpochMillis = Clock.System.now().toEpochMilliseconds()
        }
    }

    val sanctuaryLv = tribeBuildings.levelOf(BuildingType.PET_SANCTUARY)
    val hatchBonusPct = (BuildingCatalog.petSanctuaryHatchSpeedPct(sanctuaryLv) * 100.0).roundToInt()
    val bondBonusPct = (BuildingCatalog.petSanctuaryBondXpPct(sanctuaryLv) * 100.0).roundToInt()

    val incubatorEntries = tribePets.filter { it.pet.isEgg }
    val hatchedEntries = tribePets.filter { !it.pet.isEgg }
    val wildExploredHexes = exploredHexes.filter { !it.isCitadel }
    val availableTreats = ConsumableCatalog.allTreats.filter { personalInventory.quantityOf(it.id) > 0L }
    val sunberriesHave = personalInventory.quantityOf(ItemKey.SUNBERRY)
    val canAdoptEgg = sunberriesHave >= KinhearthViewModel.EGG_ADOPTION_SUNBERRY_COST

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Sanctuary Header Summary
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
                    Column {
                        Text(
                            text = "Tribe Pet Sanctuary",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = KinhearthPalette.MossGreen,
                        )
                        Text(
                            text = "Sanctuary Lv. $sanctuaryLv • +$hatchBonusPct% Hatch Speed • +$bondBonusPct% Bond XP",
                            style = MaterialTheme.typography.labelSmall,
                            color = KinhearthPalette.MutedSage,
                        )
                    }
                    Surface(
                        color = KinhearthPalette.HearthAmberDark,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(
                            text = "${tribePets.size} Companions",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = KinhearthPalette.HearthAmber,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
                Text(
                    text = "Match a companion's element to a hex biome on passive expeditions for +30% bonus loot!",
                    style = MaterialTheme.typography.bodySmall,
                    color = KinhearthPalette.Parchment,
                )
            }
        }

        // Active Sanctuary Expeditions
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
                Text(
                    text = "Active Expeditions (${activeExpeditions.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = KinhearthPalette.HearthAmber,
                )
                if (activeExpeditions.isEmpty()) {
                    Text(
                        text = "No pets are out scouting right now. Dispatch any resting Sanctuary companion below for couch-mode loot!",
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.MutedSage,
                    )
                } else {
                    activeExpeditions.forEach { expedition ->
                        val pet = tribePets.firstOrNull { it.pet.id == expedition.petId }?.pet
                        val targetHex = exploredHexes.firstOrNull { it.coordinate == expedition.targetCoordinate }
                        val isReady = expedition.isReadyAt(nowEpochMillis)
                        val remainingSec = expedition.remainingSecondsAt(nowEpochMillis)
                        val progress = expedition.progressAt(nowEpochMillis)
                        val elementMatched = pet != null && targetHex != null &&
                            ExpeditionResolver.isElementMatched(pet, targetHex.biome)

                        Surface(
                            color = KinhearthPalette.CardElevated,
                            shape = RoundedCornerShape(14.dp),
                            border = if (isReady) BorderStroke(1.5.dp, KinhearthPalette.MossGreen) else null,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${pet?.element?.icon ?: "🐾"} ${pet?.name ?: "Companion"} -> ${targetHex?.displayTitle ?: expedition.targetCoordinate.label()}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = if (elementMatched) "+30% Element Match Active" else "${expedition.durationHours}h Expedition",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (elementMatched) KinhearthPalette.MossGreen else KinhearthPalette.MutedSage,
                                        )
                                    }
                                    Text(
                                        text = if (isReady) "Complete!" else CraftingCalculator.formatCountdown(remainingSec),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isReady) KinhearthPalette.MossGreen else KinhearthPalette.HearthAmber,
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp),
                                    color = if (isReady) KinhearthPalette.MossGreen else KinhearthPalette.HearthAmber,
                                    trackColor = KinhearthPalette.CardPine,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Button(
                                        onClick = { onClaimExpedition(expedition.id) },
                                        enabled = !isBusy && isReady,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(if (isReady) "Claim Expedition" else "Scouting...")
                                    }
                                    if (isLocalSandboxMode && !isReady) {
                                        OutlinedButton(
                                            onClick = { onFastForwardSandboxExpedition(expedition.id) },
                                            enabled = !isBusy,
                                        ) {
                                            Text("Finish Now")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Shared Incubator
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Shared Incubator (${incubatorEntries.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = KinhearthPalette.MossGreen,
                        )
                        Text(
                            text = "Every Tribe member's steps warm Incubator eggs together.",
                            style = MaterialTheme.typography.labelSmall,
                            color = KinhearthPalette.MutedSage,
                        )
                    }
                    OutlinedButton(
                        onClick = onAdoptEgg,
                        enabled = !isBusy && canAdoptEgg,
                    ) {
                        Text("Adopt Egg (${KinhearthViewModel.EGG_ADOPTION_SUNBERRY_COST} 🍓)")
                    }
                }

                if (incubatorEntries.isEmpty()) {
                    Text(
                        text = "No eggs currently incubating. Adopt a new elemental Mystery Egg using Sunberries!",
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.MutedSage,
                    )
                } else {
                    incubatorEntries.forEach { entry ->
                        val egg = entry.pet
                        val equippedByMe = entry.isEquippedBy(player.id)
                        val hatchTarget = PetProgression.eggHatchTargetSteps(egg).toFloat()
                        val hatchedFraction = (
                            (hatchTarget - egg.hatchStepsRemaining.toFloat()) /
                                hatchTarget
                            ).coerceIn(0f, 1f)
                        val elementSummary = egg.speciesInfo.elements.joinToString(" / ") {
                            "${it.icon} ${it.displayName}"
                        }
                        val hybridTag = if (egg.speciesInfo.isHybrid) " • Hybrid" else ""

                        Surface(
                            color = KinhearthPalette.CardElevated,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PetAvatarCanvas(pet = egg)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "${egg.speciesInfo.displayName} Egg ($elementSummary$hybridTag)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "${egg.hatchStepsRemaining} steps remaining",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KinhearthPalette.MutedSage,
                                    )
                                    LinearProgressIndicator(
                                        progress = { hatchedFraction },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp),
                                        color = KinhearthPalette.MossGreen,
                                        trackColor = KinhearthPalette.CardPine,
                                    )
                                }
                                if (equippedByMe) {
                                    OutlinedButton(onClick = onReturnPartnerPet, enabled = !isBusy) {
                                        Text("Rest")
                                    }
                                } else {
                                    Button(
                                        onClick = { onEquipPet(egg.id) },
                                        enabled = !isBusy && entry.isAvailableInSanctuary,
                                    ) {
                                        Text(if (entry.isAvailableInSanctuary) "Walk" else "Busy")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Guardian Fusion Altar
        PetFusionAltarCard(
            tribePets = tribePets,
            isBusy = isBusy,
            onOpenFusionAltar = { showFusionSheet = true },
        )

        // Hatched Tribe Companions (Active Partner & Sanctuary Roster)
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
                Text(
                    text = "Active Partners & Sanctuary (${hatchedEntries.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = KinhearthPalette.HearthAmber,
                )

                if (hatchedEntries.isEmpty()) {
                    Text(
                        text = "Hatch an egg in the Shared Incubator to unlock feeding, renaming, and passive expeditions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.MutedSage,
                    )
                } else {
                    hatchedEntries.forEach { entry ->
                        val pet = entry.pet
                        val equippedByMe = entry.isEquippedBy(player.id)
                        val inSanctuary = entry.isAvailableInSanctuary
                        val onExpedition = entry.isOnExpedition

                        Surface(
                            color = KinhearthPalette.CardElevated,
                            shape = RoundedCornerShape(16.dp),
                            border = if (equippedByMe) BorderStroke(1.5.dp, KinhearthPalette.HearthAmber) else null,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    PetAvatarCanvas(pet = pet)
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = pet.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Surface(
                                                color = pet.element.badgeColor().copy(alpha = 0.25f),
                                                shape = RoundedCornerShape(8.dp),
                                            ) {
                                                val badgeElements = pet.speciesInfo.elements.joinToString(" / ") {
                                                    "${it.icon} ${it.displayName}"
                                                }
                                                val hybridSuffix = if (pet.speciesInfo.isHybrid) " • Hybrid" else ""
                                                Text(
                                                    text = "$badgeElements$hybridSuffix",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = KinhearthPalette.Parchment,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${pet.speciesInfo.displayName} • ${pet.stage.displayName} • Bond Lv. ${PetProgression.bondLevel(pet.bondXp)} (${pet.bondXp} XP)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = KinhearthPalette.MutedSage,
                                        )
                                        val custodyLabel = when {
                                            equippedByMe -> "Active Partner (Walking with you)"
                                            onExpedition -> "Out on Sanctuary Expedition"
                                            inSanctuary -> "Resting in Sanctuary"
                                            entry.custody.role == PetCustodyRole.ACTIVE_PARTNER -> "Walking with a Tribe member"
                                            else -> "Busy"
                                        }
                                        Text(
                                            text = custodyLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (equippedByMe) KinhearthPalette.HearthAmber else KinhearthPalette.MossGreen,
                                        )
                                    }
                                }

                                // Primary Sanctuary Actions: Rename / Swap Partner / Expedition
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = { renamingPet = pet },
                                        enabled = !isBusy,
                                    ) {
                                        Text("Rename")
                                    }

                                    if (equippedByMe) {
                                        OutlinedButton(
                                            onClick = onReturnPartnerPet,
                                            enabled = !isBusy,
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Text("Rest in Sanctuary")
                                        }
                                    } else {
                                        Button(
                                            onClick = { onEquipPet(pet.id) },
                                            enabled = !isBusy && inSanctuary,
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Text(if (inSanctuary) "Set Partner" else "Busy")
                                        }
                                    }

                                    Button(
                                        onClick = { dispatchTargetPet = pet },
                                        enabled = !isBusy && inSanctuary && wildExploredHexes.isNotEmpty(),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = KinhearthPalette.MossGreenDark,
                                            contentColor = KinhearthPalette.MossGreen,
                                        ),
                                    ) {
                                        Text("Expedition")
                                    }
                                }

                                // Feed Treats directly in Sanctuary
                                if (!onExpedition && availableTreats.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        availableTreats.take(2).forEach { treat ->
                                            val count = personalInventory.quantityOf(treat.id)
                                            OutlinedButton(
                                                onClick = { onFeedTreat(pet.id, treat.id) },
                                                enabled = !isBusy && count > 0L,
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Text("Feed ${treat.displayName} ($count)")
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

        Spacer(Modifier.height(12.dp))
    }

    // Rename Dialog
    renamingPet?.let { pet ->
        var draftName by remember(pet.id) { mutableStateOf(pet.name) }
        AlertDialog(
            onDismissRequest = { renamingPet = null },
            title = { Text("Rename ${pet.species}") },
            text = {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    label = { Text("Companion Name") },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenamePet(pet.id, draftName)
                        renamingPet = null
                    },
                    enabled = draftName.trim().isNotBlank(),
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingPet = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    // Expedition Dispatch Bottom Sheet
    dispatchTargetPet?.let { pet ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var selectedHex by remember(pet.id) {
            mutableStateOf(
                wildExploredHexes.firstOrNull {
                    ExpeditionResolver.isElementMatched(pet, it.biome)
                } ?: wildExploredHexes.firstOrNull()
            )
        }
        var selectedDuration by remember(pet.id) { mutableStateOf(ExpeditionDuration.TWO_HOURS) }

        ModalBottomSheet(
            onDismissRequest = { dispatchTargetPet = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Dispatch ${pet.element.icon} ${pet.name} (${pet.element.displayName})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = KinhearthPalette.HearthAmber,
                )
                Text(
                    text = "Choose an unlocked hex and expedition length. Element-matched hexes grant +30% bonus loot!",
                    style = MaterialTheme.typography.bodySmall,
                    color = KinhearthPalette.MutedSage,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExpeditionDuration.entries.forEach { duration ->
                        FilterChip(
                            selected = selectedDuration == duration,
                            onClick = { selectedDuration = duration },
                            label = { Text(duration.label) },
                        )
                    }
                }

                wildExploredHexes.forEach { hex ->
                    val isMatched = ExpeditionResolver.isElementMatched(pet, hex.biome)
                    val isSelected = selectedHex?.coordinate == hex.coordinate
                    Surface(
                        color = if (isSelected) KinhearthPalette.MossGreenDark else KinhearthPalette.CardElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = if (isSelected) BorderStroke(1.5.dp, KinhearthPalette.MossGreen) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedHex = hex },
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
                                    text = "${hex.displayTitle} ${hex.coordinate.label()}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "Favors: ${hex.biome.favoredElement?.icon ?: ""} ${hex.biome.favoredElement?.displayName ?: "Any"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KinhearthPalette.MutedSage,
                                )
                            }
                            if (isMatched) {
                                Surface(
                                    color = KinhearthPalette.HearthAmberDark,
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Text(
                                        text = "+30% Match!",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = KinhearthPalette.HearthAmber,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                selectedHex?.let { target ->
                    val preview = ExpeditionResolver.previewEstimatedYield(
                        pet = pet,
                        targetHex = target,
                        duration = selectedDuration,
                        sanctuaryLevel = sanctuaryLv,
                    )
                    Surface(
                        color = KinhearthPalette.CardElevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "Estimated Haul: ~${preview.estimatedTotalLoot} materials • +${preview.estimatedBondXp} Bond XP • +${preview.estimatedBeastTamingXp} Beast-Taming XP",
                                style = MaterialTheme.typography.labelMedium,
                                color = KinhearthPalette.MossGreen,
                            )
                        }
                    }
                    Button(
                        onClick = {
                            onDispatchExpedition(pet.id, target.coordinate, selectedDuration)
                            dispatchTargetPet = null
                        },
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Send on ${selectedDuration.label} Expedition")
                    }
                }

                Spacer(Modifier.height(14.dp))
            }
        }
    }

    if (showFusionSheet) {
        val eligibleGuardians = tribePets.filter {
            it.isAvailableInSanctuary && it.pet.stage == PetStage.GUARDIAN
        }
        PetFusionBottomSheet(
            eligibleGuardians = eligibleGuardians,
            isBusy = isBusy,
            onDismiss = { showFusionSheet = false },
            onFusePets = onFusePets,
        )
    }
}
