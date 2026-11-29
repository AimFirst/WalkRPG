package com.aimfirststudios.walkrpg.domain.engine

import com.aimfirststudios.walkrpg.domain.model.AdventureSource
import com.aimfirststudios.walkrpg.domain.model.AdventureSummary
import com.aimfirststudios.walkrpg.domain.model.AdventureSummaryAggregator
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.HatchedPetSummary
import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.HexCoordinate
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.LootStack
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.PlayerLoadout
import com.aimfirststudios.walkrpg.domain.model.PlayerSkillsMap
import com.aimfirststudios.walkrpg.domain.model.SkillProgressDelta
import com.aimfirststudios.walkrpg.domain.model.StarterZone
import com.aimfirststudios.walkrpg.domain.model.TribeBuildingsMap
import com.aimfirststudios.walkrpg.domain.model.ZoneBiome
import com.kinhearth.domain.adventure.AdventureEncounter
import com.kinhearth.domain.adventure.EncounterKind
import com.kinhearth.domain.catalog.AchievementStatBonuses
import com.kinhearth.domain.catalog.ConsumableCatalog
import com.kinhearth.domain.catalog.EnemyCatalog
import com.kinhearth.domain.catalog.HomesteadPerkBonuses
import com.kinhearth.domain.catalog.ResourceNodeCatalog
import com.kinhearth.domain.catalog.SkillCatalog
import com.kinhearth.domain.catalog.SkillType
import com.kinhearth.domain.catalog.WorldBossCatalog
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.random.Random

class StepResolver(
    private val random: Random = Random.Default,
    private val eventBus: GameEventBus? = null,
) {

    fun resolve(
        stepDelta: Long,
        zone: StarterZone,
        player: Player,
        playerSkills: PlayerSkillsMap = PlayerSkillsMap.defaultFor(player.id),
        loadout: PlayerLoadout = PlayerLoadout.empty(),
        tribeBuildings: TribeBuildingsMap = TribeBuildingsMap(),
        activePartnerPet: Pet? = null,
        workoutMinutes: Int = 0,
        personalInventory: InventoryMap = InventoryMap(),
        achievementBonuses: AchievementStatBonuses = AchievementStatBonuses.NONE,
        homesteadPerks: HomesteadPerkBonuses = HomesteadPerkBonuses.NONE,
        encounterBatchId: String = "starter_${zone.name.lowercase()}",
        carryoverSteps: Int = 0,
    ): StepResolutionResult {
        val mappedBiome = when (zone) {
            StarterZone.WHISPERING_WOODS -> HexBiome.WHISPERING_WOODS
            StarterZone.MOSSY_QUARRY -> HexBiome.MOSSY_QUARRY
            StarterZone.MISTFEN_HOLLOW -> HexBiome.MISTY_BOG
        }
        val syntheticHex = ExploredHex(
            tribeId = "starter",
            coordinate = HexCoordinate.STARTER_WOODS,
            biome = mappedBiome,
            tier = 1,
        )
        return resolve(
            stepDelta = stepDelta,
            hex = syntheticHex,
            player = player,
            playerSkills = playerSkills,
            loadout = loadout,
            tribeBuildings = tribeBuildings,
            activePartnerPet = activePartnerPet,
            workoutMinutes = workoutMinutes,
            personalInventory = personalInventory,
            achievementBonuses = achievementBonuses,
            homesteadPerks = homesteadPerks,
            encounterBatchId = encounterBatchId,
            carryoverSteps = carryoverSteps,
        )
    }

    fun resolve(
        stepDelta: Long,
        hex: ExploredHex,
        player: Player,
        playerSkills: PlayerSkillsMap = PlayerSkillsMap.defaultFor(player.id),
        loadout: PlayerLoadout = PlayerLoadout.empty(),
        tribeBuildings: TribeBuildingsMap = TribeBuildingsMap(),
        activePartnerPet: Pet? = null,
        workoutMinutes: Int = 0,
        personalInventory: InventoryMap = InventoryMap(),
        achievementBonuses: AchievementStatBonuses = AchievementStatBonuses.NONE,
        homesteadPerks: HomesteadPerkBonuses = HomesteadPerkBonuses.NONE,
        encounterBatchId: String = "${hex.coordinate.q}_${hex.coordinate.r}",
        carryoverSteps: Int = 0,
    ): StepResolutionResult {
        val safeSteps = stepDelta.coerceAtLeast(0L)
        val safeCarryover = carryoverSteps.coerceAtLeast(0).toLong()
        val safeWorkoutMinutes = workoutMinutes.coerceAtLeast(0)
        val overdriveGranted = safeWorkoutMinutes * OVERDRIVE_STEPS_PER_WORKOUT_MINUTE
        val startingOverdrive = player.overdriveStepsRemaining.coerceAtLeast(0) + overdriveGranted

        val stats = PlayerStatsCalculator.compute(
            player = player,
            skills = playerSkills,
            loadout = loadout,
            tribeBuildings = tribeBuildings,
            achievementBonuses = achievementBonuses,
            homesteadPerks = homesteadPerks,
        )
        val petMods = PetActiveModifiers.from(activePartnerPet, hex.biome)
        val stepsPerAction = max(
            10,
            stats.stepsPerAction - petMods.spiritStepsReduction - petMods.traitEffects.stepsPerActionReduction,
        )

        val hexMasteryProgressBefore = if (hex.isCitadel) {
            0f
        } else {
            HexMasteryRules.overallMasteryProgress(hex.stepsInvested)
        }

        if (safeSteps == 0L) {
            val updatedPlayer = player.copy(overdriveStepsRemaining = startingOverdrive)
            val zeroPetUpdate = activePartnerPet?.let {
                PetProgression.applyWalkSteps(
                    pet = it,
                    stepDelta = 0L,
                    hatchSpeedMultiplier = stats.petHatchSpeedMultiplier,
                    bondXpMultiplier = stats.petBondMultiplier,
                )
            }
            return StepResolutionResult(
                stepsProcessed = 0L,
                stepsPerAction = stepsPerAction,
                actionsResolved = 0,
                remainderSteps = safeCarryover % stepsPerAction.toLong(),
                xpGained = 0L,
                updatedPlayer = updatedPlayer,
                leveledUp = false,
                resourceDrops = emptyMap(),
                scoutingPointsEarned = 0L,
                petUpdate = zeroPetUpdate,
                monstersDefeated = 0,
                combatEncounters = 0,
                skillXpGained = emptyMap(),
                updatedSkills = playerSkills,
                leveledUpSkills = emptyMap(),
                overdriveStepsGranted = overdriveGranted,
                overdriveStepsUsed = 0,
                overdriveStepsRemaining = startingOverdrive,
                overdriveActionsResolved = 0,
                rareDropsTriggered = 0,
                bonusEggDiscovered = false,
                worldBossDamage = 0L,
                hexCoordinate = hex.coordinate,
                hexName = hex.displayTitle,
                hexStepsBefore = hex.stepsInvested.coerceAtLeast(0L),
                hexStepsAfter = hex.stepsInvested.coerceAtLeast(0L),
                hexMasteryStarsBefore = hex.effectiveMasteryStars,
                hexMasteryStarsAfter = hex.effectiveMasteryStars,
                hexMasteryBefore = hexMasteryProgressBefore,
                hexMasteryAfter = hexMasteryProgressBefore,
            )
        }

        val totalActionSteps = safeSteps + safeCarryover
        val actionsResolved = (totalActionSteps / stepsPerAction.toLong()).toInt()
        val remainderSteps = totalActionSteps % stepsPerAction.toLong()
        val overdriveStepsUsed = min(safeSteps, startingOverdrive.toLong()).toInt()
        val overdriveRemainingAfter = (startingOverdrive - overdriveStepsUsed).coerceAtLeast(0)

        val biome = hex.biome
        val hexTier = hex.tier.coerceAtLeast(1)
        val tierLootMult = WorldMapGenerator.tierLootMultiplier(hexTier)
        val tierXpMult = WorldMapGenerator.tierXpMultiplier(hexTier)
        val encounterChance = WorldMapGenerator.scaledEncounterChance(biome, hexTier)
        val monsterPower = WorldMapGenerator.scaledMonsterPower(biome, hexTier)
        val hexStepsBefore = hex.stepsInvested.coerceAtLeast(0L)
        val hexMasteryStarsBefore = hex.effectiveMasteryStars
        val hexStepsAfter = if (hex.isCitadel) hexStepsBefore else hexStepsBefore + safeSteps
        val hexMasteryStarsAfter = if (hex.isCitadel) 0 else HexMasteryRules.starsForSteps(hexStepsAfter)
        val masteryStarsGained = (hexMasteryStarsAfter - hexMasteryStarsBefore).coerceAtLeast(0)
        val masteryYieldMultiplier = 1.0 + HexMasteryRules.resourceYieldBonusPct(hexMasteryStarsBefore)
        val masteryRareEggBonus = if (hex.isCitadel) 0.0 else HexMasteryRules.rareEggChanceBonusPct(hexMasteryStarsBefore)
        val rareElementalEggDropEligible = !hex.isCitadel && HexMasteryRules.unlocksRareElementalEggs(hexMasteryStarsBefore)

        val drops = mutableMapOf<ItemKey, Long>()
        val skillXpEarned = mutableMapOf<SkillType, Long>()
        val companionBonusChance = activePartnerBonusDropChance(activePartnerPet)
        val effectiveAttack = ((stats.effectiveAttack(biome) + petMods.attackFlatBonus).toDouble() *
            (1.0 + petMods.attackBonusPct)).roundToInt()
        val effectiveDefense = (stats.effectiveDefenseInMonsterEncounter.toDouble() *
            (1.0 + petMods.defenseBonusPct)).roundToInt()

        var monstersDefeated = 0
        var combatEncounters = 0
        var totalActionPlayerXp = 0L
        var bonusCombatPlayerXp = 0L
        var overdriveActionsResolved = 0
        var rareDropsTriggered = 0

        val gambit = player.combatGambit.sanitized()
        var simulatedHp = stats.maxHp
        val remainingPotions = ConsumableCatalog.allPotions
            .associate { it.id to personalInventory.quantityOf(it.id) }
            .toMutableMap()
        val potionsConsumed = mutableMapOf<String, Long>()
        var defeatPenaltiesTriggered = 0
        var defeatPenaltiesAvoided = 0
        var elementalRuneActivations = 0
        val resolvedEncounters = mutableListOf<AdventureEncounter>()

        fun addSkillXp(skill: SkillType, baseAmount: Long, xpMult: Double) {
            val scaled = (baseAmount.toDouble() * tierXpMult * xpMult).roundToLong().coerceAtLeast(1L)
            skillXpEarned[skill] = (skillXpEarned[skill] ?: 0L) + scaled
        }

        val baseActionPlayerXp = (BASE_XP_PER_ACTION.toDouble() * tierXpMult).roundToLong()
        val victoryPlayerXp = (COMBAT_VICTORY_PLAYER_XP.toDouble() * tierXpMult).roundToLong()

        repeat(actionsResolved) { actionIndex ->
            val isOverdriveAction = actionIndex.toLong() * stepsPerAction.toLong() < overdriveStepsUsed.toLong()
            if (isOverdriveAction) {
                overdriveActionsResolved += 1
            }
            val xpMult = if (isOverdriveAction) OVERDRIVE_XP_MULTIPLIER else 1.0
            val effectiveRareDropChance = (
                stats.critRareDropChance +
                    petMods.foragingRareDropBonus +
                    petMods.traitEffects.rareDropChanceBonus +
                    if (isOverdriveAction) OVERDRIVE_RARE_DROP_BONUS else 0.0
                ).coerceAtMost(1.0)

            val actionPlayerXp = (baseActionPlayerXp.toDouble() * xpMult).roundToLong()
            totalActionPlayerXp += actionPlayerXp

            val rolledItem = rollBiomeItem(biome)
            val baseYieldMultiplier = when (rolledItem) {
                ItemKey.OAK_WOOD -> stats.woodYieldMultiplier
                ItemKey.RIVER_STONE -> stats.stoneYieldMultiplier
                ItemKey.SUNBERRY -> stats.berryYieldMultiplier
                ItemKey.SCOUTING_POINTS -> 1.0
            }
            val itemSpecificTraitBonus = when (rolledItem) {
                ItemKey.OAK_WOOD -> petMods.traitEffects.woodYieldBonusPct
                ItemKey.RIVER_STONE -> petMods.traitEffects.stoneYieldBonusPct
                ItemKey.SUNBERRY -> petMods.traitEffects.berryYieldBonusPct
                ItemKey.SCOUTING_POINTS -> 0.0
            }
            val petYieldMultiplier = 1.0 +
                petMods.elementYieldBonusPct +
                petMods.foragingYieldBonusPct +
                petMods.traitEffects.resourceYieldBonusPct +
                itemSpecificTraitBonus

            var amount = rollMultipliedAmount(
                baseYieldMultiplier * petYieldMultiplier * tierLootMult * masteryYieldMultiplier
            )
            if (effectiveRareDropChance > 0.0 && random.nextDouble() < effectiveRareDropChance) {
                amount += 1L
                rareDropsTriggered += 1
            }
            if (companionBonusChance > 0.0 && random.nextDouble() < companionBonusChance) {
                amount += 1L
            }
            drops[rolledItem] = (drops[rolledItem] ?: 0L) + amount

            // Usage-based gathering skill XP scaled by hex tier & Overdrive
            val gatherSkill = when (rolledItem) {
                ItemKey.OAK_WOOD -> {
                    val zoneBonus = if (biome.zoneBiome == ZoneBiome.FOREST) 4L else 0L
                    addSkillXp(SkillType.WOODCUTTING, BASE_GATHER_SKILL_XP + zoneBonus, xpMult)
                    SkillType.WOODCUTTING
                }

                ItemKey.RIVER_STONE -> {
                    val zoneBonus = if (biome.zoneBiome == ZoneBiome.QUARRY_CAVERN) 4L else 0L
                    addSkillXp(SkillType.MINING, BASE_GATHER_SKILL_XP + zoneBonus, xpMult)
                    SkillType.MINING
                }

                ItemKey.SUNBERRY -> {
                    val zoneBonus = if (biome.zoneBiome == ZoneBiome.SWAMP) 4L else 0L
                    addSkillXp(SkillType.HERBALISM, BASE_GATHER_SKILL_XP + zoneBonus, xpMult)
                    SkillType.HERBALISM
                }

                ItemKey.SCOUTING_POINTS -> SkillType.WOODCUTTING
            }

            val resourceNode = ResourceNodeCatalog.forItem(rolledItem, biome)
                ?: ResourceNodeCatalog.byBiome(biome)
                ?: ResourceNodeCatalog.OakTree
            var harvestXpForEncounter = actionPlayerXp
            var combatEncounterForAction: AdventureEncounter? = null

            // Tier-scaled monster encounter check (weapon + armor + combat skill + Tier II+ Combat Gambits)
            if (monsterPower > 0 && random.nextDouble() < encounterChance) {
                combatEncounters += 1
                val enemy = EnemyCatalog.primaryMonsterForBiome(biome)
                if (hexTier <= 1) {
                    val winProbability = CombatGambitEvaluator.combatWinProbability(
                        attack = effectiveAttack,
                        defense = effectiveDefense,
                        monsterPower = monsterPower,
                        tier = hexTier,
                    )
                    if (random.nextDouble() < winProbability) {
                        monstersDefeated += 1
                        val combatXp = (victoryPlayerXp.toDouble() * xpMult).roundToLong()
                        bonusCombatPlayerXp += combatXp
                        addSkillXp(SkillType.COMBAT, COMBAT_VICTORY_SKILL_XP, xpMult)
                        val trophyDrop = rollBiomeItem(biome)
                        val trophyQty = max(1L, floor(tierLootMult).toLong())
                        drops[trophyDrop] = (drops[trophyDrop] ?: 0L) + trophyQty
                        if (enemy != null) {
                            combatEncounterForAction = AdventureEncounter(
                                id = "$encounterBatchId-c-$actionIndex",
                                kind = EncounterKind.COMBAT,
                                targetSpriteKey = enemy.sprite.resourceKey,
                                targetDisplayName = enemy.displayName,
                                xpGained = combatXp.toInt(),
                                skillKey = SkillType.COMBAT.dbKey,
                                lootItemKey = trophyDrop.dbKey,
                                lootQuantity = trophyQty.toInt(),
                                damageDealt = max(monsterPower, effectiveAttack),
                            )
                        }
                    } else {
                        addSkillXp(SkillType.COMBAT, COMBAT_SKIRMISH_SKILL_XP, xpMult)
                        if (enemy != null) {
                            combatEncounterForAction = AdventureEncounter(
                                id = "$encounterBatchId-c-$actionIndex",
                                kind = EncounterKind.COMBAT,
                                targetSpriteKey = enemy.sprite.resourceKey,
                                targetDisplayName = enemy.displayName,
                                xpGained = 0,
                                skillKey = SkillType.COMBAT.dbKey,
                                lootItemKey = null,
                                lootQuantity = 0,
                                damageDealt = max(1, effectiveAttack / 2),
                            )
                        }
                    }
                } else {
                    val runeEval = CombatGambitEvaluator.evaluateElementalBonus(
                        gambit = gambit,
                        biome = biome,
                        activePartnerPet = activePartnerPet,
                    )
                    if (runeEval.isAdvantageActive) {
                        elementalRuneActivations += 1
                    }

                    val incomingDamage = CombatGambitEvaluator.estimateEncounterDamage(
                        monsterPower = monsterPower,
                        effectiveDefense = effectiveDefense,
                        tier = hexTier,
                    )
                    simulatedHp = (simulatedHp - incomingDamage).coerceAtLeast(0)
                    val thresholdHp = (stats.maxHp * gambit.healThresholdPercent) / 100

                    var drankPotion = false
                    if (gambit.autoDrinkPotion && simulatedHp <= thresholdHp) {
                        val potion = ConsumableCatalog.nextAvailablePotion(remainingPotions)
                        if (potion != null) {
                            remainingPotions[potion.id] = ((remainingPotions[potion.id] ?: 0L) - 1L).coerceAtLeast(0L)
                            potionsConsumed[potion.id] = (potionsConsumed[potion.id] ?: 0L) + 1L
                            val effectiveHealPercent = (potion.healPercent.toDouble() * (1.0 + stats.potionPotencyBonusPct))
                                .roundToInt()
                                .coerceAtMost(100)
                            val healAmount = (stats.maxHp * effectiveHealPercent) / 100
                            simulatedHp = (simulatedHp + healAmount).coerceAtMost(stats.maxHp)
                            drankPotion = true
                            defeatPenaltiesAvoided += 1
                        }
                    }

                    val winProbability = CombatGambitEvaluator.combatWinProbability(
                        attack = effectiveAttack,
                        defense = effectiveDefense,
                        monsterPower = monsterPower,
                        tier = hexTier,
                        elementalMultiplier = runeEval.powerMultiplier,
                        drankPotion = drankPotion,
                    )
                    if (random.nextDouble() < winProbability) {
                        monstersDefeated += 1
                        val combatXp = (victoryPlayerXp.toDouble() * xpMult).roundToLong()
                        bonusCombatPlayerXp += combatXp
                        addSkillXp(SkillType.COMBAT, COMBAT_VICTORY_SKILL_XP, xpMult)
                        val trophyDrop = rollBiomeItem(biome)
                        val trophyQty = max(1L, floor(tierLootMult).toLong())
                        drops[trophyDrop] = (drops[trophyDrop] ?: 0L) + trophyQty
                        simulatedHp = (simulatedHp + (stats.maxHp / 10)).coerceAtMost(stats.maxHp)
                        if (enemy != null) {
                            combatEncounterForAction = AdventureEncounter(
                                id = "$encounterBatchId-c-$actionIndex",
                                kind = EncounterKind.COMBAT,
                                targetSpriteKey = enemy.sprite.resourceKey,
                                targetDisplayName = enemy.displayName,
                                xpGained = combatXp.toInt(),
                                skillKey = SkillType.COMBAT.dbKey,
                                lootItemKey = trophyDrop.dbKey,
                                lootQuantity = trophyQty.toInt(),
                                damageDealt = max(monsterPower, (effectiveAttack.toDouble() * runeEval.powerMultiplier).roundToInt()),
                            )
                        }
                    } else {
                        addSkillXp(SkillType.COMBAT, COMBAT_SKIRMISH_SKILL_XP, xpMult)
                        if (!drankPotion && simulatedHp <= 0) {
                            defeatPenaltiesTriggered += 1
                            val penalty = (baseActionPlayerXp.toDouble() * 0.15).roundToLong()
                            val beforeTotal = totalActionPlayerXp
                            totalActionPlayerXp = (totalActionPlayerXp - penalty).coerceAtLeast(0L)
                            val actualPenalty = beforeTotal - totalActionPlayerXp
                            harvestXpForEncounter = (harvestXpForEncounter - actualPenalty).coerceAtLeast(0L)
                            simulatedHp = (stats.maxHp / 2).coerceAtLeast(1)
                        }
                        if (enemy != null) {
                            combatEncounterForAction = AdventureEncounter(
                                id = "$encounterBatchId-c-$actionIndex",
                                kind = EncounterKind.COMBAT,
                                targetSpriteKey = enemy.sprite.resourceKey,
                                targetDisplayName = enemy.displayName,
                                xpGained = 0,
                                skillKey = SkillType.COMBAT.dbKey,
                                lootItemKey = null,
                                lootQuantity = 0,
                                damageDealt = max(1, (effectiveAttack.toDouble() * runeEval.powerMultiplier * 0.5).roundToInt()),
                            )
                        }
                    }
                }
            }

            resolvedEncounters += AdventureEncounter(
                id = "$encounterBatchId-h-$actionIndex",
                kind = EncounterKind.HARVEST,
                targetSpriteKey = resourceNode.sprite.resourceKey,
                targetDisplayName = resourceNode.displayName,
                xpGained = harvestXpForEncounter.toInt(),
                skillKey = gatherSkill.dbKey,
                lootItemKey = rolledItem.dbKey,
                lootQuantity = amount.toInt(),
                damageDealt = 0,
            )
            combatEncounterForAction?.let { resolvedEncounters += it }
        }

        var homesteadPassiveBondXp = 0L
        val petUpdate = activePartnerPet?.let { pet ->
            val rawBeastXp = max(1L, safeSteps / STEPS_PER_BEAST_TAMING_XP)
            val beastOverdriveMult = 1.0 + (overdriveStepsUsed.toDouble() / safeSteps.toDouble())
            skillXpEarned[SkillType.BEAST_TAMING] =
                (skillXpEarned[SkillType.BEAST_TAMING] ?: 0L) +
                (rawBeastXp.toDouble() * tierXpMult * beastOverdriveMult).roundToLong().coerceAtLeast(1L)
            val effectiveBondMultiplier = stats.petBondMultiplier *
                (1.0 + petMods.elementBondBonusPct + petMods.traitEffects.bondXpBonusPct)
            val walkedUpdate = PetProgression.applyWalkSteps(
                pet = pet,
                stepDelta = safeSteps,
                hatchSpeedMultiplier = stats.petHatchSpeedMultiplier,
                bondXpMultiplier = effectiveBondMultiplier,
            )
            // Pet Cushion Homestead Perk: passive Bond XP per sync for hatched partner pets
            val passiveBonus = stats.passivePartnerBondXpPerSync
            if (passiveBonus > 0L && walkedUpdate.updatedPet.stage != PetStage.EGG) {
                homesteadPassiveBondXp = passiveBonus
                val beforeStage = walkedUpdate.updatedPet.stage
                val boostedBondXp = walkedUpdate.updatedPet.bondXp + passiveBonus
                val boostedLevel = PetProgression.levelForBondXp(boostedBondXp)
                val boostedStage = PetProgression.stageForHatchedLevel(boostedLevel)
                val boostedPet = walkedUpdate.updatedPet.copy(
                    bondXp = boostedBondXp,
                    level = boostedLevel,
                    stage = boostedStage,
                )
                walkedUpdate.copy(
                    updatedPet = boostedPet,
                    didEvolve = walkedUpdate.didEvolve || boostedStage != beforeStage,
                    bondXpGained = walkedUpdate.bondXpGained + passiveBonus,
                )
            } else {
                walkedUpdate
            }
        }

        val rareEggChance = (
            BASE_RARE_EGG_CHANCE +
                stats.rareEggChanceBonusPct +
                masteryRareEggBonus +
                if (overdriveActionsResolved > 0) OVERDRIVE_RARE_DROP_BONUS else 0.0
            ).coerceAtMost(1.0)
        val bonusEggDiscovered = actionsResolved > 0 && random.nextDouble() < rareEggChance

        var updatedSkills = playerSkills
        val leveledUpSkills = mutableMapOf<SkillType, Int>()
        skillXpEarned.forEach { (skill, delta) ->
            val beforeLevel = updatedSkills.levelOf(skill)
            updatedSkills = updatedSkills.withAddedXp(player.id, skill, delta)
            val afterLevel = updatedSkills.levelOf(skill)
            if (afterLevel > beforeLevel) {
                leveledUpSkills[skill] = afterLevel
            }
        }

        val xpGained = totalActionPlayerXp + bonusCombatPlayerXp
        val newTotalXp = player.xp + xpGained
        val newLevel = LevelProgression.levelForTotalXp(newTotalXp)
        val updatedPlayer = player.copy(
            xp = newTotalXp,
            level = newLevel,
            overdriveStepsRemaining = overdriveRemainingAfter,
        )
        val combatPower = effectiveAttack + (effectiveDefense / 2)
        val baseWorldBossDamage = WorldBossCatalog.calculateBossDamage(
            steps = safeSteps,
            combatPower = combatPower,
            actionsResolved = actionsResolved,
            overdriveActionsResolved = overdriveActionsResolved,
        )
        val worldBossDamage = (
            baseWorldBossDamage.toDouble() *
                petMods.worldBossDamageMultiplier *
                (1.0 + stats.worldBossDamageBonusPct)
            ).roundToLong()

        val scoutingEarned = (safeSteps.toDouble() * stats.scoutingGainMultiplier)
            .roundToLong()
            .coerceAtLeast(safeSteps)

        val emittedEvents = buildList {
            if (safeSteps > 0L) {
                add(
                    GameEvent.StepsResolved(
                        stepsWalked = safeSteps,
                        biome = biome,
                        monstersDefeated = monstersDefeated,
                    )
                )
            }
            if (petUpdate?.didHatch == true) {
                add(
                    GameEvent.EggHatched(
                        petId = petUpdate.updatedPet.id,
                        species = petUpdate.updatedPet.species,
                    )
                )
            }
        }
        emittedEvents.forEach { eventBus?.publish(it) }

        val hexMasteryProgressAfter = if (hex.isCitadel) {
            0f
        } else {
            HexMasteryRules.overallMasteryProgress(hexStepsAfter)
        }

        val lootStacks = AdventureSummaryAggregator.aggregateLootStacks(
            drops.entries.mapNotNull { (key, qty) ->
                if (qty <= 0L) {
                    null
                } else {
                    LootStack(
                        itemKey = key.dbKey,
                        displayName = key.displayName,
                        quantity = qty.toInt(),
                        spriteKey = key.sprite.resourceKey,
                    )
                }
            }
        )

        val skillProgressDeltas = AdventureSummaryAggregator.aggregateSkillDeltas(
            existing = emptyList(),
            incoming = skillXpEarned.entries.mapNotNull { (skill, delta) ->
                if (delta <= 0L) {
                    null
                } else {
                    val beforeSnap = SkillCatalog.progressSnapshot(playerSkills.xpOf(skill))
                    val afterSnap = SkillCatalog.progressSnapshot(updatedSkills.xpOf(skill))
                    SkillProgressDelta(
                        skillKey = skill.dbKey,
                        displayName = skill.displayName,
                        xpGained = delta.toInt(),
                        levelBefore = beforeSnap.level,
                        levelAfter = afterSnap.level,
                        progressFractionBefore = beforeSnap.progressFraction,
                        progressFractionAfter = afterSnap.progressFraction,
                    )
                }
            },
        )

        val petLevelBefore = activePartnerPet?.takeIf { !it.isEgg }?.level
        val petLevelAfter = petUpdate?.updatedPet?.takeIf { !it.isEgg }?.level
        val petProgressBefore = activePartnerPet?.takeIf { !it.isEgg }?.let {
            PetProgression.levelProgressFraction(it.bondXp)
        } ?: 0f
        val petProgressAfter = petUpdate?.updatedPet?.takeIf { !it.isEgg }?.let {
            PetProgression.levelProgressFraction(it.bondXp)
        } ?: 0f
        val hatchedPartnerPet = petUpdate?.takeIf { it.didHatch }?.updatedPet?.let { hatched ->
            HatchedPetSummary(
                petId = hatched.id,
                petName = hatched.name,
                speciesKey = hatched.speciesInfo.speciesKey,
                speciesDisplayName = hatched.speciesInfo.displayName,
                spriteKey = hatched.sprite.resourceKey,
                fromIncubator = false,
            )
        }

        return StepResolutionResult(
            stepsProcessed = safeSteps,
            stepsPerAction = stepsPerAction,
            actionsResolved = actionsResolved,
            remainderSteps = remainderSteps,
            xpGained = xpGained,
            updatedPlayer = updatedPlayer,
            leveledUp = newLevel > player.level,
            resourceDrops = drops.toMap(),
            lootStacks = lootStacks,
            scoutingPointsEarned = scoutingEarned,
            petUpdate = petUpdate,
            monstersDefeated = monstersDefeated,
            combatEncounters = combatEncounters,
            skillXpGained = skillXpEarned.toMap(),
            skillProgressDeltas = skillProgressDeltas,
            updatedSkills = updatedSkills,
            leveledUpSkills = leveledUpSkills.toMap(),
            overdriveStepsGranted = overdriveGranted,
            overdriveStepsUsed = overdriveStepsUsed,
            overdriveStepsRemaining = overdriveRemainingAfter,
            overdriveActionsResolved = overdriveActionsResolved,
            rareDropsTriggered = rareDropsTriggered,
            bonusEggDiscovered = bonusEggDiscovered,
            worldBossDamage = worldBossDamage,
            potionsConsumed = potionsConsumed.toMap(),
            defeatPenaltiesTriggered = defeatPenaltiesTriggered,
            defeatPenaltiesAvoided = defeatPenaltiesAvoided,
            elementalRuneActivations = elementalRuneActivations,
            partnerElementMatched = petMods.elementMatched,
            partnerElementYieldBonusPct = (petMods.elementYieldBonusPct * 100.0).roundToInt(),
            partnerBondBonusPct = (petMods.elementBondBonusPct * 100.0).roundToInt(),
            homesteadPassiveBondXp = homesteadPassiveBondXp,
            petName = petUpdate?.updatedPet?.name,
            petSpriteKey = petUpdate?.updatedPet?.sprite?.resourceKey,
            petLevelBefore = petLevelBefore,
            petLevelAfter = petLevelAfter,
            petProgressFractionBefore = petProgressBefore,
            petProgressFractionAfter = petProgressAfter,
            hatchedPartnerPet = hatchedPartnerPet,
            hexCoordinate = hex.coordinate,
            hexName = hex.displayTitle,
            hexStepsBefore = hexStepsBefore,
            hexStepsAfter = hexStepsAfter,
            hexMasteryStarsBefore = hexMasteryStarsBefore,
            hexMasteryStarsAfter = hexMasteryStarsAfter,
            hexMasteryBefore = hexMasteryProgressBefore,
            hexMasteryAfter = hexMasteryProgressAfter,
            masteryStarsGained = masteryStarsGained,
            rareElementalEggDropEligible = rareElementalEggDropEligible,
            emittedEvents = emittedEvents,
            encounters = resolvedEncounters.toList(),
        )
    }

    private fun rollMultipliedAmount(multiplier: Double): Long {
        val safeMult = multiplier.coerceAtLeast(1.0)
        val guaranteed = floor(safeMult).toLong()
        val fractional = safeMult - guaranteed.toDouble()
        val extra = if (fractional > 0.0 && random.nextDouble() < fractional) 1L else 0L
        return guaranteed + extra
    }

    private fun rollBiomeItem(biome: HexBiome): ItemKey {
        val totalWeight = biome.woodWeight + biome.stoneWeight + biome.berryWeight
        val roll = random.nextInt(totalWeight)
        return when {
            roll < biome.woodWeight -> ItemKey.OAK_WOOD
            roll < biome.woodWeight + biome.stoneWeight -> ItemKey.RIVER_STONE
            else -> ItemKey.SUNBERRY
        }
    }

    private fun activePartnerBonusDropChance(pet: Pet?): Double {
        if (pet == null || pet.stage == PetStage.EGG) return 0.0
        val stageBase = when (pet.stage) {
            PetStage.EGG -> 0.0
            PetStage.ADOLESCENT -> 0.08
            PetStage.TEEN -> 0.16
            PetStage.ADULT -> 0.25
        }
        val levelBonus = (pet.level.coerceAtLeast(1) - 1) * 0.005
        return (stageBase + levelBonus).coerceAtMost(0.40)
    }

    companion object {
        const val BASE_XP_PER_ACTION: Long = 15L
        const val COMBAT_VICTORY_PLAYER_XP: Long = 10L
        const val BASE_GATHER_SKILL_XP: Long = 12L
        const val COMBAT_VICTORY_SKILL_XP: Long = 18L
        const val COMBAT_SKIRMISH_SKILL_XP: Long = 10L
        const val STEPS_PER_BEAST_TAMING_XP: Long = 25L
        const val OVERDRIVE_STEPS_PER_WORKOUT_MINUTE: Int = 50
        const val OVERDRIVE_XP_MULTIPLIER: Double = 2.0
        const val OVERDRIVE_RARE_DROP_BONUS: Double = 0.25
        const val BASE_RARE_EGG_CHANCE: Double = 0.02
    }
}

data class StepResolutionResult(
    val stepsProcessed: Long,
    val stepsPerAction: Int,
    val actionsResolved: Int,
    val remainderSteps: Long,
    val xpGained: Long,
    val updatedPlayer: Player,
    val leveledUp: Boolean,
    val resourceDrops: Map<ItemKey, Long>,
    val lootStacks: List<LootStack> = emptyList(),
    val scoutingPointsEarned: Long,
    val petUpdate: PetStepUpdate?,
    val monstersDefeated: Int = 0,
    val combatEncounters: Int = 0,
    val skillXpGained: Map<SkillType, Long> = emptyMap(),
    val skillProgressDeltas: List<SkillProgressDelta> = emptyList(),
    val updatedSkills: PlayerSkillsMap = PlayerSkillsMap(),
    val leveledUpSkills: Map<SkillType, Int> = emptyMap(),
    val overdriveStepsGranted: Int = 0,
    val overdriveStepsUsed: Int = 0,
    val overdriveStepsRemaining: Int = updatedPlayer.overdriveStepsRemaining,
    val overdriveActionsResolved: Int = 0,
    val rareDropsTriggered: Int = 0,
    val bonusEggDiscovered: Boolean = false,
    val worldBossDamage: Long = 0L,
    val potionsConsumed: Map<String, Long> = emptyMap(),
    val defeatPenaltiesTriggered: Int = 0,
    val defeatPenaltiesAvoided: Int = 0,
    val elementalRuneActivations: Int = 0,
    val partnerElementMatched: Boolean = false,
    val partnerElementYieldBonusPct: Int = 0,
    val partnerBondBonusPct: Int = 0,
    val homesteadPassiveBondXp: Long = 0L,
    val petName: String? = null,
    val petSpriteKey: String? = null,
    val petLevelBefore: Int? = null,
    val petLevelAfter: Int? = null,
    val petProgressFractionBefore: Float = 0f,
    val petProgressFractionAfter: Float = 0f,
    val hatchedPartnerPet: HatchedPetSummary? = null,
    val hexCoordinate: HexCoordinate = HexCoordinate.STARTER_WOODS,
    val hexName: String = "",
    val hexStepsBefore: Long = 0L,
    val hexStepsAfter: Long = 0L,
    val hexMasteryStarsBefore: Int = 0,
    val hexMasteryStarsAfter: Int = 0,
    val hexMasteryBefore: Float = 0f,
    val hexMasteryAfter: Float = 0f,
    val masteryStarsGained: Int = 0,
    val rareElementalEggDropEligible: Boolean = false,
    val emittedEvents: List<GameEvent> = emptyList(),
    val encounters: List<AdventureEncounter> = emptyList(),
) {
    fun toAdventureSummary(
        summaryId: String,
        source: AdventureSource = AdventureSource.AUTO_SYNC,
        worldBossDamage: Int = this.worldBossDamage.toInt(),
        worldBossName: String? = null,
        worldBossKey: String? = null,
        worldBossDefeated: Boolean = false,
        incubatorHatchedPets: List<HatchedPetSummary> = emptyList(),
        bonusEggSpecies: String? = null,
        bonusEggSpeciesKey: String? = null,
        createdAtEpochMillis: Long = 0L,
    ): AdventureSummary = AdventureSummary(
        summaryId = summaryId,
        source = source,
        hexQ = hexCoordinate.q,
        hexR = hexCoordinate.r,
        hexName = hexName,
        stepsWalked = stepsProcessed.toInt(),
        overdriveStepsUsed = overdriveStepsUsed,
        actionsResolved = actionsResolved,
        xpGained = xpGained,
        leveledUpTo = updatedPlayer.level.takeIf { leveledUp },
        monstersDefeated = monstersDefeated,
        hexMasteryBefore = hexMasteryBefore,
        hexMasteryAfter = hexMasteryAfter,
        newMasteryStars = masteryStarsGained,
        hexMasteryStarsAfter = hexMasteryStarsAfter,
        itemsGathered = lootStacks,
        skillGains = skillProgressDeltas,
        petName = petName,
        petSpriteKey = petSpriteKey,
        petXpGained = petUpdate?.bondXpGained?.toInt() ?: 0,
        petLevelBefore = petLevelBefore,
        petLevelAfter = petLevelAfter,
        petProgressFractionBefore = petProgressFractionBefore,
        petProgressFractionAfter = petProgressFractionAfter,
        hatchedPets = listOfNotNull(hatchedPartnerPet) + incubatorHatchedPets,
        bonusEggSpecies = bonusEggSpecies,
        bonusEggSpeciesKey = bonusEggSpeciesKey,
        worldBossDamage = worldBossDamage,
        worldBossName = worldBossName,
        worldBossKey = worldBossKey,
        worldBossDefeated = worldBossDefeated,
        createdAtEpochMillis = createdAtEpochMillis,
    )
}
