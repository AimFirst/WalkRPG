package com.aimfirststudios.walkrpg.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.ItemDisplayResolver
import com.aimfirststudios.walkrpg.domain.model.TribeGift
import com.aimfirststudios.walkrpg.domain.model.TribeMemberProfile
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.ui.sprites.SpriteRegistry
import com.kinhearth.ui.sprites.SpriteStripAnimator

@Composable
fun MailboxBadgeButton(
    unclaimedCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "mailboxPulse")
    val pulseScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = if (unclaimedCount > 0) 1.06f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseScale",
    )

    Surface(
        color = if (unclaimedCount > 0) KinhearthPalette.HearthAmberDark else KinhearthPalette.CardElevated,
        shape = RoundedCornerShape(12.dp),
        border = if (unclaimedCount > 0) BorderStroke(1.5.dp, KinhearthPalette.HearthAmber) else null,
        modifier = modifier
            .scale(pulseScale)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = "📬", style = MaterialTheme.typography.labelLarge)
            Text(
                text = if (unclaimedCount > 0) "Mailbox ($unclaimedCount)" else "Mailbox",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (unclaimedCount > 0) KinhearthPalette.HearthAmber else KinhearthPalette.MutedSage,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TribeMailboxBottomSheet(
    incomingGifts: List<TribeGift>,
    sentGifts: List<TribeGift>,
    tribeMembers: List<TribeMemberProfile>,
    isBusy: Boolean,
    onClaimGift: (String) -> Unit,
    onOpenSendGift: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val namesById = remember(tribeMembers) {
        tribeMembers.associate { it.playerId to it.displayName }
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "📬 Tribe Gift Mailbox",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.HearthAmber,
                    )
                    Text(
                        text = "Claim wrapped gear, potions, treats, or materials sent by your Tribe.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.MutedSage,
                    )
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenSendGift()
                    },
                    enabled = !isBusy,
                ) {
                    Text("Send Gift")
                }
            }

            if (incomingGifts.isEmpty()) {
                Surface(
                    color = KinhearthPalette.CardElevated,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "No incoming parcels right now. Wrap a spare weapon, potion, or bundle of timber for a Tribe mate!",
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.MutedSage,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            } else {
                incomingGifts.forEach { gift ->
                    val info = ItemDisplayResolver.resolve(gift.itemKey)
                    val senderName = namesById[gift.senderPlayerId] ?: "A Tribe Mate"
                    Surface(
                        color = KinhearthPalette.CardElevated,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, KinhearthPalette.HearthAmber.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val giftSprite = info.sprite?.takeIf { SpriteRegistry.hasAsset(it.resourceKey) }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (giftSprite != null) {
                                    SpriteStripAnimator(
                                        spec = giftSprite,
                                        modifier = Modifier.size(34.dp),
                                        fallbackTint = KinhearthPalette.HearthAmber,
                                        contentDescription = info.displayName,
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (giftSprite != null) {
                                            "${gift.quantity}x ${info.displayName}"
                                        } else {
                                            "${info.icon} ${gift.quantity}x ${info.displayName}"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = KinhearthPalette.Parchment,
                                    )
                                    Text(
                                        text = "From $senderName • ${info.categoryLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KinhearthPalette.HearthAmber,
                                    )
                                }
                                Button(
                                    onClick = { onClaimGift(gift.id) },
                                    enabled = !isBusy,
                                ) {
                                    Text("Claim")
                                }
                            }
                            if (gift.message.isNotBlank()) {
                                Text(
                                    text = "\"${gift.message}\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KinhearthPalette.MossGreen,
                                )
                            }
                        }
                    }
                }
            }

            if (sentGifts.isNotEmpty()) {
                Text(
                    text = "Recently Sent (${sentGifts.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = KinhearthPalette.MutedSage,
                    fontWeight = FontWeight.SemiBold,
                )
                sentGifts.take(4).forEach { sent ->
                    val info = ItemDisplayResolver.resolve(sent.itemKey)
                    val recipientName = namesById[sent.recipientPlayerId] ?: "Tribe mate"
                    Text(
                        text = "• ${sent.quantity}x ${info.displayName} → $recipientName (${if (sent.claimed) "Claimed" else "Waiting"})",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.MutedSage,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SendGiftBottomSheet(
    currentPlayerId: String,
    tribeMembers: List<TribeMemberProfile>,
    personalInventory: InventoryMap,
    initialRecipientId: String? = null,
    isBusy: Boolean,
    onSendGift: (recipientPlayerId: String, itemKey: String, quantity: Long, message: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val recipients = remember(tribeMembers, currentPlayerId) {
        tribeMembers.filter { it.playerId != currentPlayerId }
    }
    val giftableItems = remember(personalInventory) {
        personalInventory.giftableItems()
    }

    var selectedRecipientId by remember(initialRecipientId, recipients) {
        mutableStateOf(
            initialRecipientId?.takeIf { id -> recipients.any { it.playerId == id } }
                ?: recipients.firstOrNull()?.playerId
        )
    }
    var selectedItemKey by remember(giftableItems) {
        mutableStateOf(giftableItems.firstOrNull()?.first)
    }
    var selectedQuantity by remember(selectedItemKey) { mutableLongStateOf(1L) }
    var noteText by remember { mutableStateOf("") }

    val availableForSelected = selectedItemKey?.let { personalInventory.quantityOf(it) } ?: 0L
    if (selectedQuantity > availableForSelected && availableForSelected > 0L) {
        selectedQuantity = availableForSelected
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
                text = "🎁 Wrap & Send Tribe Gift",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = KinhearthPalette.HearthAmber,
            )

            if (recipients.isEmpty()) {
                Surface(
                    color = KinhearthPalette.CardElevated,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Invite a family member to your Tribe (or add a demo neighbor in Sandbox mode) before mailing gifts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.MutedSage,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            } else if (giftableItems.isEmpty()) {
                Surface(
                    color = KinhearthPalette.CardElevated,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Your personal pack is empty right now. Take a walk or forge an item to send a gift!",
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.MutedSage,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            } else {
                Text(
                    text = "Recipient",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    recipients.forEach { member ->
                        FilterChip(
                            selected = selectedRecipientId == member.playerId,
                            onClick = { selectedRecipientId = member.playerId },
                            label = { Text("${member.displayName} (Lv.${member.level})") },
                        )
                    }
                }

                Text(
                    text = "Choose Item from Pack",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                giftableItems.forEach { (itemKey, qty) ->
                    val info = ItemDisplayResolver.resolve(itemKey)
                    val isSelected = selectedItemKey == itemKey
                    Surface(
                        color = if (isSelected) KinhearthPalette.MossGreenDark else KinhearthPalette.CardElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = if (isSelected) BorderStroke(1.5.dp, KinhearthPalette.MossGreen) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedItemKey = itemKey
                                selectedQuantity = 1L
                            },
                    ) {
                        val itemSprite = info.sprite?.takeIf { SpriteRegistry.hasAsset(it.resourceKey) }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (itemSprite != null) {
                                SpriteStripAnimator(
                                    spec = itemSprite,
                                    modifier = Modifier.size(28.dp),
                                    fallbackTint = KinhearthPalette.HearthAmber,
                                    contentDescription = info.displayName,
                                )
                            }
                            Text(
                                text = if (itemSprite != null) {
                                    "${info.displayName} (${info.categoryLabel})"
                                } else {
                                    "${info.icon} ${info.displayName} (${info.categoryLabel})"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "x$qty",
                                style = MaterialTheme.typography.labelMedium,
                                color = KinhearthPalette.HearthAmber,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                if (selectedItemKey != null && availableForSelected > 0L) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Quantity: $selectedQuantity / $availableForSelected",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { selectedQuantity = (selectedQuantity - 1L).coerceAtLeast(1L) },
                                enabled = selectedQuantity > 1L,
                            ) {
                                Text("-1")
                            }
                            OutlinedButton(
                                onClick = { selectedQuantity = (selectedQuantity + 1L).coerceAtMost(availableForSelected) },
                                enabled = selectedQuantity < availableForSelected,
                            ) {
                                Text("+1")
                            }
                            if (availableForSelected >= 5L) {
                                OutlinedButton(
                                    onClick = { selectedQuantity = (selectedQuantity + 5L).coerceAtMost(availableForSelected) },
                                    enabled = selectedQuantity < availableForSelected,
                                ) {
                                    Text("+5")
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { if (it.length <= 160) noteText = it },
                    label = { Text("Gift Note (optional)") },
                    placeholder = { Text("Good luck on your next hike!") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Button(
                    onClick = {
                        val targetRecipient = selectedRecipientId ?: return@Button
                        val targetItem = selectedItemKey ?: return@Button
                        onSendGift(targetRecipient, targetItem, selectedQuantity, noteText)
                        onDismiss()
                    },
                    enabled = !isBusy && selectedRecipientId != null && selectedItemKey != null && selectedQuantity in 1L..availableForSelected,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Wrap & Mail Gift")
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
