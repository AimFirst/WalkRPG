package com.kinhearth.ui.sprites

import com.kinhearth.generated.resources.Res
import com.kinhearth.generated.resources.boss_astral_eclipse_owl
import com.kinhearth.generated.resources.boss_blightbark_treant
import com.kinhearth.generated.resources.boss_frostbound_leviathan
import com.kinhearth.generated.resources.boss_magma_wyrm
import com.kinhearth.generated.resources.boss_obsidian_colossus
import com.kinhearth.generated.resources.building_alchemy_lab
import com.kinhearth.generated.resources.building_blacksmith
import com.kinhearth.generated.resources.building_pet_sanctuary
import com.kinhearth.generated.resources.building_storehouse
import com.kinhearth.generated.resources.building_watchtower
import com.kinhearth.generated.resources.enemy_bog_wisp
import com.kinhearth.generated.resources.enemy_stone_golem
import com.kinhearth.generated.resources.enemy_thorn_slime
import com.kinhearth.generated.resources.hero_act
import com.kinhearth.generated.resources.hero_boy_act
import com.kinhearth.generated.resources.hero_boy_idle
import com.kinhearth.generated.resources.hero_boy_walk
import com.kinhearth.generated.resources.hero_girl_act
import com.kinhearth.generated.resources.hero_girl_idle
import com.kinhearth.generated.resources.hero_girl_walk
import com.kinhearth.generated.resources.hero_idle
import com.kinhearth.generated.resources.hero_walk
import com.kinhearth.generated.resources.homestead_cabin_tier_1
import com.kinhearth.generated.resources.homestead_cabin_tier_2
import com.kinhearth.generated.resources.homestead_cabin_tier_3
import com.kinhearth.generated.resources.homestead_cabin_tier_4
import com.kinhearth.generated.resources.homestead_cabin_tier_5
import com.kinhearth.generated.resources.item_barkskin_vest
import com.kinhearth.generated.resources.item_beastcaller_bell
import com.kinhearth.generated.resources.item_flint_dagger
import com.kinhearth.generated.resources.item_hearthstone_charm
import com.kinhearth.generated.resources.item_ironshod_greaves
import com.kinhearth.generated.resources.item_oak_club
import com.kinhearth.generated.resources.item_packweaver_cloak
import com.kinhearth.generated.resources.item_stoneguard_plate
import com.kinhearth.generated.resources.item_sunfire_blade
import com.kinhearth.generated.resources.item_swiftleaf_boots
import com.kinhearth.generated.resources.item_wayfinder_lantern
import com.kinhearth.generated.resources.item_windstrider_sandals
import com.kinhearth.generated.resources.node_oak_tree
import com.kinhearth.generated.resources.node_river_boulder
import com.kinhearth.generated.resources.node_sunberry_bush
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
        "boss_astral_eclipse_owl" to Res.drawable.boss_astral_eclipse_owl,
        "boss_blightbark_treant" to Res.drawable.boss_blightbark_treant,
        "boss_frostbound_leviathan" to Res.drawable.boss_frostbound_leviathan,
        "boss_magma_wyrm" to Res.drawable.boss_magma_wyrm,
        "boss_obsidian_colossus" to Res.drawable.boss_obsidian_colossus,
        "building_alchemy_lab" to Res.drawable.building_alchemy_lab,
        "building_blacksmith" to Res.drawable.building_blacksmith,
        "building_pet_sanctuary" to Res.drawable.building_pet_sanctuary,
        "building_storehouse" to Res.drawable.building_storehouse,
        "building_watchtower" to Res.drawable.building_watchtower,
        "enemy_bog_wisp" to Res.drawable.enemy_bog_wisp,
        "enemy_stone_golem" to Res.drawable.enemy_stone_golem,
        "enemy_thorn_slime" to Res.drawable.enemy_thorn_slime,
        "hero_act" to Res.drawable.hero_act,
        "hero_boy_act" to Res.drawable.hero_boy_act,
        "hero_boy_idle" to Res.drawable.hero_boy_idle,
        "hero_boy_walk" to Res.drawable.hero_boy_walk,
        "hero_girl_act" to Res.drawable.hero_girl_act,
        "hero_girl_idle" to Res.drawable.hero_girl_idle,
        "hero_girl_walk" to Res.drawable.hero_girl_walk,
        "hero_idle" to Res.drawable.hero_idle,
        "hero_walk" to Res.drawable.hero_walk,
        "homestead_cabin_tier_1" to Res.drawable.homestead_cabin_tier_1,
        "homestead_cabin_tier_2" to Res.drawable.homestead_cabin_tier_2,
        "homestead_cabin_tier_3" to Res.drawable.homestead_cabin_tier_3,
        "homestead_cabin_tier_4" to Res.drawable.homestead_cabin_tier_4,
        "homestead_cabin_tier_5" to Res.drawable.homestead_cabin_tier_5,
        "item_barkskin_vest" to Res.drawable.item_barkskin_vest,
        "item_beastcaller_bell" to Res.drawable.item_beastcaller_bell,
        "item_flint_dagger" to Res.drawable.item_flint_dagger,
        "item_hearthstone_charm" to Res.drawable.item_hearthstone_charm,
        "item_ironshod_greaves" to Res.drawable.item_ironshod_greaves,
        "item_oak_club" to Res.drawable.item_oak_club,
        "item_packweaver_cloak" to Res.drawable.item_packweaver_cloak,
        "item_stoneguard_plate" to Res.drawable.item_stoneguard_plate,
        "item_sunfire_blade" to Res.drawable.item_sunfire_blade,
        "item_swiftleaf_boots" to Res.drawable.item_swiftleaf_boots,
        "item_wayfinder_lantern" to Res.drawable.item_wayfinder_lantern,
        "item_windstrider_sandals" to Res.drawable.item_windstrider_sandals,
        "node_oak_tree" to Res.drawable.node_oak_tree,
        "node_river_boulder" to Res.drawable.node_river_boulder,
        "node_sunberry_bush" to Res.drawable.node_sunberry_bush,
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
