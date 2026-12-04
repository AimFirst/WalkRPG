package com.kinhearth.ui.sprites

import com.kinhearth.generated.resources.Res
import com.kinhearth.generated.resources.achievement_beast_whisperer
import com.kinhearth.generated.resources.achievement_cartographers
import com.kinhearth.generated.resources.achievement_codex_scholars
import com.kinhearth.generated.resources.achievement_master_artisan
import com.kinhearth.generated.resources.achievement_monster_hunter
import com.kinhearth.generated.resources.achievement_titanslayers
import com.kinhearth.generated.resources.achievement_trailblazer
import com.kinhearth.generated.resources.boss_astral_eclipse_owl
import com.kinhearth.generated.resources.boss_blightbark_treant
import com.kinhearth.generated.resources.boss_frostbound_leviathan
import com.kinhearth.generated.resources.boss_magma_wyrm
import com.kinhearth.generated.resources.boss_obsidian_colossus
import com.kinhearth.generated.resources.building_alchemy_lab
import com.kinhearth.generated.resources.building_alchemy_lab_citadel
import com.kinhearth.generated.resources.building_alchemy_lab_guildhall
import com.kinhearth.generated.resources.building_alchemy_lab_outpost
import com.kinhearth.generated.resources.building_blacksmith
import com.kinhearth.generated.resources.building_blacksmith_citadel
import com.kinhearth.generated.resources.building_blacksmith_guildhall
import com.kinhearth.generated.resources.building_blacksmith_outpost
import com.kinhearth.generated.resources.building_central_campfire
import com.kinhearth.generated.resources.building_central_campfire_citadel
import com.kinhearth.generated.resources.building_central_campfire_guildhall
import com.kinhearth.generated.resources.building_central_campfire_outpost
import com.kinhearth.generated.resources.building_pet_sanctuary
import com.kinhearth.generated.resources.building_pet_sanctuary_citadel
import com.kinhearth.generated.resources.building_pet_sanctuary_guildhall
import com.kinhearth.generated.resources.building_pet_sanctuary_outpost
import com.kinhearth.generated.resources.building_storehouse
import com.kinhearth.generated.resources.building_storehouse_citadel
import com.kinhearth.generated.resources.building_storehouse_guildhall
import com.kinhearth.generated.resources.building_storehouse_outpost
import com.kinhearth.generated.resources.building_watchtower
import com.kinhearth.generated.resources.building_watchtower_citadel
import com.kinhearth.generated.resources.building_watchtower_guildhall
import com.kinhearth.generated.resources.building_watchtower_outpost
import com.kinhearth.generated.resources.enemy_bog_wisp
import com.kinhearth.generated.resources.enemy_bogfang_hound
import com.kinhearth.generated.resources.enemy_bramble_sprite
import com.kinhearth.generated.resources.enemy_frostfang_stalker
import com.kinhearth.generated.resources.enemy_pebble_golem
import com.kinhearth.generated.resources.enemy_prism_golem
import com.kinhearth.generated.resources.enemy_stone_golem
import com.kinhearth.generated.resources.enemy_thorn_slime
import com.kinhearth.generated.resources.enemy_timber_wolf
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
import com.kinhearth.generated.resources.homestead_furniture_alchemist_shelf
import com.kinhearth.generated.resources.homestead_furniture_cozy_bed
import com.kinhearth.generated.resources.homestead_furniture_explorers_desk
import com.kinhearth.generated.resources.homestead_furniture_pet_cushion
import com.kinhearth.generated.resources.item_amber_nectar_treat
import com.kinhearth.generated.resources.item_barkskin_vest
import com.kinhearth.generated.resources.item_beastcaller_bell
import com.kinhearth.generated.resources.item_egg_shard
import com.kinhearth.generated.resources.item_ember_spice_biscuit
import com.kinhearth.generated.resources.item_flint_dagger
import com.kinhearth.generated.resources.item_frostmint_wafer
import com.kinhearth.generated.resources.item_glacierforged_mail
import com.kinhearth.generated.resources.item_hearthstone_charm
import com.kinhearth.generated.resources.item_hunter_renown
import com.kinhearth.generated.resources.item_iron_ore
import com.kinhearth.generated.resources.item_ironshod_greaves
import com.kinhearth.generated.resources.item_monster_trophy_t1
import com.kinhearth.generated.resources.item_monster_trophy_t2
import com.kinhearth.generated.resources.item_monster_trophy_t3
import com.kinhearth.generated.resources.item_oak_club
import com.kinhearth.generated.resources.item_oak_wood
import com.kinhearth.generated.resources.item_packweaver_cloak
import com.kinhearth.generated.resources.item_river_stone
import com.kinhearth.generated.resources.item_scouting_points
import com.kinhearth.generated.resources.item_starfrost_blade
import com.kinhearth.generated.resources.item_starlight_aegis_rune
import com.kinhearth.generated.resources.item_starlight_honey_drop
import com.kinhearth.generated.resources.item_starlight_shard
import com.kinhearth.generated.resources.item_stoneguard_plate
import com.kinhearth.generated.resources.item_sunberry
import com.kinhearth.generated.resources.item_sunberry_tart
import com.kinhearth.generated.resources.item_sunfire_blade
import com.kinhearth.generated.resources.item_swiftleaf_boots
import com.kinhearth.generated.resources.item_tier_2_essence
import com.kinhearth.generated.resources.item_tier_3_essence
import com.kinhearth.generated.resources.item_trailblazers_stew
import com.kinhearth.generated.resources.item_wayfinder_lantern
import com.kinhearth.generated.resources.item_windstrider_sandals
import com.kinhearth.generated.resources.node_crystal_vein
import com.kinhearth.generated.resources.node_frost_herb
import com.kinhearth.generated.resources.node_iron_vein
import com.kinhearth.generated.resources.node_oak_tree
import com.kinhearth.generated.resources.node_river_boulder
import com.kinhearth.generated.resources.node_sunberry_bush
import com.kinhearth.generated.resources.pet_bramble_pup_adolescent
import com.kinhearth.generated.resources.pet_bramble_pup_adult
import com.kinhearth.generated.resources.pet_bramble_pup_egg
import com.kinhearth.generated.resources.pet_bramble_pup_teen
import com.kinhearth.generated.resources.pet_cinder_stag_adolescent
import com.kinhearth.generated.resources.pet_cinder_stag_adult
import com.kinhearth.generated.resources.pet_cinder_stag_egg
import com.kinhearth.generated.resources.pet_cinder_stag_teen
import com.kinhearth.generated.resources.pet_craglet_egg
import com.kinhearth.generated.resources.pet_craglet_hatchling
import com.kinhearth.generated.resources.pet_elderwood_treant_adolescent
import com.kinhearth.generated.resources.pet_elderwood_treant_adult
import com.kinhearth.generated.resources.pet_elderwood_treant_egg
import com.kinhearth.generated.resources.pet_elderwood_treant_teen
import com.kinhearth.generated.resources.pet_ember_drake_hatchling
import com.kinhearth.generated.resources.pet_ember_newt_adolescent
import com.kinhearth.generated.resources.pet_ember_newt_adult
import com.kinhearth.generated.resources.pet_ember_newt_egg
import com.kinhearth.generated.resources.pet_ember_newt_teen
import com.kinhearth.generated.resources.pet_emberpup_egg
import com.kinhearth.generated.resources.pet_emberpup_hatchling
import com.kinhearth.generated.resources.pet_frostling_egg
import com.kinhearth.generated.resources.pet_frostling_hatchling
import com.kinhearth.generated.resources.pet_glacier_bear_adolescent
import com.kinhearth.generated.resources.pet_glacier_bear_adult
import com.kinhearth.generated.resources.pet_glacier_bear_egg
import com.kinhearth.generated.resources.pet_glacier_bear_teen
import com.kinhearth.generated.resources.pet_magma_drake_adolescent
import com.kinhearth.generated.resources.pet_magma_drake_adult
import com.kinhearth.generated.resources.pet_magma_drake_egg
import com.kinhearth.generated.resources.pet_magma_drake_teen
import com.kinhearth.generated.resources.pet_moonlight_moth_adolescent
import com.kinhearth.generated.resources.pet_moonlight_moth_adult
import com.kinhearth.generated.resources.pet_moonlight_moth_egg
import com.kinhearth.generated.resources.pet_moonlight_moth_teen
import com.kinhearth.generated.resources.pet_mosskit_egg
import com.kinhearth.generated.resources.pet_mosskit_hatchling
import com.kinhearth.generated.resources.pet_pebble_tortoise_adolescent
import com.kinhearth.generated.resources.pet_pebble_tortoise_adult
import com.kinhearth.generated.resources.pet_pebble_tortoise_egg
import com.kinhearth.generated.resources.pet_pebble_tortoise_teen
import com.kinhearth.generated.resources.pet_prism_leviathan_adolescent
import com.kinhearth.generated.resources.pet_prism_leviathan_adult
import com.kinhearth.generated.resources.pet_prism_leviathan_egg
import com.kinhearth.generated.resources.pet_prism_leviathan_teen
import com.kinhearth.generated.resources.pet_rime_fox_adolescent
import com.kinhearth.generated.resources.pet_rime_fox_adult
import com.kinhearth.generated.resources.pet_rime_fox_egg
import com.kinhearth.generated.resources.pet_rime_fox_teen
import com.kinhearth.generated.resources.pet_sovereign_chimera_adolescent
import com.kinhearth.generated.resources.pet_sovereign_chimera_adult
import com.kinhearth.generated.resources.pet_sovereign_chimera_egg
import com.kinhearth.generated.resources.pet_sovereign_chimera_teen
import com.kinhearth.generated.resources.pet_starfire_phoenix_adolescent
import com.kinhearth.generated.resources.pet_starfire_phoenix_adult
import com.kinhearth.generated.resources.pet_starfire_phoenix_egg
import com.kinhearth.generated.resources.pet_starfire_phoenix_teen
import com.kinhearth.generated.resources.pet_starwisp_egg
import com.kinhearth.generated.resources.pet_starwisp_hatchling
import com.kinhearth.generated.resources.pet_steam_otter_adolescent
import com.kinhearth.generated.resources.pet_steam_otter_adult
import com.kinhearth.generated.resources.pet_steam_otter_egg
import com.kinhearth.generated.resources.pet_steam_otter_teen
import com.kinhearth.generated.resources.pet_wisp_owl_adolescent
import com.kinhearth.generated.resources.pet_wisp_owl_adult
import com.kinhearth.generated.resources.pet_wisp_owl_egg
import com.kinhearth.generated.resources.pet_wisp_owl_teen
import com.kinhearth.generated.resources.quest_daily_craft_1_item
import com.kinhearth.generated.resources.quest_daily_craft_2_items
import com.kinhearth.generated.resources.quest_daily_deal_250_boss_damage
import com.kinhearth.generated.resources.quest_daily_defeat_6_monsters
import com.kinhearth.generated.resources.quest_daily_donate_30_materials
import com.kinhearth.generated.resources.quest_daily_donate_50_materials
import com.kinhearth.generated.resources.quest_daily_feed_2_treats
import com.kinhearth.generated.resources.quest_daily_supply_chest
import com.kinhearth.generated.resources.quest_daily_walk_2000_steps
import com.kinhearth.generated.resources.quest_daily_walk_3000_steps
import com.kinhearth.generated.resources.quest_onboarding_craft_gear
import com.kinhearth.generated.resources.quest_onboarding_damage_world_boss
import com.kinhearth.generated.resources.quest_onboarding_dispel_mist_hex
import com.kinhearth.generated.resources.quest_onboarding_donate_storehouse
import com.kinhearth.generated.resources.quest_onboarding_equip_starter_pet
import com.kinhearth.generated.resources.quest_onboarding_feed_favorite_treat
import com.kinhearth.generated.resources.quest_onboarding_fuse_adult_pets
import com.kinhearth.generated.resources.quest_onboarding_hatch_egg
import com.kinhearth.generated.resources.quest_onboarding_send_expedition
import com.kinhearth.generated.resources.quest_onboarding_walk_whispering_woods
import com.kinhearth.generated.resources.quest_tribe_tribe_walk_10000_steps
import com.kinhearth.generated.resources.quest_tribe_tribe_win_6_bounties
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
        "achievement_beast_whisperer" to Res.drawable.achievement_beast_whisperer,
        "achievement_cartographers" to Res.drawable.achievement_cartographers,
        "achievement_codex_scholars" to Res.drawable.achievement_codex_scholars,
        "achievement_master_artisan" to Res.drawable.achievement_master_artisan,
        "achievement_monster_hunter" to Res.drawable.achievement_monster_hunter,
        "achievement_titanslayers" to Res.drawable.achievement_titanslayers,
        "achievement_trailblazer" to Res.drawable.achievement_trailblazer,
        "boss_astral_eclipse_owl" to Res.drawable.boss_astral_eclipse_owl,
        "boss_blightbark_treant" to Res.drawable.boss_blightbark_treant,
        "boss_frostbound_leviathan" to Res.drawable.boss_frostbound_leviathan,
        "boss_magma_wyrm" to Res.drawable.boss_magma_wyrm,
        "boss_obsidian_colossus" to Res.drawable.boss_obsidian_colossus,
        "building_alchemy_lab" to Res.drawable.building_alchemy_lab,
        "building_alchemy_lab_citadel" to Res.drawable.building_alchemy_lab_citadel,
        "building_alchemy_lab_guildhall" to Res.drawable.building_alchemy_lab_guildhall,
        "building_alchemy_lab_outpost" to Res.drawable.building_alchemy_lab_outpost,
        "building_blacksmith" to Res.drawable.building_blacksmith,
        "building_blacksmith_citadel" to Res.drawable.building_blacksmith_citadel,
        "building_blacksmith_guildhall" to Res.drawable.building_blacksmith_guildhall,
        "building_blacksmith_outpost" to Res.drawable.building_blacksmith_outpost,
        "building_central_campfire" to Res.drawable.building_central_campfire,
        "building_central_campfire_citadel" to Res.drawable.building_central_campfire_citadel,
        "building_central_campfire_guildhall" to Res.drawable.building_central_campfire_guildhall,
        "building_central_campfire_outpost" to Res.drawable.building_central_campfire_outpost,
        "building_pet_sanctuary" to Res.drawable.building_pet_sanctuary,
        "building_pet_sanctuary_citadel" to Res.drawable.building_pet_sanctuary_citadel,
        "building_pet_sanctuary_guildhall" to Res.drawable.building_pet_sanctuary_guildhall,
        "building_pet_sanctuary_outpost" to Res.drawable.building_pet_sanctuary_outpost,
        "building_storehouse" to Res.drawable.building_storehouse,
        "building_storehouse_citadel" to Res.drawable.building_storehouse_citadel,
        "building_storehouse_guildhall" to Res.drawable.building_storehouse_guildhall,
        "building_storehouse_outpost" to Res.drawable.building_storehouse_outpost,
        "building_watchtower" to Res.drawable.building_watchtower,
        "building_watchtower_citadel" to Res.drawable.building_watchtower_citadel,
        "building_watchtower_guildhall" to Res.drawable.building_watchtower_guildhall,
        "building_watchtower_outpost" to Res.drawable.building_watchtower_outpost,
        "enemy_bog_wisp" to Res.drawable.enemy_bog_wisp,
        "enemy_bogfang_hound" to Res.drawable.enemy_bogfang_hound,
        "enemy_bramble_sprite" to Res.drawable.enemy_bramble_sprite,
        "enemy_frostfang_stalker" to Res.drawable.enemy_frostfang_stalker,
        "enemy_pebble_golem" to Res.drawable.enemy_pebble_golem,
        "enemy_prism_golem" to Res.drawable.enemy_prism_golem,
        "enemy_stone_golem" to Res.drawable.enemy_stone_golem,
        "enemy_thorn_slime" to Res.drawable.enemy_thorn_slime,
        "enemy_timber_wolf" to Res.drawable.enemy_timber_wolf,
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
        "homestead_furniture_alchemist_shelf" to Res.drawable.homestead_furniture_alchemist_shelf,
        "homestead_furniture_cozy_bed" to Res.drawable.homestead_furniture_cozy_bed,
        "homestead_furniture_explorers_desk" to Res.drawable.homestead_furniture_explorers_desk,
        "homestead_furniture_pet_cushion" to Res.drawable.homestead_furniture_pet_cushion,
        "item_amber_nectar_treat" to Res.drawable.item_amber_nectar_treat,
        "item_barkskin_vest" to Res.drawable.item_barkskin_vest,
        "item_beastcaller_bell" to Res.drawable.item_beastcaller_bell,
        "item_egg_shard" to Res.drawable.item_egg_shard,
        "item_ember_spice_biscuit" to Res.drawable.item_ember_spice_biscuit,
        "item_flint_dagger" to Res.drawable.item_flint_dagger,
        "item_frostmint_wafer" to Res.drawable.item_frostmint_wafer,
        "item_glacierforged_mail" to Res.drawable.item_glacierforged_mail,
        "item_hearthstone_charm" to Res.drawable.item_hearthstone_charm,
        "item_hunter_renown" to Res.drawable.item_hunter_renown,
        "item_iron_ore" to Res.drawable.item_iron_ore,
        "item_ironshod_greaves" to Res.drawable.item_ironshod_greaves,
        "item_monster_trophy_t1" to Res.drawable.item_monster_trophy_t1,
        "item_monster_trophy_t2" to Res.drawable.item_monster_trophy_t2,
        "item_monster_trophy_t3" to Res.drawable.item_monster_trophy_t3,
        "item_oak_club" to Res.drawable.item_oak_club,
        "item_oak_wood" to Res.drawable.item_oak_wood,
        "item_packweaver_cloak" to Res.drawable.item_packweaver_cloak,
        "item_river_stone" to Res.drawable.item_river_stone,
        "item_scouting_points" to Res.drawable.item_scouting_points,
        "item_starfrost_blade" to Res.drawable.item_starfrost_blade,
        "item_starlight_aegis_rune" to Res.drawable.item_starlight_aegis_rune,
        "item_starlight_honey_drop" to Res.drawable.item_starlight_honey_drop,
        "item_starlight_shard" to Res.drawable.item_starlight_shard,
        "item_stoneguard_plate" to Res.drawable.item_stoneguard_plate,
        "item_sunberry" to Res.drawable.item_sunberry,
        "item_sunberry_tart" to Res.drawable.item_sunberry_tart,
        "item_sunfire_blade" to Res.drawable.item_sunfire_blade,
        "item_swiftleaf_boots" to Res.drawable.item_swiftleaf_boots,
        "item_tier_2_essence" to Res.drawable.item_tier_2_essence,
        "item_tier_3_essence" to Res.drawable.item_tier_3_essence,
        "item_trailblazers_stew" to Res.drawable.item_trailblazers_stew,
        "item_wayfinder_lantern" to Res.drawable.item_wayfinder_lantern,
        "item_windstrider_sandals" to Res.drawable.item_windstrider_sandals,
        "node_crystal_vein" to Res.drawable.node_crystal_vein,
        "node_frost_herb" to Res.drawable.node_frost_herb,
        "node_iron_vein" to Res.drawable.node_iron_vein,
        "node_oak_tree" to Res.drawable.node_oak_tree,
        "node_river_boulder" to Res.drawable.node_river_boulder,
        "node_sunberry_bush" to Res.drawable.node_sunberry_bush,
        "pet_bramble_pup_adolescent" to Res.drawable.pet_bramble_pup_adolescent,
        "pet_bramble_pup_adult" to Res.drawable.pet_bramble_pup_adult,
        "pet_bramble_pup_egg" to Res.drawable.pet_bramble_pup_egg,
        "pet_bramble_pup_teen" to Res.drawable.pet_bramble_pup_teen,
        "pet_cinder_stag_adolescent" to Res.drawable.pet_cinder_stag_adolescent,
        "pet_cinder_stag_adult" to Res.drawable.pet_cinder_stag_adult,
        "pet_cinder_stag_egg" to Res.drawable.pet_cinder_stag_egg,
        "pet_cinder_stag_teen" to Res.drawable.pet_cinder_stag_teen,
        "pet_craglet_egg" to Res.drawable.pet_craglet_egg,
        "pet_craglet_hatchling" to Res.drawable.pet_craglet_hatchling,
        "pet_elderwood_treant_adolescent" to Res.drawable.pet_elderwood_treant_adolescent,
        "pet_elderwood_treant_adult" to Res.drawable.pet_elderwood_treant_adult,
        "pet_elderwood_treant_egg" to Res.drawable.pet_elderwood_treant_egg,
        "pet_elderwood_treant_teen" to Res.drawable.pet_elderwood_treant_teen,
        "pet_ember_drake_hatchling" to Res.drawable.pet_ember_drake_hatchling,
        "pet_ember_newt_adolescent" to Res.drawable.pet_ember_newt_adolescent,
        "pet_ember_newt_adult" to Res.drawable.pet_ember_newt_adult,
        "pet_ember_newt_egg" to Res.drawable.pet_ember_newt_egg,
        "pet_ember_newt_teen" to Res.drawable.pet_ember_newt_teen,
        "pet_emberpup_egg" to Res.drawable.pet_emberpup_egg,
        "pet_emberpup_hatchling" to Res.drawable.pet_emberpup_hatchling,
        "pet_frostling_egg" to Res.drawable.pet_frostling_egg,
        "pet_frostling_hatchling" to Res.drawable.pet_frostling_hatchling,
        "pet_glacier_bear_adolescent" to Res.drawable.pet_glacier_bear_adolescent,
        "pet_glacier_bear_adult" to Res.drawable.pet_glacier_bear_adult,
        "pet_glacier_bear_egg" to Res.drawable.pet_glacier_bear_egg,
        "pet_glacier_bear_teen" to Res.drawable.pet_glacier_bear_teen,
        "pet_magma_drake_adolescent" to Res.drawable.pet_magma_drake_adolescent,
        "pet_magma_drake_adult" to Res.drawable.pet_magma_drake_adult,
        "pet_magma_drake_egg" to Res.drawable.pet_magma_drake_egg,
        "pet_magma_drake_teen" to Res.drawable.pet_magma_drake_teen,
        "pet_moonlight_moth_adolescent" to Res.drawable.pet_moonlight_moth_adolescent,
        "pet_moonlight_moth_adult" to Res.drawable.pet_moonlight_moth_adult,
        "pet_moonlight_moth_egg" to Res.drawable.pet_moonlight_moth_egg,
        "pet_moonlight_moth_teen" to Res.drawable.pet_moonlight_moth_teen,
        "pet_mosskit_egg" to Res.drawable.pet_mosskit_egg,
        "pet_mosskit_hatchling" to Res.drawable.pet_mosskit_hatchling,
        "pet_pebble_tortoise_adolescent" to Res.drawable.pet_pebble_tortoise_adolescent,
        "pet_pebble_tortoise_adult" to Res.drawable.pet_pebble_tortoise_adult,
        "pet_pebble_tortoise_egg" to Res.drawable.pet_pebble_tortoise_egg,
        "pet_pebble_tortoise_teen" to Res.drawable.pet_pebble_tortoise_teen,
        "pet_prism_leviathan_adolescent" to Res.drawable.pet_prism_leviathan_adolescent,
        "pet_prism_leviathan_adult" to Res.drawable.pet_prism_leviathan_adult,
        "pet_prism_leviathan_egg" to Res.drawable.pet_prism_leviathan_egg,
        "pet_prism_leviathan_teen" to Res.drawable.pet_prism_leviathan_teen,
        "pet_rime_fox_adolescent" to Res.drawable.pet_rime_fox_adolescent,
        "pet_rime_fox_adult" to Res.drawable.pet_rime_fox_adult,
        "pet_rime_fox_egg" to Res.drawable.pet_rime_fox_egg,
        "pet_rime_fox_teen" to Res.drawable.pet_rime_fox_teen,
        "pet_sovereign_chimera_adolescent" to Res.drawable.pet_sovereign_chimera_adolescent,
        "pet_sovereign_chimera_adult" to Res.drawable.pet_sovereign_chimera_adult,
        "pet_sovereign_chimera_egg" to Res.drawable.pet_sovereign_chimera_egg,
        "pet_sovereign_chimera_teen" to Res.drawable.pet_sovereign_chimera_teen,
        "pet_starfire_phoenix_adolescent" to Res.drawable.pet_starfire_phoenix_adolescent,
        "pet_starfire_phoenix_adult" to Res.drawable.pet_starfire_phoenix_adult,
        "pet_starfire_phoenix_egg" to Res.drawable.pet_starfire_phoenix_egg,
        "pet_starfire_phoenix_teen" to Res.drawable.pet_starfire_phoenix_teen,
        "pet_starwisp_egg" to Res.drawable.pet_starwisp_egg,
        "pet_starwisp_hatchling" to Res.drawable.pet_starwisp_hatchling,
        "pet_steam_otter_adolescent" to Res.drawable.pet_steam_otter_adolescent,
        "pet_steam_otter_adult" to Res.drawable.pet_steam_otter_adult,
        "pet_steam_otter_egg" to Res.drawable.pet_steam_otter_egg,
        "pet_steam_otter_teen" to Res.drawable.pet_steam_otter_teen,
        "pet_wisp_owl_adolescent" to Res.drawable.pet_wisp_owl_adolescent,
        "pet_wisp_owl_adult" to Res.drawable.pet_wisp_owl_adult,
        "pet_wisp_owl_egg" to Res.drawable.pet_wisp_owl_egg,
        "pet_wisp_owl_teen" to Res.drawable.pet_wisp_owl_teen,
        "quest_daily_craft_1_item" to Res.drawable.quest_daily_craft_1_item,
        "quest_daily_craft_2_items" to Res.drawable.quest_daily_craft_2_items,
        "quest_daily_deal_250_boss_damage" to Res.drawable.quest_daily_deal_250_boss_damage,
        "quest_daily_defeat_6_monsters" to Res.drawable.quest_daily_defeat_6_monsters,
        "quest_daily_donate_30_materials" to Res.drawable.quest_daily_donate_30_materials,
        "quest_daily_donate_50_materials" to Res.drawable.quest_daily_donate_50_materials,
        "quest_daily_feed_2_treats" to Res.drawable.quest_daily_feed_2_treats,
        "quest_daily_supply_chest" to Res.drawable.quest_daily_supply_chest,
        "quest_daily_walk_2000_steps" to Res.drawable.quest_daily_walk_2000_steps,
        "quest_daily_walk_3000_steps" to Res.drawable.quest_daily_walk_3000_steps,
        "quest_onboarding_craft_gear" to Res.drawable.quest_onboarding_craft_gear,
        "quest_onboarding_damage_world_boss" to Res.drawable.quest_onboarding_damage_world_boss,
        "quest_onboarding_dispel_mist_hex" to Res.drawable.quest_onboarding_dispel_mist_hex,
        "quest_onboarding_donate_storehouse" to Res.drawable.quest_onboarding_donate_storehouse,
        "quest_onboarding_equip_starter_pet" to Res.drawable.quest_onboarding_equip_starter_pet,
        "quest_onboarding_feed_favorite_treat" to Res.drawable.quest_onboarding_feed_favorite_treat,
        "quest_onboarding_fuse_adult_pets" to Res.drawable.quest_onboarding_fuse_adult_pets,
        "quest_onboarding_hatch_egg" to Res.drawable.quest_onboarding_hatch_egg,
        "quest_onboarding_send_expedition" to Res.drawable.quest_onboarding_send_expedition,
        "quest_onboarding_walk_whispering_woods" to Res.drawable.quest_onboarding_walk_whispering_woods,
        "quest_tribe_tribe_walk_10000_steps" to Res.drawable.quest_tribe_tribe_walk_10000_steps,
        "quest_tribe_tribe_win_6_bounties" to Res.drawable.quest_tribe_tribe_win_6_bounties,
        "village_campfire" to Res.drawable.village_campfire,
    )

    val registeredKeys: Set<String>
        get() = resourcesByKey.keys

    fun drawableOrNull(resourceKey: String): DrawableResource? =
        resourcesByKey[resourceKey]

    fun hasAsset(resourceKey: String): Boolean =
        resourceKey in resourcesByKey
}
