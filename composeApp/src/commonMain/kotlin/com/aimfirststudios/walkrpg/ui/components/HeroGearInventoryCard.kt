package com.aimfirststudios.walkrpg.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.PlayerLoadout
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.catalog.EquipmentItem
import com.kinhearth.domain.catalog.EquipmentSlot
import com.kinhearth.ui.sprites.SpriteStripAnimator

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HeroGearInventoryCard(
    personalInventory: InventoryMap,
    playerLoadout: PlayerLoadout,
    accentColor: Color,
    onSelectSlot: (EquipmentSlot) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ownedItems = remember(personalInventory) { personalInventory.ownedEquipment() }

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
                Text(
                    text = "Gear Pack (${ownedItems.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = KinhearthPalette.HearthAmber,
                )
                Text(
                    text = "Tap to equip or swap",
                    style = MaterialTheme.typography.labelSmall,
                    color = KinhearthPalette.MutedSage,
                )
            }

            if (ownedItems.isEmpty()) {
                Surface(
                    color = KinhearthPalette.CardElevated,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Your gear pack is empty. Visit the Forge tab to craft weapons, armor, boots, or relics!",
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.MutedSage,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ownedItems.forEach { (item, qty) ->
                        val isEquipped = playerLoadout.itemIn(item.slot)?.id == item.id
                        GearPackTile(
                            item = item,
                            quantity = qty,
                            isEquipped = isEquipped,
                            accentColor = accentColor,
                            onClick = { onSelectSlot(item.slot) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GearPackTile(
    item: EquipmentItem,
    quantity: Long,
    isEquipped: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
) {
    Surface(
        color = KinhearthPalette.CardElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = if (isEquipped) 1.5.dp else 1.dp,
            color = if (isEquipped) accentColor else KinhearthPalette.DeepForestBg,
        ),
        modifier = Modifier
            .width(96.dp)
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = KinhearthPalette.HearthAmberDark,
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text(
                        text = "T${item.tier}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = KinhearthPalette.HearthAmber,
                        fontSize = 9.sp,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                }
                if (isEquipped) {
                    Surface(
                        color = KinhearthPalette.MossGreenDark,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = "EQ",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = KinhearthPalette.MossGreen,
                            fontSize = 9.sp,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }
                } else if (quantity > 1L) {
                    Text(
                        text = "x$quantity",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.MutedSage,
                        fontSize = 9.sp,
                    )
                }
            }

            Box(
                modifier = Modifier.size(44.dp),
                contentAlignment = Alignment.Center,
            ) {
                SpriteStripAnimator(
                    entity = item,
                    modifier = Modifier.size(40.dp),
                    fallbackTint = accentColor,
                    fallbackBadgeText = "T${item.tier}",
                    contentDescription = item.displayName,
                )
            }

            Text(
                text = item.displayName,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (isEquipped) FontWeight.Bold else FontWeight.SemiBold,
                color = KinhearthPalette.Parchment,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 12.sp,
            )
        }
    }
}
