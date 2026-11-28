package com.aimfirststudios.walkrpg.ui.screens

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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.domain.engine.GearUpgradeCalculator
import com.aimfirststudios.walkrpg.domain.model.GearSlot
import com.aimfirststudios.walkrpg.domain.model.GearUpgradeCost
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.Tribe
import com.aimfirststudios.walkrpg.domain.model.TribeMembership
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette

@Composable
fun ForgeStorehouseScreen(
    player: Player,
    tribe: Tribe,
    membership: TribeMembership?,
    personalInventory: InventoryMap,
    tribeInventory: InventoryMap,
    isBusy: Boolean,
    onUpgradeGear: (GearSlot) -> Unit,
    onDonateResource: (ItemKey, Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val bootsUpgrade = GearUpgradeCalculator.bootsUpgradeCost(player.bootsTier)
    val weaponUpgrade = GearUpgradeCalculator.weaponUpgradeCost(player.weaponTier)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Personal Materials Summary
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
                    text = "Your Personal Pack",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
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
                        label = "Sunberry",
                        quantity = personalInventory.quantityOf(ItemKey.SUNBERRY),
                        accent = KinhearthPalette.SunberryCoral,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Personal Gear Forge Section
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
                    text = "Trailblazer Forge",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = KinhearthPalette.HearthAmber,
                )
                Text(
                    text = "Reforge your personal gear using gathered Oak Wood and River Stone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = KinhearthPalette.MutedSage,
                )

                GearUpgradeCard(
                    upgrade = bootsUpgrade,
                    canAfford = personalInventory.canAfford(bootsUpgrade.costs),
                    isBusy = isBusy,
                    onUpgrade = { onUpgradeGear(GearSlot.BOOTS) },
                )

                GearUpgradeCard(
                    upgrade = weaponUpgrade,
                    canAfford = personalInventory.canAfford(weaponUpgrade.costs),
                    isBusy = isBusy,
                    onUpgrade = { onUpgradeGear(GearSlot.WEAPON) },
                )
            }
        }

        // Tribe Storehouse & Donation Section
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
                    Column {
                        Text(
                            text = "${tribe.name} Storehouse",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = KinhearthPalette.MossGreen,
                        )
                        Text(
                            text = "Citadel Tier ${tribe.citadelTier} • Your Scouting Steps: ${membership?.contributedScoutingSteps ?: 0L}",
                            style = MaterialTheme.typography.labelSmall,
                            color = KinhearthPalette.MutedSage,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ResourcePill(
                        label = "Oak Wood",
                        quantity = tribeInventory.quantityOf(ItemKey.OAK_WOOD),
                        accent = KinhearthPalette.HearthAmber,
                        modifier = Modifier.weight(1f),
                    )
                    ResourcePill(
                        label = "River Stone",
                        quantity = tribeInventory.quantityOf(ItemKey.RIVER_STONE),
                        accent = KinhearthPalette.QuarrySlate,
                        modifier = Modifier.weight(1f),
                    )
                    ResourcePill(
                        label = "Sunberry",
                        quantity = tribeInventory.quantityOf(ItemKey.SUNBERRY),
                        accent = KinhearthPalette.SunberryCoral,
                        modifier = Modifier.weight(1f),
                    )
                }

                Surface(
                    color = KinhearthPalette.CardElevated,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Shared Tribe Scouting Points",
                            style = MaterialTheme.typography.bodySmall,
                            color = KinhearthPalette.MutedSage,
                        )
                        Text(
                            text = "${tribeInventory.quantityOf(ItemKey.SCOUTING_POINTS)} pts",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = KinhearthPalette.MossGreen,
                        )
                    }
                }

                Text(
                    text = "Donate Personal Materials to Tribe",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )

                ItemKey.personalResources.forEach { itemKey ->
                    val available = personalInventory.quantityOf(itemKey)
                    DonationRow(
                        itemKey = itemKey,
                        available = available,
                        isBusy = isBusy,
                        onDonate = { amount -> onDonateResource(itemKey, amount) },
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun GearUpgradeCard(
    upgrade: GearUpgradeCost,
    canAfford: Boolean,
    isBusy: Boolean,
    onUpgrade: () -> Unit,
) {
    Surface(
        color = KinhearthPalette.CardElevated,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${upgrade.slot.displayName} (Tier ${upgrade.fromTier} -> ${upgrade.toTier})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = upgrade.effectSummary,
                style = MaterialTheme.typography.bodySmall,
                color = KinhearthPalette.MossGreen,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Cost: ${upgrade.oakWoodCost} Oak Wood • ${upgrade.riverStoneCost} River Stone",
                    style = MaterialTheme.typography.labelMedium,
                    color = KinhearthPalette.MutedSage,
                )
                Button(
                    onClick = onUpgrade,
                    enabled = !isBusy && canAfford,
                ) {
                    Text("Forge T${upgrade.toTier}")
                }
            }
        }
    }
}

@Composable
private fun DonationRow(
    itemKey: ItemKey,
    available: Long,
    isBusy: Boolean,
    onDonate: (Long) -> Unit,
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
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = itemKey.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "In Pack: $available",
                    style = MaterialTheme.typography.labelMedium,
                    color = KinhearthPalette.MutedSage,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { onDonate(1L) },
                    enabled = !isBusy && available >= 1L,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("+1")
                }
                OutlinedButton(
                    onClick = { onDonate(5L) },
                    enabled = !isBusy && available >= 5L,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("+5")
                }
                Button(
                    onClick = { onDonate(available) },
                    enabled = !isBusy && available > 0L,
                    modifier = Modifier.weight(1.2f),
                ) {
                    Text("Donate All")
                }
            }
        }
    }
}
