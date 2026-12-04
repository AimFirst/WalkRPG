package com.kinhearth.domain.catalog

import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.kinhearth.ui.sprites.HasSprite
import com.kinhearth.ui.sprites.SpriteSpec

enum class OnboardingObjectiveType {
    WALK_STEPS_IN_WOODS,
    EQUIP_PARTNER_PET,
    HATCH_EGG,
    CRAFT_GEAR,
    DONATE_TO_STOREHOUSE,
    DISPEL_MIST_HEX,
    DISPATCH_EXPEDITION,
    FEED_FAVORITE_TREAT,
    DEAL_WORLD_BOSS_DAMAGE,
    FUSE_ADULT_PETS,
}

enum class OnboardingTargetTab {
    CAMP,
    MAP,
    SANCTUARY,
    HERO_FORGE,
    VILLAGE,
}

data class OnboardingReward(
    val items: Map<String, Long> = emptyMap(),
    val scoutingPoints: Long = 0L,
    val summary: String,
)

data class OnboardingStepDefinition(
    val stepIndex: Int,
    val key: String,
    val title: String,
    val description: String,
    val objectiveType: OnboardingObjectiveType,
    val target: Long,
    val targetTab: OnboardingTargetTab,
    val actionLabel: String,
    val reward: OnboardingReward,
    val badgeIcon: String,
) : HasSprite {
    override val sprite: SpriteSpec
        get() = SpriteSpec(
            resourceKey = "quest_onboarding_$key",
            frameCount = 1,
            frameWidthPx = 32,
            frameHeightPx = 32,
            fps = 1,
        )
}

object OnboardingCatalog {
    const val TOTAL_STEPS: Int = 10

    val steps: List<OnboardingStepDefinition> = listOf(
        OnboardingStepDefinition(
            stepIndex = 1,
            key = "walk_whispering_woods",
            title = "First Footsteps",
            description = "Walk 500 steps in Whispering Woods to gather timber and scout the trail.",
            objectiveType = OnboardingObjectiveType.WALK_STEPS_IN_WOODS,
            target = 500L,
            targetTab = OnboardingTargetTab.CAMP,
            actionLabel = "Sync Steps",
            reward = OnboardingReward(
                items = mapOf(
                    ItemKey.OAK_WOOD.dbKey to 10L,
                    ItemKey.RIVER_STONE.dbKey to 6L,
                ),
                summary = "10 Oak Wood & 6 River Stone",
            ),
            badgeIcon = "🥾",
        ),
        OnboardingStepDefinition(
            stepIndex = 2,
            key = "equip_starter_pet",
            title = "Find a Partner",
            description = "Equip your Tribe's Mystery Egg or companion so your steps warm and bond with them.",
            objectiveType = OnboardingObjectiveType.EQUIP_PARTNER_PET,
            target = 1L,
            targetTab = OnboardingTargetTab.SANCTUARY,
            actionLabel = "Open Sanctuary",
            reward = OnboardingReward(
                items = mapOf(ItemKey.SUNBERRY.dbKey to 6L),
                summary = "6 Sunberries",
            ),
            badgeIcon = "🥚",
        ),
        OnboardingStepDefinition(
            stepIndex = 3,
            key = "hatch_egg",
            title = "Awaken a Companion",
            description = "Keep walking to hatch your equipped egg or an incubator egg in the Sanctuary.",
            objectiveType = OnboardingObjectiveType.HATCH_EGG,
            target = 1L,
            targetTab = OnboardingTargetTab.CAMP,
            actionLabel = "Walk & Hatch",
            reward = OnboardingReward(
                items = mapOf(PetTreatItem.SunberryTart.id to 2L),
                summary = "2 Sunberry Tarts",
            ),
            badgeIcon = "🐣",
        ),
        OnboardingStepDefinition(
            stepIndex = 4,
            key = "craft_gear",
            title = "Kindle the Forge",
            description = "Craft and claim any piece of gear at the Blacksmith Forge.",
            objectiveType = OnboardingObjectiveType.CRAFT_GEAR,
            target = 1L,
            targetTab = OnboardingTargetTab.HERO_FORGE,
            actionLabel = "Go to Forge",
            reward = OnboardingReward(
                items = mapOf(
                    ItemKey.OAK_WOOD.dbKey to 12L,
                    ItemKey.RIVER_STONE.dbKey to 12L,
                ),
                summary = "12 Oak Wood & 12 River Stone",
            ),
            badgeIcon = "⚒️",
        ),
        OnboardingStepDefinition(
            stepIndex = 5,
            key = "donate_storehouse",
            title = "Supply the Tribe",
            description = "Donate materials to the Tribe Storehouse so everyone can upgrade Citadel buildings.",
            objectiveType = OnboardingObjectiveType.DONATE_TO_STOREHOUSE,
            target = 1L,
            targetTab = OnboardingTargetTab.VILLAGE,
            actionLabel = "Open Tribe",
            reward = OnboardingReward(
                items = mapOf(PetTreatItem.EmberSpiceBiscuit.id to 1L),
                scoutingPoints = 250L,
                summary = "+250 Scouting Points & 1 Ember-Spice Biscuit",
            ),
            badgeIcon = "🪵",
        ),
        OnboardingStepDefinition(
            stepIndex = 6,
            key = "dispel_mist_hex",
            title = "Part the Mist",
            description = "Spend Tribe Scouting Points on the 2D Hex Map to dispel mist on a frontier tile.",
            objectiveType = OnboardingObjectiveType.DISPEL_MIST_HEX,
            target = 1L,
            targetTab = OnboardingTargetTab.MAP,
            actionLabel = "Open World Map",
            reward = OnboardingReward(
                items = mapOf(StaminaConsumableItem.TrailblazersStew.id to 1L),
                summary = "1 Trailblazer's Stew",
            ),
            badgeIcon = "🗺️",
        ),
        OnboardingStepDefinition(
            stepIndex = 7,
            key = "send_expedition",
            title = "Chart an Expedition",
            description = "Dispatch a resting Sanctuary companion on a timed Expedition to an explored hex.",
            objectiveType = OnboardingObjectiveType.DISPATCH_EXPEDITION,
            target = 1L,
            targetTab = OnboardingTargetTab.SANCTUARY,
            actionLabel = "Go to Sanctuary",
            reward = OnboardingReward(
                items = mapOf(
                    PetTreatItem.SunberryTart.id to 1L,
                    PetTreatItem.FrostmintWafer.id to 1L,
                ),
                summary = "1 Sunberry Tart & 1 Frostmint Wafer",
            ),
            badgeIcon = "🧭",
        ),
        OnboardingStepDefinition(
            stepIndex = 8,
            key = "feed_favorite_treat",
            title = "Culinary Bond",
            description = "Feed any hatched companion its favorite elemental treat for 2x Bond XP.",
            objectiveType = OnboardingObjectiveType.FEED_FAVORITE_TREAT,
            target = 1L,
            targetTab = OnboardingTargetTab.SANCTUARY,
            actionLabel = "Feed Companion",
            reward = OnboardingReward(
                items = mapOf(PetTreatItem.AmberNectarTreat.id to 1L),
                summary = "1 Amber Nectar Treat",
            ),
            badgeIcon = "🥐",
        ),
        OnboardingStepDefinition(
            stepIndex = 9,
            key = "damage_world_boss",
            title = "Challenge the Titan",
            description = "Walk to deal at least 100 damage to your Tribe's Weekly World Boss.",
            objectiveType = OnboardingObjectiveType.DEAL_WORLD_BOSS_DAMAGE,
            target = 100L,
            targetTab = OnboardingTargetTab.CAMP,
            actionLabel = "Walk & Strike",
            reward = OnboardingReward(
                items = mapOf(PetTreatItem.StarlightHoneyDrop.id to 1L),
                scoutingPoints = 300L,
                summary = "1 Starlight Honey Drop & +300 Scouting Points",
            ),
            badgeIcon = "🐉",
        ),
        OnboardingStepDefinition(
            stepIndex = 10,
            key = "fuse_adult_pets",
            title = "Master of Kinhearth",
            description = "Raise two companions to Adult stage and fuse them in the Sanctuary Fusion Chamber.",
            objectiveType = OnboardingObjectiveType.FUSE_ADULT_PETS,
            target = 1L,
            targetTab = OnboardingTargetTab.SANCTUARY,
            actionLabel = "Open Fusion",
            reward = OnboardingReward(
                items = mapOf(
                    PetTreatItem.AmberNectarTreat.id to 2L,
                    PetTreatItem.StarlightHoneyDrop.id to 2L,
                ),
                scoutingPoints = 500L,
                summary = "2 Amber Nectar Treats, 2 Starlight Honey Drops & +500 Scouting Points",
            ),
            badgeIcon = "✨",
        ),
    )

    private val byIndex: Map<Int, OnboardingStepDefinition> = steps.associateBy { it.stepIndex }

    fun stepAt(index: Int): OnboardingStepDefinition? = byIndex[index]
}
