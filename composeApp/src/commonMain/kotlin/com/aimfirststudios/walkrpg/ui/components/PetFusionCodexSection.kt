package com.aimfirststudios.walkrpg.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.TribeFusionCodexEntry
import com.aimfirststudios.walkrpg.domain.model.TribePetWithCustody
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.catalog.CollectionLogCatalog
import com.kinhearth.domain.catalog.PetElement
import com.kinhearth.domain.catalog.PetFusionCatalog
import com.kinhearth.domain.catalog.PetRarity
import com.kinhearth.domain.catalog.PetSpeciesCatalog
import com.kinhearth.domain.catalog.PetSpeciesInfo
import com.kinhearth.ui.sprites.AscendedPetSpriteAnimator

private enum class CodexCategoryFilter(val label: String) {
    ALL("All (60)"),
    BASE("Base (5)"),
    DUAL("Dual (20)"),
    MYTHIC("Mythic (5)"),
    ASCENDED("Ascended (30)"),
}

private data class CodexDisplayItem(
    val species: PetSpeciesInfo,
    val isAscended: Boolean,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PetFusionCodexSection(
    tribePets: List<TribePetWithCustody>,
    fusionCodex: List<TribeFusionCodexEntry>,
    modifier: Modifier = Modifier,
) {
    var inspectedEntry by remember { mutableStateOf<CodexDisplayItem?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(CodexCategoryFilter.ALL) }
    var selectedElement by remember { mutableStateOf<PetElement?>(null) }

    val collectionSnap = remember(tribePets, fusionCodex) {
        CollectionLogCatalog.evaluate(
            tribePets = tribePets,
            fusionCodex = fusionCodex,
        )
    }
    val discoveredStandard = collectionSnap.discoveredStandardSpeciesKeys
    val discoveredAscended = collectionSnap.discoveredAscendedSpeciesKeys
    val codexBySpecies = remember(fusionCodex) {
        fusionCodex.associateBy { PetSpeciesCatalog.infoFor(it.resultSpecies).speciesKey }
    }
    val totalDiscovered = discoveredStandard.size + discoveredAscended.size
    val totalCodex = PetSpeciesCatalog.TOTAL_CODEX_ENTRIES

    val baseEntries = remember(selectedCategory, selectedElement, searchQuery) {
        val cleanQuery = searchQuery.trim().lowercase()
        val speciesPool = PetSpeciesCatalog.allSpecies.filter { species ->
            val elementOk = selectedElement == null || selectedElement in species.elements
            val categoryMatch = when (selectedCategory) {
                CodexCategoryFilter.ALL, CodexCategoryFilter.ASCENDED -> true
                CodexCategoryFilter.BASE -> species.rarity == PetRarity.COMMON
                CodexCategoryFilter.DUAL -> species.rarity == PetRarity.RARE
                CodexCategoryFilter.MYTHIC -> species.rarity == PetRarity.MYTHIC
            }
            val queryMatch = cleanQuery.isBlank() ||
                species.displayName.lowercase().contains(cleanQuery) ||
                species.elements.any { it.displayName.lowercase().contains(cleanQuery) } ||
                species.signatureTrait.displayName.lowercase().contains(cleanQuery) ||
                species.ascendedTrait.displayName.lowercase().contains(cleanQuery)
            elementOk && categoryMatch && queryMatch
        }
        when (selectedCategory) {
            CodexCategoryFilter.ASCENDED -> speciesPool.map { CodexDisplayItem(it, isAscended = true) }
            CodexCategoryFilter.BASE,
            CodexCategoryFilter.DUAL,
            CodexCategoryFilter.MYTHIC,
            -> speciesPool.map { CodexDisplayItem(it, isAscended = false) }
            CodexCategoryFilter.ALL -> speciesPool.flatMap {
                listOf(
                    CodexDisplayItem(it, isAscended = false),
                    CodexDisplayItem(it, isAscended = true),
                )
            }
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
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
                        text = "60-Entry Elemental Pet Codex",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.HearthAmber,
                    )
                    Text(
                        text = "${discoveredStandard.size}/30 Standard • ${discoveredAscended.size}/30 Ascended",
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.MossGreen,
                    )
                }
                Surface(
                    color = KinhearthPalette.CardElevated,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(
                        text = "$totalDiscovered / $totalCodex",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.Parchment,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            LinearProgressIndicator(
                progress = { (totalDiscovered.toFloat() / totalCodex.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp),
                color = KinhearthPalette.HearthAmber,
                trackColor = KinhearthPalette.CardElevated,
            )

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search species, element, or trait...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            // Category / Stage Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CodexCategoryFilter.entries.forEach { category ->
                    val selected = selectedCategory == category
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = category },
                        label = { Text(category.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KinhearthPalette.HearthAmberDark,
                            selectedLabelColor = KinhearthPalette.Parchment,
                        ),
                    )
                }
            }

            // Element Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = selectedElement == null,
                    onClick = { selectedElement = null },
                    label = { Text("All Elements") },
                )
                PetElement.entries.forEach { elem ->
                    val selected = selectedElement == elem
                    FilterChip(
                        selected = selected,
                        onClick = { selectedElement = if (selected) null else elem },
                        label = { Text("${elem.icon} ${elem.displayName}") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(elem.accentColorHex).copy(alpha = 0.25f),
                            selectedLabelColor = KinhearthPalette.Parchment,
                        ),
                    )
                }
            }

            if (baseEntries.isEmpty()) {
                Text(
                    text = "No Codex entries match your current filter.",
                    style = MaterialTheme.typography.bodySmall,
                    color = KinhearthPalette.MutedSage,
                )
            } else {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    maxItemsInEachRow = 2,
                ) {
                    baseEntries.forEach { entry ->
                        val isDiscovered = if (entry.isAscended) {
                            entry.species.speciesKey in discoveredAscended
                        } else {
                            entry.species.speciesKey in discoveredStandard
                        }
                        CodexEntryTile(
                            species = entry.species,
                            isAscended = entry.isAscended,
                            isDiscovered = isDiscovered,
                            onClick = { inspectedEntry = entry },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (baseEntries.size % 2 != 0) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }

    inspectedEntry?.let { entry ->
        val isDiscovered = if (entry.isAscended) {
            entry.species.speciesKey in discoveredAscended
        } else {
            entry.species.speciesKey in discoveredStandard
        }
        val recipe = PetFusionCatalog.recipeForResult(entry.species.speciesKey)
        CodexSpeciesDetailDialog(
            species = entry.species,
            isAscended = entry.isAscended,
            recipe = recipe,
            codexEntry = codexBySpecies[entry.species.speciesKey],
            isDiscovered = isDiscovered,
            onDismiss = { inspectedEntry = null },
        )
    }
}

@Composable
private fun CodexEntryTile(
    species: PetSpeciesInfo,
    isAscended: Boolean,
    isDiscovered: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rarityColor = if (isAscended) Color(0xFFFFD54F) else species.rarity.accentColor()
    val silhouetteMatrix = remember {
        ColorMatrix().apply { setToSaturation(0f) }
    }
    val title = if (isAscended) "👑 ${species.displayName}" else species.displayName
    val elementIcons = species.elements.joinToString("") { it.icon }

    Surface(
        color = if (isDiscovered) KinhearthPalette.CardElevated else Color(0xFF151E19),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = if (isDiscovered) 1.2.dp else 1.dp,
            color = if (isDiscovered) rarityColor.copy(alpha = 0.65f) else KinhearthPalette.CardPine,
        ),
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .background(Color(0xFF112019), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                AscendedPetSpriteAnimator(
                    species = species,
                    isAscended = isAscended && isDiscovered,
                    stage = PetStage.ADULT,
                    alpha = if (isDiscovered) 1f else 0.30f,
                    colorFilter = if (isDiscovered) null else ColorFilter.colorMatrix(silhouetteMatrix),
                    fallbackTint = rarityColor,
                    fallbackBadgeText = elementIcons,
                    modifier = Modifier.size(50.dp),
                    contentDescription = species.displayName,
                )
            }

            Text(
                text = if (isDiscovered) title else if (isAscended) "👑 ???" else "??? (${species.rarity.displayName})",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (isDiscovered) KinhearthPalette.Parchment else KinhearthPalette.MutedSage,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = buildString {
                    append(species.elements.joinToString(" + ") { "${it.icon} ${it.displayName}" })
                    if (isAscended) append(" • Ascended")
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (isDiscovered) rarityColor else KinhearthPalette.MutedSage,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CodexSpeciesDetailDialog(
    species: PetSpeciesInfo,
    isAscended: Boolean,
    recipe: com.kinhearth.domain.catalog.PetFusionRecipe?,
    codexEntry: TribeFusionCodexEntry?,
    isDiscovered: Boolean,
    onDismiss: () -> Unit,
) {
    val lvl50Stats = species.statsAtLevel(level = 50, isAscended = isAscended)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AscendedPetSpriteAnimator(
                    species = species,
                    isAscended = isAscended,
                    stage = PetStage.ADULT,
                    alpha = if (isDiscovered) 1f else 0.45f,
                    modifier = Modifier.size(52.dp),
                )
                Column {
                    Text(
                        text = buildString {
                            if (isAscended) append("👑 ")
                            append(if (isDiscovered) species.displayName else "Undiscovered ${species.rarity.displayName}")
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isAscended) Color(0xFFFFD54F) else KinhearthPalette.HearthAmber,
                    )
                    Text(
                        text = "${species.rarity.displayName} • ${species.elements.joinToString(" + ") { "${it.icon} ${it.displayName}" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.MossGreen,
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = species.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = KinhearthPalette.Parchment,
                )
                Text(
                    text = "Signature Trait: ${species.signatureTrait.displayName} — ${species.signatureTrait.description}",
                    style = MaterialTheme.typography.bodySmall,
                    color = KinhearthPalette.HearthAmber,
                )
                if (isAscended) {
                    Text(
                        text = "👑 Ascended Passive (+50% ${species.primaryStat.label}): ${species.ascendedTrait.displayName} — ${species.ascendedTrait.description}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFFFD54F),
                    )
                    Text(
                        text = "Requires: Adult Lv.50 Max Bond + Starlight Shards & Elemental Essence",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.SunberryCoral,
                    )
                }
                Text(
                    text = "Lv.50 Stats${if (isAscended) " (Ascended)" else ""}: Might ${lvl50Stats.might} • Forage ${lvl50Stats.foraging} • Spirit ${lvl50Stats.spirit}",
                    style = MaterialTheme.typography.labelSmall,
                    color = KinhearthPalette.MutedSage,
                )
                if (recipe != null) {
                    Text(
                        text = if (recipe.requiresExactSpeciesPair) {
                            "Tri-Element Fusion: ${recipe.parentA.displayName} + ${recipe.parentB.displayName} (Adults)"
                        } else {
                            "Ordered Fusion: Slot 1 (${recipe.elementA.displayName}) + Slot 2 (${recipe.elementB.displayName})"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.MossGreen,
                    )
                } else {
                    Text(
                        text = "How to Obtain: Hatch wild ${species.element.displayName} Eggs across exploring tiers.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.MossGreen,
                    )
                }
                codexEntry?.let { entry ->
                    Text(
                        text = "Unlocked via ${PetSpeciesCatalog.infoFor(entry.parentASpecies).displayName} + ${PetSpeciesCatalog.infoFor(entry.parentBSpecies).displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.MutedSage,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}

private fun PetRarity.accentColor(): Color = when (this) {
    PetRarity.COMMON -> KinhearthPalette.MossGreen
    PetRarity.RARE -> KinhearthPalette.HearthAmber
    PetRarity.MYTHIC -> Color(0xFFD5A6FF)
}
