package com.kinhearth.ui.sprites

import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.kinhearth.domain.catalog.PetElement
import com.kinhearth.domain.catalog.PetRarity
import com.kinhearth.domain.catalog.PetSpeciesCatalog
import com.kinhearth.domain.catalog.PetSpeciesInfo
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
import com.kinhearth.generated.resources.enemy_astral_wraith
import com.kinhearth.generated.resources.enemy_bog_wisp
import com.kinhearth.generated.resources.enemy_bogfang_hound
import com.kinhearth.generated.resources.enemy_bramble_sprite
import com.kinhearth.generated.resources.enemy_frostfang_stalker
import com.kinhearth.generated.resources.enemy_magma_hound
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
import com.kinhearth.generated.resources.item_astral_ambrosia
import com.kinhearth.generated.resources.item_astral_crown_relic
import com.kinhearth.generated.resources.item_astral_sovereign_blade
import com.kinhearth.generated.resources.item_barkskin_vest
import com.kinhearth.generated.resources.item_beastcaller_bell
import com.kinhearth.generated.resources.item_caldera_cinder_cake
import com.kinhearth.generated.resources.item_caldera_ember_sigil
import com.kinhearth.generated.resources.item_caldera_greatsword
import com.kinhearth.generated.resources.item_celestial_stride_greaves
import com.kinhearth.generated.resources.item_cinderstep_sabatons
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
import com.kinhearth.generated.resources.item_monster_trophy_t4
import com.kinhearth.generated.resources.item_monster_trophy_t5
import com.kinhearth.generated.resources.item_oak_club
import com.kinhearth.generated.resources.item_oak_wood
import com.kinhearth.generated.resources.item_obsidian_aegis_plate
import com.kinhearth.generated.resources.item_packweaver_cloak
import com.kinhearth.generated.resources.item_river_stone
import com.kinhearth.generated.resources.item_rune_astral
import com.kinhearth.generated.resources.item_rune_ember
import com.kinhearth.generated.resources.item_rune_frost
import com.kinhearth.generated.resources.item_rune_gale
import com.kinhearth.generated.resources.item_rune_terra
import com.kinhearth.generated.resources.item_scouting_points
import com.kinhearth.generated.resources.item_starfrost_blade
import com.kinhearth.generated.resources.item_starlight_aegis_rune
import com.kinhearth.generated.resources.item_starlight_honey_drop
import com.kinhearth.generated.resources.item_starlight_shard
import com.kinhearth.generated.resources.item_starweaver_regalia
import com.kinhearth.generated.resources.item_stoneguard_plate
import com.kinhearth.generated.resources.item_sunberry
import com.kinhearth.generated.resources.item_sunberry_tart
import com.kinhearth.generated.resources.item_sunfire_blade
import com.kinhearth.generated.resources.item_swiftleaf_boots
import com.kinhearth.generated.resources.item_tier_2_essence
import com.kinhearth.generated.resources.item_tier_3_essence
import com.kinhearth.generated.resources.item_tier_4_essence
import com.kinhearth.generated.resources.item_tier_5_essence
import com.kinhearth.generated.resources.item_trailblazers_stew
import com.kinhearth.generated.resources.item_wayfinder_lantern
import com.kinhearth.generated.resources.item_windstrider_sandals
import com.kinhearth.generated.resources.node_astral_obelisk
import com.kinhearth.generated.resources.node_crystal_vein
import com.kinhearth.generated.resources.node_frost_herb
import com.kinhearth.generated.resources.node_iron_vein
import com.kinhearth.generated.resources.node_magma_vent
import com.kinhearth.generated.resources.node_oak_tree
import com.kinhearth.generated.resources.node_river_boulder
import com.kinhearth.generated.resources.node_sunberry_bush
import com.kinhearth.generated.resources.pet_ashwing_griffin_adolescent
import com.kinhearth.generated.resources.pet_ashwing_griffin_adult
import com.kinhearth.generated.resources.pet_ashwing_griffin_egg
import com.kinhearth.generated.resources.pet_ashwing_griffin_teen
import com.kinhearth.generated.resources.pet_aurora_fox_adolescent
import com.kinhearth.generated.resources.pet_aurora_fox_adult
import com.kinhearth.generated.resources.pet_aurora_fox_egg
import com.kinhearth.generated.resources.pet_aurora_fox_teen
import com.kinhearth.generated.resources.pet_blizzard_falcon_adolescent
import com.kinhearth.generated.resources.pet_blizzard_falcon_adult
import com.kinhearth.generated.resources.pet_blizzard_falcon_egg
import com.kinhearth.generated.resources.pet_blizzard_falcon_teen
import com.kinhearth.generated.resources.pet_bramble_pup_adolescent
import com.kinhearth.generated.resources.pet_bramble_pup_adult
import com.kinhearth.generated.resources.pet_bramble_pup_egg
import com.kinhearth.generated.resources.pet_bramble_pup_teen
import com.kinhearth.generated.resources.pet_cinder_stag_adolescent
import com.kinhearth.generated.resources.pet_cinder_stag_adult
import com.kinhearth.generated.resources.pet_cinder_stag_egg
import com.kinhearth.generated.resources.pet_cinder_stag_teen
import com.kinhearth.generated.resources.pet_comet_lynx_adolescent
import com.kinhearth.generated.resources.pet_comet_lynx_adult
import com.kinhearth.generated.resources.pet_comet_lynx_egg
import com.kinhearth.generated.resources.pet_comet_lynx_teen
import com.kinhearth.generated.resources.pet_craglet_egg
import com.kinhearth.generated.resources.pet_craglet_hatchling
import com.kinhearth.generated.resources.pet_dustdevil_badger_adolescent
import com.kinhearth.generated.resources.pet_dustdevil_badger_adult
import com.kinhearth.generated.resources.pet_dustdevil_badger_egg
import com.kinhearth.generated.resources.pet_dustdevil_badger_teen
import com.kinhearth.generated.resources.pet_eclipse_seraph_adolescent
import com.kinhearth.generated.resources.pet_eclipse_seraph_adult
import com.kinhearth.generated.resources.pet_eclipse_seraph_egg
import com.kinhearth.generated.resources.pet_eclipse_seraph_teen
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
import com.kinhearth.generated.resources.pet_geyser_salamander_adolescent
import com.kinhearth.generated.resources.pet_geyser_salamander_adult
import com.kinhearth.generated.resources.pet_geyser_salamander_egg
import com.kinhearth.generated.resources.pet_geyser_salamander_teen
import com.kinhearth.generated.resources.pet_glacier_bear_adolescent
import com.kinhearth.generated.resources.pet_glacier_bear_adult
import com.kinhearth.generated.resources.pet_glacier_bear_egg
import com.kinhearth.generated.resources.pet_glacier_bear_teen
import com.kinhearth.generated.resources.pet_hailcrest_owl_adolescent
import com.kinhearth.generated.resources.pet_hailcrest_owl_adult
import com.kinhearth.generated.resources.pet_hailcrest_owl_egg
import com.kinhearth.generated.resources.pet_hailcrest_owl_teen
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
import com.kinhearth.generated.resources.pet_nebula_swallow_adolescent
import com.kinhearth.generated.resources.pet_nebula_swallow_adult
import com.kinhearth.generated.resources.pet_nebula_swallow_egg
import com.kinhearth.generated.resources.pet_nebula_swallow_teen
import com.kinhearth.generated.resources.pet_pebble_tortoise_adolescent
import com.kinhearth.generated.resources.pet_pebble_tortoise_adult
import com.kinhearth.generated.resources.pet_pebble_tortoise_egg
import com.kinhearth.generated.resources.pet_pebble_tortoise_teen
import com.kinhearth.generated.resources.pet_permafrost_stag_adolescent
import com.kinhearth.generated.resources.pet_permafrost_stag_adult
import com.kinhearth.generated.resources.pet_permafrost_stag_egg
import com.kinhearth.generated.resources.pet_permafrost_stag_teen
import com.kinhearth.generated.resources.pet_prism_leviathan_adolescent
import com.kinhearth.generated.resources.pet_prism_leviathan_adult
import com.kinhearth.generated.resources.pet_prism_leviathan_egg
import com.kinhearth.generated.resources.pet_prism_leviathan_teen
import com.kinhearth.generated.resources.pet_rime_fox_adolescent
import com.kinhearth.generated.resources.pet_rime_fox_adult
import com.kinhearth.generated.resources.pet_rime_fox_egg
import com.kinhearth.generated.resources.pet_rime_fox_teen
import com.kinhearth.generated.resources.pet_runestone_tortoise_adolescent
import com.kinhearth.generated.resources.pet_runestone_tortoise_adult
import com.kinhearth.generated.resources.pet_runestone_tortoise_egg
import com.kinhearth.generated.resources.pet_runestone_tortoise_teen
import com.kinhearth.generated.resources.pet_sirocco_jackal_adolescent
import com.kinhearth.generated.resources.pet_sirocco_jackal_adult
import com.kinhearth.generated.resources.pet_sirocco_jackal_egg
import com.kinhearth.generated.resources.pet_sirocco_jackal_teen
import com.kinhearth.generated.resources.pet_solaris_wyvern_adolescent
import com.kinhearth.generated.resources.pet_solaris_wyvern_adult
import com.kinhearth.generated.resources.pet_solaris_wyvern_egg
import com.kinhearth.generated.resources.pet_solaris_wyvern_teen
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
import com.kinhearth.generated.resources.pet_tempest_colossus_adolescent
import com.kinhearth.generated.resources.pet_tempest_colossus_adult
import com.kinhearth.generated.resources.pet_tempest_colossus_egg
import com.kinhearth.generated.resources.pet_tempest_colossus_teen
import com.kinhearth.generated.resources.pet_voidstride_crane_adolescent
import com.kinhearth.generated.resources.pet_voidstride_crane_adult
import com.kinhearth.generated.resources.pet_voidstride_crane_egg
import com.kinhearth.generated.resources.pet_voidstride_crane_teen
import com.kinhearth.generated.resources.pet_wisp_owl_adolescent
import com.kinhearth.generated.resources.pet_wisp_owl_adult
import com.kinhearth.generated.resources.pet_wisp_owl_egg
import com.kinhearth.generated.resources.pet_wisp_owl_teen
import com.kinhearth.generated.resources.pet_worldroot_dragon_adolescent
import com.kinhearth.generated.resources.pet_worldroot_dragon_adult
import com.kinhearth.generated.resources.pet_worldroot_dragon_egg
import com.kinhearth.generated.resources.pet_worldroot_dragon_teen
import com.kinhearth.generated.resources.pet_zephyr_lynx_adolescent
import com.kinhearth.generated.resources.pet_zephyr_lynx_adult
import com.kinhearth.generated.resources.pet_zephyr_lynx_egg
import com.kinhearth.generated.resources.pet_zephyr_lynx_teen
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
 * Central mapping from [SpriteSpec.resourceKey] to generated Compose Multiplatform [DrawableResource]s,
 * plus [AscendedVisualSpec] registrations for all 30 Ascended companion variants.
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
        "enemy_astral_wraith" to Res.drawable.enemy_astral_wraith,
        "enemy_bog_wisp" to Res.drawable.enemy_bog_wisp,
        "enemy_bogfang_hound" to Res.drawable.enemy_bogfang_hound,
        "enemy_bramble_sprite" to Res.drawable.enemy_bramble_sprite,
        "enemy_frostfang_stalker" to Res.drawable.enemy_frostfang_stalker,
        "enemy_magma_hound" to Res.drawable.enemy_magma_hound,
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
        "item_astral_ambrosia" to Res.drawable.item_astral_ambrosia,
        "item_astral_crown_relic" to Res.drawable.item_astral_crown_relic,
        "item_astral_sovereign_blade" to Res.drawable.item_astral_sovereign_blade,
        "item_barkskin_vest" to Res.drawable.item_barkskin_vest,
        "item_beastcaller_bell" to Res.drawable.item_beastcaller_bell,
        "item_caldera_cinder_cake" to Res.drawable.item_caldera_cinder_cake,
        "item_caldera_ember_sigil" to Res.drawable.item_caldera_ember_sigil,
        "item_caldera_greatsword" to Res.drawable.item_caldera_greatsword,
        "item_celestial_stride_greaves" to Res.drawable.item_celestial_stride_greaves,
        "item_cinderstep_sabatons" to Res.drawable.item_cinderstep_sabatons,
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
        "item_monster_trophy_t4" to Res.drawable.item_monster_trophy_t4,
        "item_monster_trophy_t5" to Res.drawable.item_monster_trophy_t5,
        "item_oak_club" to Res.drawable.item_oak_club,
        "item_oak_wood" to Res.drawable.item_oak_wood,
        "item_obsidian_aegis_plate" to Res.drawable.item_obsidian_aegis_plate,
        "item_packweaver_cloak" to Res.drawable.item_packweaver_cloak,
        "item_river_stone" to Res.drawable.item_river_stone,
        "item_rune_astral" to Res.drawable.item_rune_astral,
        "item_rune_ember" to Res.drawable.item_rune_ember,
        "item_rune_frost" to Res.drawable.item_rune_frost,
        "item_rune_gale" to Res.drawable.item_rune_gale,
        "item_rune_terra" to Res.drawable.item_rune_terra,
        "item_scouting_points" to Res.drawable.item_scouting_points,
        "item_starfrost_blade" to Res.drawable.item_starfrost_blade,
        "item_starlight_aegis_rune" to Res.drawable.item_starlight_aegis_rune,
        "item_starlight_honey_drop" to Res.drawable.item_starlight_honey_drop,
        "item_starlight_shard" to Res.drawable.item_starlight_shard,
        "item_starweaver_regalia" to Res.drawable.item_starweaver_regalia,
        "item_stoneguard_plate" to Res.drawable.item_stoneguard_plate,
        "item_sunberry" to Res.drawable.item_sunberry,
        "item_sunberry_tart" to Res.drawable.item_sunberry_tart,
        "item_sunfire_blade" to Res.drawable.item_sunfire_blade,
        "item_swiftleaf_boots" to Res.drawable.item_swiftleaf_boots,
        "item_tier_2_essence" to Res.drawable.item_tier_2_essence,
        "item_tier_3_essence" to Res.drawable.item_tier_3_essence,
        "item_tier_4_essence" to Res.drawable.item_tier_4_essence,
        "item_tier_5_essence" to Res.drawable.item_tier_5_essence,
        "item_trailblazers_stew" to Res.drawable.item_trailblazers_stew,
        "item_wayfinder_lantern" to Res.drawable.item_wayfinder_lantern,
        "item_windstrider_sandals" to Res.drawable.item_windstrider_sandals,
        "node_astral_obelisk" to Res.drawable.node_astral_obelisk,
        "node_crystal_vein" to Res.drawable.node_crystal_vein,
        "node_frost_herb" to Res.drawable.node_frost_herb,
        "node_iron_vein" to Res.drawable.node_iron_vein,
        "node_magma_vent" to Res.drawable.node_magma_vent,
        "node_oak_tree" to Res.drawable.node_oak_tree,
        "node_river_boulder" to Res.drawable.node_river_boulder,
        "node_sunberry_bush" to Res.drawable.node_sunberry_bush,
        "pet_ashwing_griffin_adolescent" to Res.drawable.pet_ashwing_griffin_adolescent,
        "pet_ashwing_griffin_adult" to Res.drawable.pet_ashwing_griffin_adult,
        "pet_ashwing_griffin_egg" to Res.drawable.pet_ashwing_griffin_egg,
        "pet_ashwing_griffin_teen" to Res.drawable.pet_ashwing_griffin_teen,
        "pet_aurora_fox_adolescent" to Res.drawable.pet_aurora_fox_adolescent,
        "pet_aurora_fox_adult" to Res.drawable.pet_aurora_fox_adult,
        "pet_aurora_fox_egg" to Res.drawable.pet_aurora_fox_egg,
        "pet_aurora_fox_teen" to Res.drawable.pet_aurora_fox_teen,
        "pet_blizzard_falcon_adolescent" to Res.drawable.pet_blizzard_falcon_adolescent,
        "pet_blizzard_falcon_adult" to Res.drawable.pet_blizzard_falcon_adult,
        "pet_blizzard_falcon_egg" to Res.drawable.pet_blizzard_falcon_egg,
        "pet_blizzard_falcon_teen" to Res.drawable.pet_blizzard_falcon_teen,
        "pet_bramble_pup_adolescent" to Res.drawable.pet_bramble_pup_adolescent,
        "pet_bramble_pup_adult" to Res.drawable.pet_bramble_pup_adult,
        "pet_bramble_pup_egg" to Res.drawable.pet_bramble_pup_egg,
        "pet_bramble_pup_teen" to Res.drawable.pet_bramble_pup_teen,
        "pet_cinder_stag_adolescent" to Res.drawable.pet_cinder_stag_adolescent,
        "pet_cinder_stag_adult" to Res.drawable.pet_cinder_stag_adult,
        "pet_cinder_stag_egg" to Res.drawable.pet_cinder_stag_egg,
        "pet_cinder_stag_teen" to Res.drawable.pet_cinder_stag_teen,
        "pet_comet_lynx_adolescent" to Res.drawable.pet_comet_lynx_adolescent,
        "pet_comet_lynx_adult" to Res.drawable.pet_comet_lynx_adult,
        "pet_comet_lynx_egg" to Res.drawable.pet_comet_lynx_egg,
        "pet_comet_lynx_teen" to Res.drawable.pet_comet_lynx_teen,
        "pet_craglet_egg" to Res.drawable.pet_craglet_egg,
        "pet_craglet_hatchling" to Res.drawable.pet_craglet_hatchling,
        "pet_dustdevil_badger_adolescent" to Res.drawable.pet_dustdevil_badger_adolescent,
        "pet_dustdevil_badger_adult" to Res.drawable.pet_dustdevil_badger_adult,
        "pet_dustdevil_badger_egg" to Res.drawable.pet_dustdevil_badger_egg,
        "pet_dustdevil_badger_teen" to Res.drawable.pet_dustdevil_badger_teen,
        "pet_eclipse_seraph_adolescent" to Res.drawable.pet_eclipse_seraph_adolescent,
        "pet_eclipse_seraph_adult" to Res.drawable.pet_eclipse_seraph_adult,
        "pet_eclipse_seraph_egg" to Res.drawable.pet_eclipse_seraph_egg,
        "pet_eclipse_seraph_teen" to Res.drawable.pet_eclipse_seraph_teen,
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
        "pet_geyser_salamander_adolescent" to Res.drawable.pet_geyser_salamander_adolescent,
        "pet_geyser_salamander_adult" to Res.drawable.pet_geyser_salamander_adult,
        "pet_geyser_salamander_egg" to Res.drawable.pet_geyser_salamander_egg,
        "pet_geyser_salamander_teen" to Res.drawable.pet_geyser_salamander_teen,
        "pet_glacier_bear_adolescent" to Res.drawable.pet_glacier_bear_adolescent,
        "pet_glacier_bear_adult" to Res.drawable.pet_glacier_bear_adult,
        "pet_glacier_bear_egg" to Res.drawable.pet_glacier_bear_egg,
        "pet_glacier_bear_teen" to Res.drawable.pet_glacier_bear_teen,
        "pet_hailcrest_owl_adolescent" to Res.drawable.pet_hailcrest_owl_adolescent,
        "pet_hailcrest_owl_adult" to Res.drawable.pet_hailcrest_owl_adult,
        "pet_hailcrest_owl_egg" to Res.drawable.pet_hailcrest_owl_egg,
        "pet_hailcrest_owl_teen" to Res.drawable.pet_hailcrest_owl_teen,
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
        "pet_nebula_swallow_adolescent" to Res.drawable.pet_nebula_swallow_adolescent,
        "pet_nebula_swallow_adult" to Res.drawable.pet_nebula_swallow_adult,
        "pet_nebula_swallow_egg" to Res.drawable.pet_nebula_swallow_egg,
        "pet_nebula_swallow_teen" to Res.drawable.pet_nebula_swallow_teen,
        "pet_pebble_tortoise_adolescent" to Res.drawable.pet_pebble_tortoise_adolescent,
        "pet_pebble_tortoise_adult" to Res.drawable.pet_pebble_tortoise_adult,
        "pet_pebble_tortoise_egg" to Res.drawable.pet_pebble_tortoise_egg,
        "pet_pebble_tortoise_teen" to Res.drawable.pet_pebble_tortoise_teen,
        "pet_permafrost_stag_adolescent" to Res.drawable.pet_permafrost_stag_adolescent,
        "pet_permafrost_stag_adult" to Res.drawable.pet_permafrost_stag_adult,
        "pet_permafrost_stag_egg" to Res.drawable.pet_permafrost_stag_egg,
        "pet_permafrost_stag_teen" to Res.drawable.pet_permafrost_stag_teen,
        "pet_prism_leviathan_adolescent" to Res.drawable.pet_prism_leviathan_adolescent,
        "pet_prism_leviathan_adult" to Res.drawable.pet_prism_leviathan_adult,
        "pet_prism_leviathan_egg" to Res.drawable.pet_prism_leviathan_egg,
        "pet_prism_leviathan_teen" to Res.drawable.pet_prism_leviathan_teen,
        "pet_rime_fox_adolescent" to Res.drawable.pet_rime_fox_adolescent,
        "pet_rime_fox_adult" to Res.drawable.pet_rime_fox_adult,
        "pet_rime_fox_egg" to Res.drawable.pet_rime_fox_egg,
        "pet_rime_fox_teen" to Res.drawable.pet_rime_fox_teen,
        "pet_runestone_tortoise_adolescent" to Res.drawable.pet_runestone_tortoise_adolescent,
        "pet_runestone_tortoise_adult" to Res.drawable.pet_runestone_tortoise_adult,
        "pet_runestone_tortoise_egg" to Res.drawable.pet_runestone_tortoise_egg,
        "pet_runestone_tortoise_teen" to Res.drawable.pet_runestone_tortoise_teen,
        "pet_sirocco_jackal_adolescent" to Res.drawable.pet_sirocco_jackal_adolescent,
        "pet_sirocco_jackal_adult" to Res.drawable.pet_sirocco_jackal_adult,
        "pet_sirocco_jackal_egg" to Res.drawable.pet_sirocco_jackal_egg,
        "pet_sirocco_jackal_teen" to Res.drawable.pet_sirocco_jackal_teen,
        "pet_solaris_wyvern_adolescent" to Res.drawable.pet_solaris_wyvern_adolescent,
        "pet_solaris_wyvern_adult" to Res.drawable.pet_solaris_wyvern_adult,
        "pet_solaris_wyvern_egg" to Res.drawable.pet_solaris_wyvern_egg,
        "pet_solaris_wyvern_teen" to Res.drawable.pet_solaris_wyvern_teen,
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
        "pet_tempest_colossus_adolescent" to Res.drawable.pet_tempest_colossus_adolescent,
        "pet_tempest_colossus_adult" to Res.drawable.pet_tempest_colossus_adult,
        "pet_tempest_colossus_egg" to Res.drawable.pet_tempest_colossus_egg,
        "pet_tempest_colossus_teen" to Res.drawable.pet_tempest_colossus_teen,
        "pet_voidstride_crane_adolescent" to Res.drawable.pet_voidstride_crane_adolescent,
        "pet_voidstride_crane_adult" to Res.drawable.pet_voidstride_crane_adult,
        "pet_voidstride_crane_egg" to Res.drawable.pet_voidstride_crane_egg,
        "pet_voidstride_crane_teen" to Res.drawable.pet_voidstride_crane_teen,
        "pet_wisp_owl_adolescent" to Res.drawable.pet_wisp_owl_adolescent,
        "pet_wisp_owl_adult" to Res.drawable.pet_wisp_owl_adult,
        "pet_wisp_owl_egg" to Res.drawable.pet_wisp_owl_egg,
        "pet_wisp_owl_teen" to Res.drawable.pet_wisp_owl_teen,
        "pet_worldroot_dragon_adolescent" to Res.drawable.pet_worldroot_dragon_adolescent,
        "pet_worldroot_dragon_adult" to Res.drawable.pet_worldroot_dragon_adult,
        "pet_worldroot_dragon_egg" to Res.drawable.pet_worldroot_dragon_egg,
        "pet_worldroot_dragon_teen" to Res.drawable.pet_worldroot_dragon_teen,
        "pet_zephyr_lynx_adolescent" to Res.drawable.pet_zephyr_lynx_adolescent,
        "pet_zephyr_lynx_adult" to Res.drawable.pet_zephyr_lynx_adult,
        "pet_zephyr_lynx_egg" to Res.drawable.pet_zephyr_lynx_egg,
        "pet_zephyr_lynx_teen" to Res.drawable.pet_zephyr_lynx_teen,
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

    private val ascendedVisualsByKey: Map<String, AscendedVisualSpec> =
        PetSpeciesCatalog.allSpecies.associate { species ->
            species.ascendedVariantKey to buildAscendedVisualSpec(species)
        }

    val registeredKeys: Set<String>
        get() = resourcesByKey.keys

    val registeredAscendedKeys: Set<String>
        get() = ascendedVisualsByKey.keys

    fun drawableOrNull(resourceKey: String): DrawableResource? =
        resourcesByKey[resourceKey]

    fun hasAsset(resourceKey: String): Boolean =
        resourceKey in resourcesByKey

    fun ascendedVisualOrNull(variantKey: String): AscendedVisualSpec? =
        ascendedVisualsByKey[variantKey]

    fun ascendedVisualForSpecies(species: PetSpeciesInfo): AscendedVisualSpec =
        ascendedVisualsByKey[species.ascendedVariantKey] ?: buildAscendedVisualSpec(species)

    fun hasAscendedVariant(speciesKey: String): Boolean {
        val info = PetSpeciesCatalog.infoFor(speciesKey)
        return info.ascendedVariantKey in ascendedVisualsByKey
    }

    private fun buildAscendedVisualSpec(species: PetSpeciesInfo): AscendedVisualSpec {
        val auraHex = when (species.element) {
            PetElement.TERRA -> 0xFF6AE89C
            PetElement.FROST -> 0xFF7BE4FF
            PetElement.EMBER -> 0xFFFF914D
            PetElement.GALE -> 0xFF47F0D8
            PetElement.ASTRAL -> 0xFFC794FF
        }
        val crownHex = when (species.secondaryElement ?: species.element) {
            PetElement.TERRA -> 0xFFA7F38E
            PetElement.FROST -> 0xFFD4F6FF
            PetElement.EMBER -> 0xFFFFD166
            PetElement.GALE -> 0xFF99F6E4
            PetElement.ASTRAL -> 0xFFFFE57F
        }
        val highlightHex = when (species.rarity) {
            PetRarity.COMMON -> 0xFFFFF3B0
            PetRarity.RARE -> 0xFFFFE57F
            PetRarity.MYTHIC -> 0xFFFFFFFF
        }
        val crownStyle = when (species.element) {
            PetElement.TERRA -> AscendedCrownStyle.TERRA_LAUREL
            PetElement.FROST -> AscendedCrownStyle.FROST_DIADEM
            PetElement.EMBER -> AscendedCrownStyle.EMBER_HALO
            PetElement.GALE -> AscendedCrownStyle.GALE_CREST
            PetElement.ASTRAL -> AscendedCrownStyle.ASTRAL_CIRCLET
        }
        return AscendedVisualSpec(
            variantKey = species.ascendedVariantKey,
            speciesKey = species.speciesKey,
            baseSprite = species.spriteForStage(PetStage.ADULT),
            auraColorHex = auraHex,
            crownColorHex = crownHex,
            highlightColorHex = highlightHex,
            crownStyle = crownStyle,
        )
    }
}
