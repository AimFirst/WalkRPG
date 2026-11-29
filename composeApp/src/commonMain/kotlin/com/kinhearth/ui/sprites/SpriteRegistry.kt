package com.kinhearth.ui.sprites

import com.kinhearth.generated.resources.Res
import com.kinhearth.generated.resources.building_alchemy_lab
import com.kinhearth.generated.resources.building_blacksmith
import com.kinhearth.generated.resources.building_pet_sanctuary
import com.kinhearth.generated.resources.building_storehouse
import com.kinhearth.generated.resources.building_watchtower
import com.kinhearth.generated.resources.homestead_cabin_tier_1
import com.kinhearth.generated.resources.homestead_cabin_tier_2
import com.kinhearth.generated.resources.homestead_cabin_tier_3
import com.kinhearth.generated.resources.homestead_cabin_tier_4
import com.kinhearth.generated.resources.homestead_cabin_tier_5
import com.kinhearth.generated.resources.pet_craglet_egg
import com.kinhearth.generated.resources.pet_craglet_hatchling
import com.kinhearth.generated.resources.pet_ember_drake_hatchling
import com.kinhearth.generated.resources.pet_emberpup_egg
import com.kinhearth.generated.resources.pet_emberpup_hatchling
import com.kinhearth.generated.resources.pet_frostling_egg
import com.kinhearth.generated.resources.pet_frostling_hatchling
import com.kinhearth.generated.resources.pet_mosskit_egg
import com.kinhearth.generated.resources.pet_mosskit_hatchling
import com.kinhearth.generated.resources.pet_starwisp_egg
import com.kinhearth.generated.resources.pet_starwisp_hatchling
import com.kinhearth.generated.resources.village_campfire
import org.jetbrains.compose.resources.DrawableResource

/**
 * Central mapping from [SpriteSpec.resourceKey] to generated Compose Multiplatform [DrawableResource]s.
 *
 * Unregistered keys return `null` so [SpriteStripAnimator] and [drawSpriteFrame] gracefully render
 * a clean pixel-styled placeholder badge while artwork is pending.
 */
object SpriteRegistry {
    private val resourcesByKey: Map<String, DrawableResource> = mapOf(
        "building_alchemy_lab" to Res.drawable.building_alchemy_lab,
        "building_blacksmith" to Res.drawable.building_blacksmith,
        "building_pet_sanctuary" to Res.drawable.building_pet_sanctuary,
        "building_storehouse" to Res.drawable.building_storehouse,
        "building_watchtower" to Res.drawable.building_watchtower,
        "homestead_cabin_tier_1" to Res.drawable.homestead_cabin_tier_1,
        "homestead_cabin_tier_2" to Res.drawable.homestead_cabin_tier_2,
        "homestead_cabin_tier_3" to Res.drawable.homestead_cabin_tier_3,
        "homestead_cabin_tier_4" to Res.drawable.homestead_cabin_tier_4,
        "homestead_cabin_tier_5" to Res.drawable.homestead_cabin_tier_5,
        "pet_craglet_egg" to Res.drawable.pet_craglet_egg,
        "pet_craglet_hatchling" to Res.drawable.pet_craglet_hatchling,
        "pet_ember_drake_hatchling" to Res.drawable.pet_ember_drake_hatchling,
        "pet_emberpup_egg" to Res.drawable.pet_emberpup_egg,
        "pet_emberpup_hatchling" to Res.drawable.pet_emberpup_hatchling,
        "pet_frostling_egg" to Res.drawable.pet_frostling_egg,
        "pet_frostling_hatchling" to Res.drawable.pet_frostling_hatchling,
        "pet_mosskit_egg" to Res.drawable.pet_mosskit_egg,
        "pet_mosskit_hatchling" to Res.drawable.pet_mosskit_hatchling,
        "pet_starwisp_egg" to Res.drawable.pet_starwisp_egg,
        "pet_starwisp_hatchling" to Res.drawable.pet_starwisp_hatchling,
        "pet_ember_newt_egg" to Res.drawable.pet_emberpup_egg,
        "pet_ember_newt_adolescent" to Res.drawable.pet_emberpup_hatchling,
        "pet_bramble_pup_egg" to Res.drawable.pet_mosskit_egg,
        "pet_bramble_pup_adolescent" to Res.drawable.pet_mosskit_hatchling,
        "pet_pebble_tortoise_egg" to Res.drawable.pet_craglet_egg,
        "pet_pebble_tortoise_adolescent" to Res.drawable.pet_craglet_hatchling,
        "pet_rime_fox_egg" to Res.drawable.pet_frostling_egg,
        "pet_rime_fox_adolescent" to Res.drawable.pet_frostling_hatchling,
        "pet_wisp_owl_egg" to Res.drawable.pet_starwisp_egg,
        "pet_wisp_owl_adolescent" to Res.drawable.pet_starwisp_hatchling,
        "pet_magma_drake_adolescent" to Res.drawable.pet_ember_drake_hatchling,
        "village_campfire" to Res.drawable.village_campfire,
    )

    val registeredKeys: Set<String>
        get() = resourcesByKey.keys

    fun drawableOrNull(resourceKey: String): DrawableResource? =
        resourcesByKey[resourceKey]

    fun hasAsset(resourceKey: String): Boolean =
        resourceKey in resourcesByKey
}
