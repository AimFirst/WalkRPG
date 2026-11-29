package com.aimfirststudios.walkrpg.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.domain.model.TribeFusionCodexEntry
import com.aimfirststudios.walkrpg.domain.model.TribePetWithCustody
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.catalog.PetFusionCatalog
import com.kinhearth.domain.catalog.PetRarity
import com.kinhearth.domain.catalog.PetSpeciesCatalog
import com.kinhearth.domain.catalog.PetSpeciesInfo
import com.kinhearth.ui.sprites.SpriteRegistry
import com.kinhearth.ui.sprites.SpriteSpec
import com.kinhearth.ui.sprites.SpriteStripAnimator

@Composable
fun PetFusionCodexSection(
    tribePets: List<TribePetWithCustody>,
    fusionCodex: List<TribeFusionCodexEntry>,
    modifier: Modifier = Modifier,
) {
    var inspectedSpecies by remember { mutableStateOf<PetSpeciesInfo?>(null) }

    val codexBySpecies = remember(fusionCodex) {
        fusionCodex.associateBy { PetSpeciesCatalog.infoFor(it.resultSpecies).speciesKey }
    }
    val ownedHatchedKeys = remember(tribePets) {
        tribePets.filter { !it.pet.isEgg }.map { it.pet.speciesInfo.speciesKey }.toSet()
    }
    val discoveredKeys = remember(codexBySpecies, ownedHatchedKeys) {
        buildSet {
            addAll(codexBySpecies.keys)
            addAll(ownedHatchedKeys)
        }
    }
    val allSpecies = PetSpeciesCatalog.allSpecies
    val discoveredCount = allSpecies.count { it.speciesKey in discoveredKeys }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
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
                    Text(
                        text = "Tribe Fusion Codex",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.HearthAmber,
                    )
                    Text(
                        text = "$discoveredCount / ${allSpecies.size} Discovered",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.MossGreen,
                    )
                }
                LinearProgressIndicator(
                    progress = { (discoveredCount.toFloat() / allSpecies.size.toFloat()).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp),
                    color = KinhearthPalette.HearthAmber,
                    trackColor = KinhearthPalette.CardElevated,
                )
                Text(
                    text = "Hatch starters or fuse Adult pairs at the Altar to unlock all 14 species, stats, and parent recipes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = KinhearthPalette.MutedSage,
                )
            }
        }

        allSpecies.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                pair.forEach { species ->
                    val isDiscovered = species.speciesKey in discoveredKeys
                    CodexSpeciesCard(
                        species = species,
                        isDiscovered = isDiscovered,
                        onClick = { inspectedSpecies = species },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) {
                    Box(modifier = Modifier.weight(1f))
                }
            }
        }
    }

    inspectedSpecies?.let { species ->
        val isDiscovered = species.speciesKey in discoveredKeys
        val codexEntry = codexBySpecies[species.speciesKey]
        CodexSpeciesDetailDialog(
            species = species,
            isDiscovered = isDiscovered,
            codexEntry = codexEntry,
            onDismiss = { inspectedSpecies = null },
        )
    }
}

@Composable
private fun CodexSpeciesCard(
    species: PetSpeciesInfo,
    isDiscovered: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rarityColor = rarityBadgeColor(species.rarity)
    val elementsLabel = species.elements.joinToString(" ") { it.icon }
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isDiscovered) KinhearthPalette.CardElevated else Color(0xFF151E19),
        ),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.dp,
            if (isDiscovered) rarityColor.copy(alpha = 0.55f) else KinhearthPalette.CardPine,
        ),
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = rarityColor.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text(
                        text = species.rarity.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = rarityColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                Text(
                    text = elementsLabel,
                    style = MaterialTheme.typography.labelMedium,
                )
            }

            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0E1813)),
                contentAlignment = Alignment.Center,
            ) {
                SpriteStripAnimator(
                    spec = resolvedCodexSprite(species),
                    fallbackTint = if (isDiscovered) species.element.badgeColor() else Color(0xFF1A2220),
                    fallbackBadgeText = if (isDiscovered) species.displayName.take(3).uppercase() else "???",
                    colorFilter = if (isDiscovered) null else ColorFilter.tint(Color(0xFF09110D), BlendMode.SrcIn),
                    contentDescription = if (isDiscovered) species.displayName else "Undiscovered species",
                    modifier = Modifier.size(52.dp),
                )
                if (!isDiscovered) {
                    Text(
                        text = "?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = KinhearthPalette.MutedSage,
                    )
                }
            }

            Text(
                text = if (isDiscovered) species.displayName else "???",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (isDiscovered) KinhearthPalette.Parchment else KinhearthPalette.MutedSage,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (isDiscovered) {
                val stats = species.baseStats
                Text(
                    text = "M${stats.might} • F${stats.foraging} • S${stats.spirit} (+${species.rarity.totalStatGrowthPerLevel}/lv)",
                    style = MaterialTheme.typography.labelSmall,
                    color = KinhearthPalette.MossGreen,
                    maxLines = 1,
                )
            } else {
                Text(
                    text = species.fusionClue,
                    style = MaterialTheme.typography.labelSmall,
                    color = KinhearthPalette.MutedSage,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CodexSpeciesDetailDialog(
    species: PetSpeciesInfo,
    isDiscovered: Boolean,
    codexEntry: TribeFusionCodexEntry?,
    onDismiss: () -> Unit,
) {
    val recipe = PetFusionCatalog.recipeForResult(species.speciesKey)
    val elementsText = species.elements.joinToString(" + ") { "${it.icon} ${it.displayName}" }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isDiscovered) {
                    "${species.displayName} (${species.rarity.displayName})"
                } else {
                    "??? Undiscovered ${species.rarity.displayName}"
                },
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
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
                            spec = resolvedCodexSprite(species),
                            fallbackTint = if (isDiscovered) species.element.badgeColor() else Color(0xFF1A2220),
                            fallbackBadgeText = if (isDiscovered) species.displayName.take(3).uppercase() else "???",
                            colorFilter = if (isDiscovered) null else ColorFilter.tint(Color(0xFF09110D), BlendMode.SrcIn),
                            modifier = Modifier.size(52.dp),
                        )
                    }
                    Column {
                        Text(
                            text = elementsText,
                            style = MaterialTheme.typography.labelLarge,
                            color = KinhearthPalette.HearthAmber,
                        )
                        Text(
                            text = "+${species.rarity.totalStatGrowthPerLevel} stats/lv • ${species.rarity.hatchSteps} hatch steps",
                            style = MaterialTheme.typography.labelSmall,
                            color = KinhearthPalette.MutedSage,
                        )
                    }
                }

                if (isDiscovered) {
                    Text(
                        text = species.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.Parchment,
                    )
                    val base = species.baseStats
                    val growth = species.statGrowthPerLevel
                    Text(
                        text = "Base Stats (Lv. 1): Might ${base.might} (+${growth.might}) • Foraging ${base.foraging} (+${growth.foraging}) • Spirit ${base.spirit} (+${growth.spirit})",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.MossGreen,
                    )
                    Text(
                        text = "Signature Adult Perk (Lv. 20): ${species.signatureTrait.displayName} — ${species.signatureTrait.description}",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.HearthAmber,
                    )
                    Text(
                        text = "Favorite Treat (2x Bond XP): ${species.favoriteTreat.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.SunberryCoral,
                    )
                    if (recipe != null) {
                        val parentAName = codexEntry?.let { PetSpeciesCatalog.infoFor(it.parentASpecies).displayName }
                            ?: recipe.parentA.displayName
                        val parentBName = codexEntry?.let { PetSpeciesCatalog.infoFor(it.parentBSpecies).displayName }
                            ?: recipe.parentB.displayName
                        val ruleLabel = if (recipe.requiresExactSpeciesPair) {
                            "$parentAName + $parentBName"
                        } else {
                            "$parentAName + $parentBName (${recipe.elementA.displayName} + ${recipe.elementB.displayName})"
                        }
                        Text(
                            text = "Parent Recipe: $ruleLabel",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = KinhearthPalette.Parchment,
                        )
                    }
                } else {
                    Text(
                        text = "Clue: ${species.fusionClue}",
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.Parchment,
                    )
                    Text(
                        text = "Raise compatible Adult companions to Lv. 20+ and unite them at the Fusion Altar to register this species.",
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

private fun resolvedCodexSprite(species: PetSpeciesInfo): SpriteSpec {
    if (SpriteRegistry.hasAsset(species.sprite.resourceKey)) return species.sprite
    val eggSpec = species.spriteForStage(com.aimfirststudios.walkrpg.domain.model.PetStage.EGG)
    if (SpriteRegistry.hasAsset(eggSpec.resourceKey)) return eggSpec
    return species.sprite
}

private fun rarityBadgeColor(rarity: PetRarity): Color = when (rarity) {
    PetRarity.COMMON -> KinhearthPalette.MossGreen
    PetRarity.RARE -> KinhearthPalette.HearthAmber
    PetRarity.MYTHIC -> Color(0xFFD4B2FF)
}
