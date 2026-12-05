package com.kinhearth.domain.stats

import com.aimfirststudios.walkrpg.domain.engine.EffectivePlayerStats
import com.aimfirststudios.walkrpg.domain.engine.PetActiveModifiers
import com.aimfirststudios.walkrpg.domain.engine.PlayerStatsCalculator
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.PlayerHomestead
import com.aimfirststudios.walkrpg.domain.model.PlayerLoadout
import com.aimfirststudios.walkrpg.domain.model.PlayerSkillsMap
import com.aimfirststudios.walkrpg.domain.model.TribeBuildingsMap
import com.aimfirststudios.walkrpg.domain.model.UnlockedAchievement
import com.kinhearth.domain.catalog.AchievementCatalog
import com.kinhearth.domain.catalog.AchievementTier
import com.kinhearth.domain.catalog.BuildingCatalog
import com.kinhearth.domain.catalog.BuildingType
import com.kinhearth.domain.catalog.CollectionLogBonuses
import com.kinhearth.domain.catalog.ElementalRuneItem
import com.kinhearth.domain.catalog.EquipmentItem
import com.kinhearth.domain.catalog.EquipmentSlot
import com.kinhearth.domain.catalog.HomesteadCatalog
import com.kinhearth.domain.catalog.MasteryGlobalPerkType
import com.kinhearth.domain.catalog.PermanentStatBonusType
import com.kinhearth.domain.catalog.ProgressionTierCatalog
import com.kinhearth.domain.catalog.SkillCatalog
import com.kinhearth.domain.catalog.SkillType
import com.kinhearth.domain.catalog.TierMasteryGlobalBonuses
import kotlin.math.roundToInt

/**
 * Pure domain calculator producing transparent [StatBreakdown]s for all Hero Screen stats.
 */
object HeroStatCalculator {
    private const val BASE_MIGHT: Int = 10
    private const val BASE_FORAGING: Int = 10
    private const val BASE_SPIRIT: Int = 10
    private const val BASE_PERCENT: Int = 100
    private const val BASE_STEPS_PER_ACTION: Int = 50
    private const val MIN_STEPS_PER_ACTION: Int = 10
    private const val OVERDRIVE_FORAGING_BONUS: Int = 25
    private const val OVERDRIVE_SPIRIT_BONUS: Int = 10

    private data class GroupedAchievementBonus(
        val label: String,
        val totalBonusValue: Double,
    )

    fun compute(
        player: Player,
        skills: PlayerSkillsMap,
        loadout: PlayerLoadout,
        tribeBuildings: TribeBuildingsMap,
        playerHomestead: PlayerHomestead? = null,
        unlockedAchievements: List<UnlockedAchievement> = emptyList(),
        activePartnerPet: Pet? = null,
        activeBiome: HexBiome? = null,
        exploredHexes: List<ExploredHex> = emptyList(),
        collectionBonuses: CollectionLogBonuses = CollectionLogBonuses.NONE,
    ): HeroStatSummary {
        val achievementBonuses = AchievementCatalog.aggregateBonuses(unlockedAchievements)
        val homesteadPerks = HomesteadCatalog.computePerkBonuses(playerHomestead)
        val tierMasteryBonuses = ProgressionTierCatalog.aggregateMasteryPerks(exploredHexes)
        val effectiveStats = PlayerStatsCalculator.compute(
            player = player,
            skills = skills,
            loadout = loadout,
            tribeBuildings = tribeBuildings,
            achievementBonuses = achievementBonuses,
            homesteadPerks = homesteadPerks,
            tierMasteryBonuses = tierMasteryBonuses,
            collectionBonuses = collectionBonuses,
        )

        val equippedItems = EquipmentSlot.entries.mapNotNull { slot -> loadout.itemIn(slot) }
        val socketedRunes = loadout.allSocketedRunes().map { it.second }
        val activePet = activePartnerPet?.takeIf { !it.isEgg }
        val petMods = PetActiveModifiers.from(activePet, activeBiome)
        val groupedAchievements = groupAchievementsByBonusType(unlockedAchievements)

        return HeroStatSummary(
            effectiveStats = effectiveStats,
            might = buildMightBreakdown(
                skills = skills,
                equippedItems = equippedItems,
                socketedRunes = socketedRunes,
                combatAchievements = groupedAchievements[PermanentStatBonusType.COMBAT_ATTACK_PCT].orEmpty(),
                tierMasteryBonuses = tierMasteryBonuses,
                collectionBonuses = collectionBonuses,
                activePet = activePet,
                petMods = petMods,
            ),
            foraging = buildForagingBreakdown(
                player = player,
                skills = skills,
                equippedItems = equippedItems,
                socketedRunes = socketedRunes,
                tribeBuildings = tribeBuildings,
                playerHomestead = playerHomestead,
                rareEggAchievements = groupedAchievements[PermanentStatBonusType.RARE_EGG_CHANCE_PCT].orEmpty(),
                scoutingAchievements = groupedAchievements[PermanentStatBonusType.SCOUTING_GAIN_PCT].orEmpty(),
                collectionBonuses = collectionBonuses,
                activePet = activePet,
                petMods = petMods,
            ),
            spirit = buildSpiritBreakdown(
                player = player,
                skills = skills,
                equippedItems = equippedItems,
                socketedRunes = socketedRunes,
                playerHomestead = playerHomestead,
                collectionBonuses = collectionBonuses,
                activePet = activePet,
                petMods = petMods,
            ),
            petBondRate = buildPetBondRateBreakdown(
                skills = skills,
                equippedItems = equippedItems,
                socketedRunes = socketedRunes,
                tribeBuildings = tribeBuildings,
                playerHomestead = playerHomestead,
                bondAchievements = groupedAchievements[PermanentStatBonusType.PET_BOND_XP_PCT].orEmpty(),
                tierMasteryBonuses = tierMasteryBonuses,
                collectionBonuses = collectionBonuses,
                activePet = activePet,
                petMods = petMods,
            ),
            resourceYield = buildResourceYieldBreakdown(
                skills = skills,
                equippedItems = equippedItems,
                socketedRunes = socketedRunes,
                tribeBuildings = tribeBuildings,
                yieldAchievements = groupedAchievements[PermanentStatBonusType.RESOURCE_YIELD_PCT].orEmpty(),
                collectionBonuses = collectionBonuses,
                activePet = activePet,
                petMods = petMods,
                activeBiome = activeBiome,
            ),
            stepStride = buildStepStrideBreakdown(
                equippedItems = equippedItems,
                socketedRunes = socketedRunes,
                tierMasteryBonuses = tierMasteryBonuses,
                collectionBonuses = collectionBonuses,
                activePet = activePet,
                petMods = petMods,
            ),
            maxCampfireStamina = buildCampfireStaminaBreakdown(
                playerHomestead = playerHomestead,
                tribeBuildings = tribeBuildings,
                tierMasteryBonuses = tierMasteryBonuses,
                collectionBonuses = collectionBonuses,
            ),
        )
    }

    private fun buildMightBreakdown(
        skills: PlayerSkillsMap,
        equippedItems: List<EquipmentItem>,
        socketedRunes: List<ElementalRuneItem>,
        combatAchievements: List<GroupedAchievementBonus>,
        tierMasteryBonuses: TierMasteryGlobalBonuses,
        collectionBonuses: CollectionLogBonuses,
        activePet: Pet?,
        petMods: PetActiveModifiers,
    ): StatBreakdown {
        val slayingLv = skills.levelOf(SkillType.SLAYING)
        val slayingBonus = SkillCatalog.slayingAttackBonus(slayingLv)
        val equipAttack = equippedItems.sumOf { it.stats.attack }
        val runeAttack = socketedRunes.sumOf { it.stats.attack }
        val rawAttack = BASE_MIGHT + slayingBonus + equipAttack + runeAttack

        val modifiers = buildList {
            if (slayingBonus != 0) {
                add(signedModifier("Slaying Skill Lv. $slayingLv", slayingBonus))
            }
            val slayingMasteryTier = SkillCatalog.masteryTier(slayingLv)
            val slayingMasteryPct = SkillCatalog.slayingMightMasteryBonusPct(slayingLv)
            val slayingMasteryDelta = (rawAttack.toDouble() * slayingMasteryPct).roundToInt()
            if (slayingMasteryDelta != 0) {
                add(signedModifier("Slaying Mastery Tier $slayingMasteryTier (+${(slayingMasteryPct * 100.0).roundToInt()}%)", slayingMasteryDelta))
            }
            for (item in equippedItems) {
                if (item.stats.attack != 0) {
                    add(signedModifier(item.displayName, item.stats.attack))
                }
            }
            for (rune in socketedRunes) {
                if (rune.stats.attack != 0) {
                    add(signedModifier("${rune.displayName} (Socketed)", rune.stats.attack))
                }
            }
            for (achievement in combatAchievements) {
                val delta = (rawAttack.toDouble() * achievement.totalBonusValue).roundToInt()
                if (delta != 0) {
                    val pct = (achievement.totalBonusValue * 100.0).roundToInt()
                    add(signedModifier("${achievement.label} (+$pct%)", delta))
                }
            }
            var masteryDeltaSum = slayingMasteryDelta
            for ((tier, perk) in tierMasteryBonuses.activePerks) {
                if (perk.type == MasteryGlobalPerkType.MIGHT_PCT) {
                    val delta = (rawAttack.toDouble() * perk.value).roundToInt()
                    if (delta != 0) {
                        masteryDeltaSum += delta
                        add(signedModifier("Tier ${tier.tierNumber} 3★ Mastery (${perk.label})", delta))
                    }
                }
            }
            var collectionDeltaSum = 0
            for ((category, milestone) in collectionBonuses.activeMilestones) {
                if (milestone.bonuses.mightBonusPct > 0.0) {
                    val delta = (rawAttack.toDouble() * milestone.bonuses.mightBonusPct).roundToInt()
                    if (delta != 0) {
                        collectionDeltaSum += delta
                        add(signedModifier("Codex: ${category.displayName} (${milestone.requiredCount}/${category.totalTarget})", delta))
                    }
                }
            }
            val attackAfterAch = rawAttack + combatAchievements.sumOf {
                (rawAttack.toDouble() * it.totalBonusValue).roundToInt()
            } + masteryDeltaSum + collectionDeltaSum
            if (activePet != null && petMods.attackFlatBonus != 0) {
                add(
                    signedModifier(
                        "${activePet.name} (Might ${activePet.currentStats.might})",
                        petMods.attackFlatBonus,
                    )
                )
            }
            if (activePet != null) {
                val preTraitAttack = attackAfterAch + petMods.attackFlatBonus
                for (trait in activePet.unlockedTraits) {
                    val traitDelta = (preTraitAttack.toDouble() * trait.effects.attackBonusPct).roundToInt()
                    if (traitDelta != 0) {
                        add(signedModifier("${activePet.name} • ${trait.displayName}", traitDelta))
                    }
                }
            }
        }

        return finalizeBreakdown(
            statKey = "might",
            label = "Might",
            icon = "⚔️",
            shortDescription = "Combat strike power boosted by Slaying skill & Masteries, weapons, runes, Codex perks, and Partner Might.",
            baseValue = BASE_MIGHT,
            unitSuffix = "",
            lowerIsBetter = false,
            modifiers = modifiers,
        )
    }

    private fun buildForagingBreakdown(
        player: Player,
        skills: PlayerSkillsMap,
        equippedItems: List<EquipmentItem>,
        socketedRunes: List<ElementalRuneItem>,
        tribeBuildings: TribeBuildingsMap,
        playerHomestead: PlayerHomestead?,
        rareEggAchievements: List<GroupedAchievementBonus>,
        scoutingAchievements: List<GroupedAchievementBonus>,
        collectionBonuses: CollectionLogBonuses,
        activePet: Pet?,
        petMods: PetActiveModifiers,
    ): StatBreakdown {
        val foragingLv = skills.levelOf(SkillType.FORAGING)
        val watchtowerLv = tribeBuildings.levelOf(BuildingType.WATCHTOWER)
        val deskLv = (playerHomestead?.explorersDeskLevel ?: 1).coerceIn(1, HomesteadCatalog.MAX_FURNITURE_LEVEL)

        val modifiers = buildList {
            val foragingDelta = (foragingLv - 1).coerceAtLeast(0) * 3
            if (foragingDelta > 0) add(signedModifier("Foraging Lv. $foragingLv", foragingDelta))

            val foragingMasteryTier = SkillCatalog.masteryTier(foragingLv)
            val foragingMasteryScore = (SkillCatalog.foragingRareDropBonusPct(foragingLv) * 100.0).roundToInt()
            if (foragingMasteryScore > 0) {
                add(signedModifier("Foraging Mastery Tier $foragingMasteryTier (+$foragingMasteryScore% Rare)", foragingMasteryScore))
            }

            for (item in equippedItems) {
                val itemScore = (
                    (item.stats.foragingYieldBonusPct + item.stats.critRareDropChanceBonus) * 50.0
                    ).roundToInt()
                if (itemScore != 0) {
                    add(signedModifier(item.displayName, itemScore))
                }
            }
            for (rune in socketedRunes) {
                val runeScore = (
                    (rune.stats.foragingYieldBonusPct + rune.stats.critRareDropChanceBonus) * 50.0
                    ).roundToInt()
                if (runeScore != 0) {
                    add(signedModifier("${rune.displayName} (Socketed)", runeScore))
                }
            }

            val watchtowerDelta = (watchtowerLv - 1).coerceAtLeast(0) * 3
            if (watchtowerDelta > 0) {
                add(signedModifier("Watchtower Lv. $watchtowerLv", watchtowerDelta))
            }
            val deskDelta = (deskLv - 1).coerceAtLeast(0) * 3
            if (deskDelta > 0) {
                add(signedModifier("Explorer's Desk Lv. $deskLv", deskDelta))
            }
            for (achievement in rareEggAchievements + scoutingAchievements) {
                val delta = (achievement.totalBonusValue * 100.0).roundToInt()
                if (delta != 0) {
                    add(signedModifier(achievement.label, delta))
                }
            }
            for ((category, milestone) in collectionBonuses.activeMilestones) {
                val delta = milestone.bonuses.foragingFlatBonus +
                    (milestone.bonuses.critRareDropBonusPct * 100.0).roundToInt()
                if (delta != 0) {
                    add(signedModifier("Codex: ${category.displayName} (${milestone.requiredCount}/${category.totalTarget})", delta))
                }
            }
            if (activePet != null) {
                val petForaging = activePet.currentStats.foraging
                if (petForaging != 0) {
                    add(signedModifier("${activePet.name} (Partner Foraging)", petForaging))
                }
                for (trait in activePet.unlockedTraits) {
                    val traitScore = (trait.effects.rareDropChanceBonus * 100.0).roundToInt()
                    if (traitScore != 0) {
                        add(signedModifier("${activePet.name} • ${trait.displayName}", traitScore))
                    }
                }
            }
            if (player.overdriveStepsRemaining > 0) {
                add(
                    signedModifier(
                        "Health Connect Overdrive (${player.overdriveStepsRemaining} steps)",
                        OVERDRIVE_FORAGING_BONUS,
                    )
                )
            }
        }

        return finalizeBreakdown(
            statKey = "foraging",
            label = "Foraging",
            icon = "🌿",
            shortDescription = "Trail keenness for rare finds, herbs, and scouting caches.",
            baseValue = BASE_FORAGING,
            unitSuffix = "",
            lowerIsBetter = false,
            modifiers = modifiers,
        )
    }

    private fun buildSpiritBreakdown(
        player: Player,
        skills: PlayerSkillsMap,
        equippedItems: List<EquipmentItem>,
        socketedRunes: List<ElementalRuneItem>,
        playerHomestead: PlayerHomestead?,
        collectionBonuses: CollectionLogBonuses,
        activePet: Pet?,
        petMods: PetActiveModifiers,
    ): StatBreakdown {
        val bondingLv = skills.levelOf(SkillType.BONDING)
        val forgingLv = skills.levelOf(SkillType.FORGING)
        val shelfLv = (playerHomestead?.alchemistShelfLevel ?: 1).coerceIn(1, HomesteadCatalog.MAX_FURNITURE_LEVEL)

        val modifiers = buildList {
            val heroLevelDelta = (player.level - 1).coerceAtLeast(0) * 2
            if (heroLevelDelta > 0) add(signedModifier("Hero Level ${player.level}", heroLevelDelta))

            val bondingDelta = (bondingLv - 1).coerceAtLeast(0) * 2
            if (bondingDelta > 0) add(signedModifier("Bonding Lv. $bondingLv", bondingDelta))

            val forgingMasterySpirit = SkillCatalog.forgingSpiritMasteryBonus(forgingLv)
            if (foragingNonZero(forgingMasterySpirit)) {
                val tier = SkillCatalog.masteryTier(forgingLv)
                add(signedModifier("Forging Mastery Tier $tier", forgingMasterySpirit))
            }

            for (item in equippedItems) {
                val spiritScore = item.stats.defense +
                    (item.stats.maxHpBonus / 10) +
                    (item.stats.petXpBonusPct * 20.0).roundToInt()
                if (spiritScore != 0) {
                    add(signedModifier(item.displayName, spiritScore))
                }
            }
            for (rune in socketedRunes) {
                val spiritScore = rune.stats.defense +
                    (rune.stats.maxHpBonus / 10) +
                    (rune.stats.petXpBonusPct * 20.0).roundToInt()
                if (spiritScore != 0) {
                    add(signedModifier("${rune.displayName} (Socketed)", spiritScore))
                }
            }

            val shelfDelta = (shelfLv - 1).coerceAtLeast(0) * 4
            if (shelfDelta > 0) {
                add(signedModifier("Alchemist's Shelf Lv. $shelfLv", shelfDelta))
            }
            for ((category, milestone) in collectionBonuses.activeMilestones) {
                if (milestone.bonuses.spiritFlatBonus != 0) {
                    add(signedModifier("Codex: ${category.displayName} (${milestone.requiredCount}/${category.totalTarget})", milestone.bonuses.spiritFlatBonus))
                }
            }
            if (activePet != null) {
                val petSpirit = activePet.currentStats.spirit
                if (petSpirit != 0) {
                    add(signedModifier("${activePet.name} (Partner Spirit)", petSpirit))
                }
                for (trait in activePet.unlockedTraits) {
                    val traitScore = ((trait.effects.defenseBonusPct + trait.effects.expeditionSpeedBonusPct) * 50.0)
                        .roundToInt()
                    if (traitScore != 0) {
                        add(signedModifier("${activePet.name} • ${trait.displayName}", traitScore))
                    }
                }
            }
            if (player.overdriveStepsRemaining > 0) {
                add(signedModifier("Health Connect Overdrive (2x XP)", OVERDRIVE_SPIRIT_BONUS))
            }
        }

        return finalizeBreakdown(
            statKey = "spirit",
            label = "Spirit",
            icon = "✨",
            shortDescription = "Resilience, alchemy attunement, Forging Mastery, and companion harmony.",
            baseValue = BASE_SPIRIT,
            unitSuffix = "",
            lowerIsBetter = false,
            modifiers = modifiers,
        )
    }

    private fun foragingNonZero(v: Int): Boolean = v > 0

    private fun buildPetBondRateBreakdown(
        skills: PlayerSkillsMap,
        equippedItems: List<EquipmentItem>,
        socketedRunes: List<ElementalRuneItem>,
        tribeBuildings: TribeBuildingsMap,
        playerHomestead: PlayerHomestead?,
        bondAchievements: List<GroupedAchievementBonus>,
        tierMasteryBonuses: TierMasteryGlobalBonuses,
        collectionBonuses: CollectionLogBonuses,
        activePet: Pet?,
        petMods: PetActiveModifiers,
    ): StatBreakdown {
        val bondingLv = skills.levelOf(SkillType.BONDING)
        val sanctuaryLv = tribeBuildings.levelOf(BuildingType.PET_SANCTUARY)
        val cushionLv = (playerHomestead?.petCushionLevel ?: 1).coerceIn(1, HomesteadCatalog.MAX_FURNITURE_LEVEL)

        val modifiers = buildList {
            val bondingPct = (SkillCatalog.bondingXpBonusPct(bondingLv) * 100.0).roundToInt()
            if (bondingPct != 0) {
                add(signedModifier("Bonding Lv. $bondingLv", bondingPct, "%"))
            }
            for (item in equippedItems) {
                val equipPct = (item.stats.petXpBonusPct * 100.0).roundToInt()
                if (equipPct != 0) {
                    add(signedModifier(item.displayName, equipPct, "%"))
                }
            }
            for (rune in socketedRunes) {
                val runePct = (rune.stats.petXpBonusPct * 100.0).roundToInt()
                if (runePct != 0) {
                    add(signedModifier("${rune.displayName} (Socketed)", runePct, "%"))
                }
            }
            val sanctuaryPct = (BuildingCatalog.petSanctuaryBondXpPct(sanctuaryLv) * 100.0).roundToInt()
            if (sanctuaryPct != 0) {
                add(signedModifier("Pet Sanctuary Lv. $sanctuaryLv", sanctuaryPct, "%"))
            }
            val cushionPct = ((cushionLv - 1) * 5)
            if (cushionPct != 0) {
                add(signedModifier("Pet Cushion Lv. $cushionLv", cushionPct, "%"))
            }
            for (achievement in bondAchievements) {
                val pct = (achievement.totalBonusValue * 100.0).roundToInt()
                if (pct != 0) {
                    add(signedModifier(achievement.label, pct, "%"))
                }
            }
            for ((tier, perk) in tierMasteryBonuses.activePerks) {
                if (perk.type == MasteryGlobalPerkType.PET_BOND_XP_PCT) {
                    val pct = (perk.value * 100.0).roundToInt()
                    if (pct != 0) {
                        add(signedModifier("Tier ${tier.tierNumber} 3★ Mastery (${perk.label})", pct, "%"))
                    }
                }
            }
            for ((category, milestone) in collectionBonuses.activeMilestones) {
                val pct = (milestone.bonuses.petBondXpBonusPct * 100.0).roundToInt()
                if (pct != 0) {
                    add(signedModifier("Codex: ${category.displayName} (${milestone.requiredCount}/${category.totalTarget})", pct, "%"))
                }
            }
            if (activePet != null) {
                val elementPct = (petMods.elementBondBonusPct * 100.0).roundToInt()
                if (elementPct != 0) {
                    add(signedModifier("${activePet.name} (Element Match)", elementPct, "%"))
                }
                for (trait in activePet.unlockedTraits) {
                    val traitPct = (trait.effects.bondXpBonusPct * 100.0).roundToInt()
                    if (traitPct != 0) {
                        add(signedModifier("${activePet.name} • ${trait.displayName}", traitPct, "%"))
                    }
                }
            }
        }

        return finalizeBreakdown(
            statKey = "pet_bond_rate",
            label = "Pet Bond Rate",
            icon = "🐾",
            shortDescription = "Bond XP multiplier earned from steps and companion treats.",
            baseValue = BASE_PERCENT,
            unitSuffix = "%",
            lowerIsBetter = false,
            modifiers = modifiers,
        )
    }

    private fun buildResourceYieldBreakdown(
        skills: PlayerSkillsMap,
        equippedItems: List<EquipmentItem>,
        socketedRunes: List<ElementalRuneItem>,
        tribeBuildings: TribeBuildingsMap,
        yieldAchievements: List<GroupedAchievementBonus>,
        collectionBonuses: CollectionLogBonuses,
        activePet: Pet?,
        petMods: PetActiveModifiers,
        activeBiome: HexBiome?,
    ): StatBreakdown {
        val foragingLv = skills.levelOf(SkillType.FORAGING)
        val skillPct = SkillCatalog.foragingYieldBonusPct(foragingLv)
        val storehouseLv = tribeBuildings.levelOf(BuildingType.STOREHOUSE)

        val modifiers = buildList {
            val skillDelta = (skillPct * 100.0).roundToInt()
            if (skillDelta != 0) {
                add(signedModifier("Foraging Lv. $foragingLv", skillDelta, "%"))
            }
            for (item in equippedItems) {
                val biomeEquipBonus = when (activeBiome) {
                    HexBiome.MOSSY_QUARRY, HexBiome.CRYSTAL_CAVERN, HexBiome.EMBER_CALDERA -> item.stats.miningYieldBonusPct
                    HexBiome.MISTY_BOG, HexBiome.FROSTPEAK_RIDGE, HexBiome.ASTRAL_SANCTUM -> item.stats.foragingYieldBonusPct
                    HexBiome.CITADEL, HexBiome.WHISPERING_WOODS, null -> item.stats.woodcuttingYieldBonusPct
                }
                val itemDelta = ((item.stats.lootCapacityBonusPct + biomeEquipBonus) * 100.0).roundToInt()
                if (itemDelta != 0) {
                    add(signedModifier(item.displayName, itemDelta, "%"))
                }
            }
            for (rune in socketedRunes) {
                val biomeRuneBonus = when (activeBiome) {
                    HexBiome.MOSSY_QUARRY, HexBiome.CRYSTAL_CAVERN, HexBiome.EMBER_CALDERA -> rune.stats.miningYieldBonusPct
                    HexBiome.MISTY_BOG, HexBiome.FROSTPEAK_RIDGE, HexBiome.ASTRAL_SANCTUM -> rune.stats.foragingYieldBonusPct
                    HexBiome.CITADEL, HexBiome.WHISPERING_WOODS, null -> rune.stats.woodcuttingYieldBonusPct
                }
                val runeDelta = ((rune.stats.lootCapacityBonusPct + biomeRuneBonus) * 100.0).roundToInt()
                if (runeDelta != 0) {
                    add(signedModifier("${rune.displayName} (Socketed)", runeDelta, "%"))
                }
            }
            val storehouseDelta = (BuildingCatalog.storehouseYieldBonusPct(storehouseLv) * 100.0).roundToInt()
            if (storehouseDelta != 0) {
                add(signedModifier("Storehouse Lv. $storehouseLv", storehouseDelta, "%"))
            }
            for (achievement in yieldAchievements) {
                val achDelta = (achievement.totalBonusValue * 100.0).roundToInt()
                if (achDelta != 0) {
                    add(signedModifier(achievement.label, achDelta, "%"))
                }
            }
            for ((category, milestone) in collectionBonuses.activeMilestones) {
                val pct = (milestone.bonuses.resourceYieldBonusPct * 100.0).roundToInt()
                if (pct != 0) {
                    add(signedModifier("Codex: ${category.displayName} (${milestone.requiredCount}/${category.totalTarget})", pct, "%"))
                }
            }
            if (activePet != null) {
                val petForagingPct = (petMods.foragingYieldBonusPct * 100.0).roundToInt()
                if (petForagingPct != 0) {
                    add(
                        signedModifier(
                            "${activePet.name} (Foraging ${activePet.currentStats.foraging})",
                            petForagingPct,
                            "%",
                        )
                    )
                }
                val elementPct = (petMods.elementYieldBonusPct * 100.0).roundToInt()
                if (elementPct != 0) {
                    add(signedModifier("${activePet.name} (Element Synergy)", elementPct, "%"))
                }
                for (trait in activePet.unlockedTraits) {
                    val specificTraitBonus = when (activeBiome) {
                        HexBiome.MOSSY_QUARRY, HexBiome.CRYSTAL_CAVERN, HexBiome.EMBER_CALDERA -> trait.effects.stoneYieldBonusPct
                        HexBiome.MISTY_BOG, HexBiome.FROSTPEAK_RIDGE, HexBiome.ASTRAL_SANCTUM -> trait.effects.berryYieldBonusPct
                        HexBiome.CITADEL, HexBiome.WHISPERING_WOODS, null -> trait.effects.woodYieldBonusPct
                    }
                    val traitPct = ((trait.effects.resourceYieldBonusPct + specificTraitBonus) * 100.0).roundToInt()
                    if (traitPct != 0) {
                        add(signedModifier("${activePet.name} • ${trait.displayName}", traitPct, "%"))
                    }
                }
            }
        }

        val biomeLabel = activeBiome?.displayName ?: "Timber Trails"
        return finalizeBreakdown(
            statKey = "resource_yield",
            label = "Resource Yield",
            icon = "🧺",
            shortDescription = "Harvest multiplier in $biomeLabel from Foraging skill, gear, runes, Storehouse, Codex, and Partner.",
            baseValue = BASE_PERCENT,
            unitSuffix = "%",
            lowerIsBetter = false,
            modifiers = modifiers,
        )
    }

    private fun buildStepStrideBreakdown(
        equippedItems: List<EquipmentItem>,
        socketedRunes: List<ElementalRuneItem>,
        tierMasteryBonuses: TierMasteryGlobalBonuses,
        collectionBonuses: CollectionLogBonuses,
        activePet: Pet?,
        petMods: PetActiveModifiers,
    ): StatBreakdown {
        val preMasteryModifiers = buildList {
            for (item in equippedItems) {
                val reduction = item.stats.stepsPerActionReduction
                if (reduction != 0) {
                    add(signedModifier(item.displayName, -reduction, " steps"))
                }
            }
            for (rune in socketedRunes) {
                val reduction = rune.stats.stepsPerActionReduction
                if (reduction != 0) {
                    add(signedModifier("${rune.displayName} (Socketed)", -reduction, " steps"))
                }
            }
            for ((category, milestone) in collectionBonuses.activeMilestones) {
                val reduction = milestone.bonuses.stepsPerActionReduction
                if (reduction != 0) {
                    add(signedModifier("Codex: ${category.displayName} (${milestone.requiredCount}/${category.totalTarget})", -reduction, " steps"))
                }
            }
            if (activePet != null && petMods.spiritStepsReduction != 0) {
                add(
                    signedModifier(
                        "${activePet.name} (Spirit ${activePet.currentStats.spirit})",
                        -petMods.spiritStepsReduction,
                        " steps",
                    )
                )
            }
            if (activePet != null) {
                for (trait in activePet.unlockedTraits) {
                    val traitRed = trait.effects.stepsPerActionReduction
                    if (traitRed != 0) {
                        add(signedModifier("${activePet.name} • ${trait.displayName}", -traitRed, " steps"))
                    }
                }
            }
        }
        val strideBeforeMastery = (BASE_STEPS_PER_ACTION + preMasteryModifiers.sumOf { it.numericDelta })
            .coerceAtLeast(MIN_STEPS_PER_ACTION)
        val rawModifiers = buildList {
            addAll(preMasteryModifiers)
            for ((tier, perk) in tierMasteryBonuses.activePerks) {
                if (perk.type == MasteryGlobalPerkType.STRIDE_PCT) {
                    val stepDelta = (strideBeforeMastery.toDouble() * perk.value).roundToInt().coerceAtLeast(1)
                    add(signedModifier("Tier ${tier.tierNumber} 3★ Mastery (${perk.label})", -stepDelta, " steps"))
                }
            }
        }

        val unclampedTotal = BASE_STEPS_PER_ACTION + rawModifiers.sumOf { it.numericDelta }
        val modifiers = if (unclampedTotal < MIN_STEPS_PER_ACTION) {
            rawModifiers + signedModifier("Minimum Stride Floor", MIN_STEPS_PER_ACTION - unclampedTotal, " steps")
        } else {
            rawModifiers
        }

        return finalizeBreakdown(
            statKey = "step_stride",
            label = "Step Stride",
            icon = "🥾",
            shortDescription = "Steps required per harvest or encounter action (lower is faster, min 10).",
            baseValue = BASE_STEPS_PER_ACTION,
            unitSuffix = " steps",
            lowerIsBetter = true,
            modifiers = modifiers,
        )
    }

    private fun buildCampfireStaminaBreakdown(
        playerHomestead: PlayerHomestead?,
        tribeBuildings: TribeBuildingsMap,
        tierMasteryBonuses: TierMasteryGlobalBonuses,
        collectionBonuses: CollectionLogBonuses,
    ): StatBreakdown {
        val bedLv = (playerHomestead?.cozyBedLevel ?: 1).coerceIn(1, HomesteadCatalog.MAX_FURNITURE_LEVEL)
        val bedBonus = (bedLv - 1) * 25
        val cabinTier = (playerHomestead?.cabinTier ?: 1).coerceIn(1, HomesteadCatalog.MAX_CABIN_TIER)
        val cabinBonus = HomesteadCatalog.tierInfo(cabinTier).cabinStaminaCapBonus
        val campfireLv = tribeBuildings.levelOf(BuildingType.CENTRAL_CAMPFIRE)
        val campfireBonus = BuildingCatalog.centralCampfireStaminaBonus(campfireLv)
        val modifiers = buildList {
            if (bedBonus > 0) {
                add(signedModifier("Cozy Bed Lv. $bedLv", bedBonus))
            }
            if (cabinBonus > 0) {
                add(signedModifier("Cabin Tier $cabinTier", cabinBonus))
            }
            if (campfireBonus > 0) {
                add(signedModifier("Central Campfire Lv. $campfireLv", campfireBonus))
            }
            for ((tier, perk) in tierMasteryBonuses.activePerks) {
                if (perk.type == MasteryGlobalPerkType.MAX_STAMINA_FLAT) {
                    val flat = perk.value.roundToInt()
                    if (flat > 0) {
                        add(signedModifier("Tier ${tier.tierNumber} 3★ Mastery (${perk.label})", flat))
                    }
                }
            }
            for ((category, milestone) in collectionBonuses.activeMilestones) {
                val flat = milestone.bonuses.maxStaminaFlatBonus
                if (flat > 0) {
                    add(signedModifier("Codex: ${category.displayName} (${milestone.requiredCount}/${category.totalTarget})", flat))
                }
            }
        }
        return finalizeBreakdown(
            statKey = "max_campfire_stamina",
            label = "Campfire Stamina",
            icon = "🔥",
            shortDescription = "Maximum Campfire Stamina capacity for Arena Bounties & Apex Warden skirmishes.",
            baseValue = EffectivePlayerStats.BASE_CAMPFIRE_STAMINA,
            unitSuffix = "",
            lowerIsBetter = false,
            modifiers = modifiers,
        )
    }

    private fun groupAchievementsByBonusType(
        unlockedAchievements: List<UnlockedAchievement>,
    ): Map<PermanentStatBonusType, List<GroupedAchievementBonus>> {
        val deduplicated = unlockedAchievements.distinctBy {
            "${it.scope.dbKey}:${it.achievementKey}:${it.tier.tierNumber}"
        }
        val byKey = deduplicated.groupBy { it.achievementKey }
        val result = mutableMapOf<PermanentStatBonusType, MutableList<GroupedAchievementBonus>>()

        for ((key, entries) in byKey) {
            val definition = AchievementCatalog.byKey(key) ?: continue
            var totalBonus = 0.0
            var highestTier: AchievementTier? = null
            for (entry in entries) {
                val tierSpec = definition.tierSpec(entry.tier) ?: continue
                totalBonus += tierSpec.bonusValue
                if (highestTier == null || entry.tier.tierNumber > highestTier.tierNumber) {
                    highestTier = entry.tier
                }
            }
            if (totalBonus > 0.0 && highestTier != null) {
                result.getOrPut(definition.bonusType) { mutableListOf() }.add(
                    GroupedAchievementBonus(
                        label = "${definition.title} ${highestTier.numeral}",
                        totalBonusValue = totalBonus,
                    )
                )
            }
        }
        return result
    }

    private fun signedModifier(
        sourceName: String,
        delta: Int,
        unitSuffix: String = "",
    ): StatModifierSource {
        val sign = if (delta > 0) "+" else ""
        return StatModifierSource(
            sourceName = sourceName,
            bonusDisplay = "$sign$delta$unitSuffix",
            numericDelta = delta,
        )
    }

    private fun finalizeBreakdown(
        statKey: String,
        label: String,
        icon: String,
        shortDescription: String,
        baseValue: Int,
        unitSuffix: String,
        lowerIsBetter: Boolean,
        modifiers: List<StatModifierSource>,
    ): StatBreakdown {
        val totalValue = baseValue + modifiers.sumOf { it.numericDelta }
        return StatBreakdown(
            statKey = statKey,
            label = label,
            totalDisplay = "$totalValue$unitSuffix",
            baseDisplay = "$baseValue$unitSuffix",
            modifiers = modifiers,
            icon = icon,
            shortDescription = shortDescription,
            baseValue = baseValue,
            totalValue = totalValue,
            unitSuffix = unitSuffix,
            lowerIsBetter = lowerIsBetter,
        )
    }
}
