package com.kinhearth.domain.catalog

import com.kinhearth.ui.sprites.HasSprite
import com.kinhearth.ui.sprites.SpriteSpec
import kotlin.math.abs
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

enum class DailyChallengeSlot(
    val slotNumber: Int,
    val label: String,
) {
    WALKING(1, "Walking"),
    CRAFTING_PET_CARE(2, "Crafting & Pet Care"),
    TRIBE_COOP(3, "Tribe Co-op");

    companion object {
        fun fromSlotNumber(slot: Int): DailyChallengeSlot? =
            entries.firstOrNull { it.slotNumber == slot }
    }
}

enum class DailyChallengeMetric {
    STEPS_WALKED,
    MONSTERS_DEFEATED,
    ITEMS_CRAFTED,
    TREATS_FED,
    MATERIALS_DONATED,
    WORLD_BOSS_DAMAGE,
}

data class DailyChallengeDefinition(
    val key: String,
    val slot: DailyChallengeSlot,
    val title: String,
    val description: String,
    val metric: DailyChallengeMetric,
    val target: Long,
    val rewardItemId: String,
    val rewardQuantity: Long,
    val badgeIcon: String,
) : HasSprite {
    override val sprite: SpriteSpec
        get() = SpriteSpec(
            resourceKey = "quest_daily_$key",
            frameCount = 1,
            frameWidthPx = 32,
            frameHeightPx = 32,
            fps = 1,
        )
}

data class DailyChestReward(
    val items: Map<String, Long>,
    val scoutingPoints: Long,
    val summary: String,
)

object DailyChallengeCatalog {
    val slot1Pool: List<DailyChallengeDefinition> = listOf(
        DailyChallengeDefinition(
            key = "walk_2000_steps",
            slot = DailyChallengeSlot.WALKING,
            title = "Brisk Trail Walk",
            description = "Sync 2,000 steps across any explored hex.",
            metric = DailyChallengeMetric.STEPS_WALKED,
            target = 2_000L,
            rewardItemId = PetTreatItem.SunberryTart.id,
            rewardQuantity = 1L,
            badgeIcon = "🥾",
        ),
        DailyChallengeDefinition(
            key = "defeat_6_monsters",
            slot = DailyChallengeSlot.WALKING,
            title = "Frontier Patrol",
            description = "Defeat 6 foes in the Bounty & Apex Warden Arena.",
            metric = DailyChallengeMetric.MONSTERS_DEFEATED,
            target = 6L,
            rewardItemId = StaminaConsumableItem.TrailblazersStew.id,
            rewardQuantity = 1L,
            badgeIcon = "⚔️",
        ),
        DailyChallengeDefinition(
            key = "walk_3000_steps",
            slot = DailyChallengeSlot.WALKING,
            title = "Long Stride",
            description = "Log 3,000 steps today to push your Tribe's frontier.",
            metric = DailyChallengeMetric.STEPS_WALKED,
            target = 3_000L,
            rewardItemId = PetTreatItem.EmberSpiceBiscuit.id,
            rewardQuantity = 1L,
            badgeIcon = "🌲",
        ),
    )

    val slot2Pool: List<DailyChallengeDefinition> = listOf(
        DailyChallengeDefinition(
            key = "craft_1_item",
            slot = DailyChallengeSlot.CRAFTING_PET_CARE,
            title = "Hearth Workshop",
            description = "Claim 1 finished item from the Forge or Alchemy Lab.",
            metric = DailyChallengeMetric.ITEMS_CRAFTED,
            target = 1L,
            rewardItemId = PetTreatItem.FrostmintWafer.id,
            rewardQuantity = 1L,
            badgeIcon = "⚒️",
        ),
        DailyChallengeDefinition(
            key = "feed_2_treats",
            slot = DailyChallengeSlot.CRAFTING_PET_CARE,
            title = "Companion Caretaker",
            description = "Feed 2 treats to any hatched Tribe companion.",
            metric = DailyChallengeMetric.TREATS_FED,
            target = 2L,
            rewardItemId = PetTreatItem.SunberryTart.id,
            rewardQuantity = 2L,
            badgeIcon = "🍖",
        ),
        DailyChallengeDefinition(
            key = "craft_2_items",
            slot = DailyChallengeSlot.CRAFTING_PET_CARE,
            title = "Busy Artisan",
            description = "Complete and claim 2 crafting recipes.",
            metric = DailyChallengeMetric.ITEMS_CRAFTED,
            target = 2L,
            rewardItemId = PetTreatItem.StarlightHoneyDrop.id,
            rewardQuantity = 1L,
            badgeIcon = "⚗️",
        ),
    )

    val slot3Pool: List<DailyChallengeDefinition> = listOf(
        DailyChallengeDefinition(
            key = "donate_30_materials",
            slot = DailyChallengeSlot.TRIBE_COOP,
            title = "Storehouse Steward",
            description = "Donate 30 materials of any kind to the Tribe Storehouse.",
            metric = DailyChallengeMetric.MATERIALS_DONATED,
            target = 30L,
            rewardItemId = PetTreatItem.AmberNectarTreat.id,
            rewardQuantity = 1L,
            badgeIcon = "🪵",
        ),
        DailyChallengeDefinition(
            key = "deal_250_boss_damage",
            slot = DailyChallengeSlot.TRIBE_COOP,
            title = "Titan Challenger",
            description = "Deal 250 damage to your Tribe's Weekly World Boss.",
            metric = DailyChallengeMetric.WORLD_BOSS_DAMAGE,
            target = 250L,
            rewardItemId = PetTreatItem.AmberNectarTreat.id,
            rewardQuantity = 1L,
            badgeIcon = "🐉",
        ),
        DailyChallengeDefinition(
            key = "donate_50_materials",
            slot = DailyChallengeSlot.TRIBE_COOP,
            title = "Generous Kin",
            description = "Contribute 50 gathered materials to the Tribe Storehouse.",
            metric = DailyChallengeMetric.MATERIALS_DONATED,
            target = 50L,
            rewardItemId = PetTreatItem.StarlightHoneyDrop.id,
            rewardQuantity = 1L,
            badgeIcon = "🏛️",
        ),
    )

    val all: List<DailyChallengeDefinition> = slot1Pool + slot2Pool + slot3Pool

    private val byKeyMap: Map<String, DailyChallengeDefinition> = all.associateBy { it.key }

    val supplyChestReward: DailyChestReward = DailyChestReward(
        items = mapOf(
            PetTreatItem.AmberNectarTreat.id to 2L,
            PetTreatItem.StarlightHoneyDrop.id to 1L,
        ),
        scoutingPoints = 500L,
        summary = "2x Amber Nectar Treat, 1x Starlight Honey Drop & +500 Scouting Points",
    )

    val supplyChestSprite: SpriteSpec = SpriteSpec(
        resourceKey = "quest_daily_supply_chest",
        frameCount = 1,
        frameWidthPx = 32,
        frameHeightPx = 32,
        fps = 1,
    )

    fun byKey(key: String): DailyChallengeDefinition? = byKeyMap[key]

    fun generateDefinitionsForDate(
        playerId: String,
        challengeDate: String,
    ): List<DailyChallengeDefinition> = listOf(
        pickFromPool(slot1Pool, "$playerId|$challengeDate|slot1"),
        pickFromPool(slot2Pool, "$playerId|$challengeDate|slot2"),
        pickFromPool(slot3Pool, "$playerId|$challengeDate|slot3"),
    )

    private fun pickFromPool(
        pool: List<DailyChallengeDefinition>,
        seed: String,
    ): DailyChallengeDefinition {
        var hash = 17
        for (ch in seed) {
            hash = 31 * hash + ch.code
        }
        val index = abs(hash) % pool.size
        return pool[index]
    }

    @OptIn(ExperimentalTime::class)
    fun todayDateString(nowEpochMillis: Long = Clock.System.now().toEpochMilliseconds()): String {
        val tz = runCatching { TimeZone.currentSystemDefault() }.getOrDefault(TimeZone.UTC)
        val localDate = Instant.fromEpochMilliseconds(nowEpochMillis).toLocalDateTime(tz).date
        return localDate.toString()
    }
}
