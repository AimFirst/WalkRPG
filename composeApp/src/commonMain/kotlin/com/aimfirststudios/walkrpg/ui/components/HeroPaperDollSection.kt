package com.aimfirststudios.walkrpg.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.PlayerLoadout
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.catalog.EquipmentItem
import com.kinhearth.domain.catalog.EquipmentSlot
import com.kinhearth.ui.sprites.AdventureSprites
import com.kinhearth.ui.sprites.SpriteStripAnimator

fun EquipmentSlot.paperDollLabel(): String = when (this) {
    EquipmentSlot.WEAPON -> "Weapon / Tool"
    EquipmentSlot.ARMOR -> "Armor / Cloak"
    EquipmentSlot.BOOTS -> "Boots"
    EquipmentSlot.RELIC -> "Accessory / Rune"
}

@Composable
fun HeroPaperDollSection(
    player: Player,
    playerLoadout: PlayerLoadout,
    personalInventory: InventoryMap,
    activePartnerPet: Pet?,
    onSlotClick: (EquipmentSlot) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accentColor = remember(player.heroAccentHex) { parseHexColor(player.heroAccentHex) }
    val heroSpriteSet = remember(player.heroBodyType) { AdventureSprites.heroFor(player.heroBodyType) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Left Flanking Slots: Weapon / Tool & Armor / Cloak
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PaperDollSlotTile(
                        slot = EquipmentSlot.WEAPON,
                        equippedItem = playerLoadout.itemIn(EquipmentSlot.WEAPON),
                        ownedCount = personalInventory.ownedEquipmentForSlot(EquipmentSlot.WEAPON).size,
                        accentColor = accentColor,
                        onClick = { onSlotClick(EquipmentSlot.WEAPON) },
                    )
                    PaperDollSlotTile(
                        slot = EquipmentSlot.ARMOR,
                        equippedItem = playerLoadout.itemIn(EquipmentSlot.ARMOR),
                        ownedCount = personalInventory.ownedEquipmentForSlot(EquipmentSlot.ARMOR).size,
                        accentColor = accentColor,
                        onClick = { onSlotClick(EquipmentSlot.ARMOR) },
                    )
                }

                // Center Camp Pedestal: Hero (96.dp) + Partner Pet
                CenterCampPedestal(
                    player = player,
                    heroSpriteSpec = heroSpriteSet.idle,
                    accentColor = accentColor,
                    activePartnerPet = activePartnerPet,
                    modifier = Modifier.weight(1.45f),
                )

                // Right Flanking Slots: Boots & Accessory / Rune
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PaperDollSlotTile(
                        slot = EquipmentSlot.BOOTS,
                        equippedItem = playerLoadout.itemIn(EquipmentSlot.BOOTS),
                        ownedCount = personalInventory.ownedEquipmentForSlot(EquipmentSlot.BOOTS).size,
                        accentColor = accentColor,
                        onClick = { onSlotClick(EquipmentSlot.BOOTS) },
                    )
                    PaperDollSlotTile(
                        slot = EquipmentSlot.RELIC,
                        equippedItem = playerLoadout.itemIn(EquipmentSlot.RELIC),
                        ownedCount = personalInventory.ownedEquipmentForSlot(EquipmentSlot.RELIC).size,
                        accentColor = accentColor,
                        onClick = { onSlotClick(EquipmentSlot.RELIC) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CenterCampPedestal(
    player: Player,
    heroSpriteSpec: com.kinhearth.ui.sprites.SpriteSpec,
    accentColor: Color,
    activePartnerPet: Pet?,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = KinhearthPalette.DeepForestBg,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, KinhearthPalette.CardElevated),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
                // Pedestal ground shadow, accent aura ring, and tiny hearth motes
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val baseY = size.height * 0.85f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.24f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.52f),
                            radius = size.minDimension * 0.52f,
                        ),
                        radius = size.minDimension * 0.52f,
                        center = Offset(size.width * 0.5f, size.height * 0.52f),
                    )
                    // Stone camp pedestal ellipse
                    drawOval(
                        color = Color(0xFF283A30),
                        topLeft = Offset(size.width * 0.10f, baseY - 10f),
                        size = Size(size.width * 0.80f, 20f),
                    )
                    drawOval(
                        color = accentColor.copy(alpha = 0.65f),
                        topLeft = Offset(size.width * 0.12f, baseY - 8f),
                        size = Size(size.width * 0.76f, 16f),
                        style = Stroke(width = 1.8.dp.toPx()),
                    )
                    // Ground shadows under Hero and Partner
                    drawOval(
                        color = Color.Black.copy(alpha = 0.32f),
                        topLeft = Offset(size.width * 0.17f, baseY - 5f),
                        size = Size(size.width * 0.36f, 8f),
                    )
                    if (activePartnerPet != null) {
                        drawOval(
                            color = Color.Black.copy(alpha = 0.28f),
                            topLeft = Offset(size.width * 0.58f, baseY - 4f),
                            size = Size(size.width * 0.26f, 7f),
                        )
                    }
                    // Tiny ambient hearth motes
                    drawCircle(
                        color = KinhearthPalette.HearthAmber.copy(alpha = 0.55f),
                        radius = 2.dp.toPx(),
                        center = Offset(size.width * 0.20f, size.height * 0.22f),
                    )
                    drawCircle(
                        color = accentColor.copy(alpha = 0.60f),
                        radius = 1.8.dp.toPx(),
                        center = Offset(size.width * 0.82f, size.height * 0.28f),
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    SpriteStripAnimator(
                        spec = heroSpriteSpec,
                        modifier = Modifier.size(96.dp),
                        fallbackTint = accentColor,
                        contentDescription = "${player.displayName} hero sprite",
                    )
                    if (activePartnerPet != null) {
                        SpriteStripAnimator(
                            spec = activePartnerPet.resolvedStripSprite(),
                            modifier = Modifier
                                .size(54.dp)
                                .padding(bottom = 4.dp),
                            flipHorizontal = true,
                            fallbackTint = KinhearthPalette.MossGreen,
                            contentDescription = "${activePartnerPet.name} partner sprite",
                        )
                    }
                }
            }

            Surface(
                color = KinhearthPalette.CardElevated,
                shape = RoundedCornerShape(10.dp),
            ) {
                Text(
                    text = if (activePartnerPet != null) {
                        "${activePartnerPet.name} • Lv.${activePartnerPet.level}"
                    } else {
                        "No Partner Equipped"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (activePartnerPet != null) KinhearthPalette.MossGreen else KinhearthPalette.MutedSage,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
    }
}

@Composable
private fun PaperDollSlotTile(
    slot: EquipmentSlot,
    equippedItem: EquipmentItem?,
    ownedCount: Int,
    accentColor: Color,
    onClick: () -> Unit,
) {
    Surface(
        color = KinhearthPalette.CardElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (equippedItem != null) accentColor.copy(alpha = 0.65f) else KinhearthPalette.DeepForestBg,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = slot.icon,
                    fontSize = 11.sp,
                )
                if (equippedItem != null) {
                    Surface(
                        color = KinhearthPalette.HearthAmberDark,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = "T${equippedItem.tier}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = KinhearthPalette.HearthAmber,
                            fontSize = 9.sp,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }
                } else if (ownedCount > 0) {
                    Text(
                        text = "$ownedCount",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.MossGreen,
                        fontSize = 9.sp,
                    )
                }
            }

            if (equippedItem != null) {
                SpriteStripAnimator(
                    entity = equippedItem,
                    modifier = Modifier.size(38.dp),
                    fallbackTint = accentColor,
                    fallbackBadgeText = "T${equippedItem.tier}",
                    contentDescription = equippedItem.displayName,
                )
            } else {
                Box(
                    modifier = Modifier.size(38.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "+",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.MutedSage.copy(alpha = 0.6f),
                    )
                }
            }

            Text(
                text = equippedItem?.displayName ?: slot.paperDollLabel(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (equippedItem != null) FontWeight.Bold else FontWeight.Medium,
                color = if (equippedItem != null) KinhearthPalette.Parchment else KinhearthPalette.MutedSage,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 12.sp,
            )
        }
    }
}
