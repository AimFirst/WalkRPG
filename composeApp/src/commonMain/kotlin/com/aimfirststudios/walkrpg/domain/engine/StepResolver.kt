package com.aimfirststudios.walkrpg.domain.engine

import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.PlayerLoadout
import com.aimfirststudios.walkrpg.domain.model.PlayerSkillsMap
import com.aimfirststudios.walkrpg.domain.model.StarterZone
import com.aimfirststudios.walkrpg.domain.model.TribeBuildingsMap
import com.aimfirststudios.walkrpg.domain.model.ZoneBiome
import com.kinhearth.domain.catalog.SkillType
import kotlin.math.floor
import kotlin.math.max
import kotlin.random.Random

class StepResolver(
    private val random: Random = Random.Default,
) {

    fun resolve(
        stepDelta: Long,
        zone: StarterZone,
        player: Player,
        playerSkills: PlayerSkillsMap = PlayerSkillsMap.defaultFor(player.id),
        loadout: PlayerLoadout = PlayerLoadout.empty(),
        tribeBuildings: TribeBuildingsMap = TribeBuildingsMap(),
        activePartnerPet: Pet? = null,
    ): StepResolutionResult {
        val safeSteps = stepDelta.coerceAtLeast(0L)
        val stats = PlayerStatsCalculator.compute(
            player = player,
            skills = playerSkills,
            loadout = loadout,
            tribeBuildings = tribeBuildings,
        )
        val stepsPerAction = stats.stepsPerAction

        if (safeSteps == 0L) {
            return StepResolutionResult(
                stepsProcessed = 0L,
                stepsPerAction = stepsPerAction,
                actionsResolved = 0,
                remainderSteps = 0L,
                xpGained = 0L,
                updatedPlayer = player,
                leveledUp = false,
                resourceDrops = emptyMap(),
                scoutingPointsEarned = 0L,
                petUpdate = activePartnerPet?.let {
                    PetProgression.applyWalkSteps(
                        pet = it,
                        stepDelta = 0L,
                        hatchSpeedMultiplier = stats.petHatchSpeedMultiplier,
                        bondXpMultiplier = stats.petBondMultiplier,
                    )
                },
                monstersDefeated = 0,
                combatEncounters = 0,
                skillXpGained = emptyMap(),
                updatedSkills = playerSkills,
                leveledUpSkills = emptyMap(),
            )
        }

        val actionsResolved = (safeSteps / stepsPerAction).toInt()
        val remainderSteps = safeSteps % stepsPerAction

        val drops = mutableMapOf<ItemKey, Long>()
        val skillXpEarned = mutableMapOf<SkillType, Long>()
        val companionBonusChance = activePartnerBonusDropChance(activePartnerPet)
        val effectiveAttack = stats.effectiveAttack(zone)
        val effectiveDefense = stats.effectiveDefenseInMonsterEncounter

        var monstersDefeated = 0
        var combatEncounters = 0
        var bonusCombatPlayerXp = 0L

        fun addSkillXp(skill: SkillType, amount: Long) {
            if (amount > 0L) {
                skillXpEarned[skill] = (skillXpEarned[skill] ?: 0L) + amount
            }
        }

        repeat(actionsResolved) {
            val rolledItem = rollZoneItem(zone)
            val yieldMultiplier = when (rolledItem) {
                ItemKey.OAK_WOOD -> stats.woodYieldMultiplier
                ItemKey.RIVER_STONE -> stats.stoneYieldMultiplier
                ItemKey.SUNBERRY -> stats.berryYieldMultiplier
                ItemKey.SCOUTING_POINTS -> 1.0
            }

            var amount = rollMultipliedAmount(yieldMultiplier)
            if (stats.critRareDropChance > 0.0 && random.nextDouble() < stats.critRareDropChance) {
                amount += 1L
            }
            if (companionBonusChance > 0.0 && random.nextDouble() < companionBonusChance) {
                amount += 1L
            }
            drops[rolledItem] = (drops[rolledItem] ?: 0L) + amount

            // Usage-based gathering skill XP
            when (rolledItem) {
                ItemKey.OAK_WOOD -> {
                    val zoneBonus = if (zone.biome == ZoneBiome.FOREST) 4L else 0L
                    addSkillXp(SkillType.WOODCUTTING, BASE_GATHER_SKILL_XP + zoneBonus)
                }

                ItemKey.RIVER_STONE -> {
                    val zoneBonus = if (zone.biome == ZoneBiome.QUARRY_CAVERN) 4L else 0L
                    addSkillXp(SkillType.MINING, BASE_GATHER_SKILL_XP + zoneBonus)
                }

                ItemKey.SUNBERRY -> {
                    val zoneBonus = if (zone.biome == ZoneBiome.SWAMP) 4L else 0L
                    addSkillXp(SkillType.HERBALISM, BASE_GATHER_SKILL_XP + zoneBonus)
                }

                ItemKey.SCOUTING_POINTS -> Unit
            }

            // Monster encounter check
            if (random.nextDouble() < zone.monsterEncounterChance) {
                combatEncounters += 1
                val winProbability = combatWinProbability(
                    attack = effectiveAttack,
                    defense = effectiveDefense,
                    monsterPower = zone.monsterPower,
                )
                if (random.nextDouble() < winProbability) {
                    monstersDefeated += 1
                    bonusCombatPlayerXp += COMBAT_VICTORY_PLAYER_XP
                    addSkillXp(SkillType.COMBAT, COMBAT_VICTORY_SKILL_XP)
                    val trophyDrop = rollZoneItem(zone)
                    drops[trophyDrop] = (drops[trophyDrop] ?: 0L) + 1L
                } else {
                    addSkillXp(SkillType.COMBAT, COMBAT_SKIRMISH_SKILL_XP)
                }
            }
        }

        val petUpdate = activePartnerPet?.let { pet ->
            addSkillXp(SkillType.BEAST_TAMING, max(1L, safeSteps / STEPS_PER_BEAST_TAMING_XP))
            PetProgression.applyWalkSteps(
                pet = pet,
                stepDelta = safeSteps,
                hatchSpeedMultiplier = stats.petHatchSpeedMultiplier,
                bondXpMultiplier = stats.petBondMultiplier,
            )
        }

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

        val xpGained = actionsResolved.toLong() * BASE_XP_PER_ACTION + bonusCombatPlayerXp
        val newTotalXp = player.xp + xpGained
        val newLevel = LevelProgression.levelForTotalXp(newTotalXp)
        val updatedPlayer = player.copy(
            xp = newTotalXp,
            level = newLevel,
        )

        return StepResolutionResult(
            stepsProcessed = safeSteps,
            stepsPerAction = stepsPerAction,
            actionsResolved = actionsResolved,
            remainderSteps = remainderSteps,
            xpGained = xpGained,
            updatedPlayer = updatedPlayer,
            leveledUp = newLevel > player.level,
            resourceDrops = drops.toMap(),
            scoutingPointsEarned = safeSteps,
            petUpdate = petUpdate,
            monstersDefeated = monstersDefeated,
            combatEncounters = combatEncounters,
            skillXpGained = skillXpEarned.toMap(),
            updatedSkills = updatedSkills,
            leveledUpSkills = leveledUpSkills.toMap(),
        )
    }

    private fun rollMultipliedAmount(multiplier: Double): Long {
        val safeMult = multiplier.coerceAtLeast(1.0)
        val guaranteed = floor(safeMult).toLong()
        val fractional = safeMult - guaranteed.toDouble()
        val extra = if (fractional > 0.0 && random.nextDouble() < fractional) 1L else 0L
        return guaranteed + extra
    }

    private fun combatWinProbability(
        attack: Int,
        defense: Int,
        monsterPower: Int,
    ): Double {
        val playerPower = attack + (defense * 0.65)
        val ratio = playerPower / (playerPower + monsterPower.toDouble())
        return ratio.coerceIn(0.35, 0.96)
    }

    private fun rollZoneItem(zone: StarterZone): ItemKey {
        val totalWeight = zone.woodWeight + zone.stoneWeight + zone.berryWeight
        val roll = random.nextInt(totalWeight)
        return when {
            roll < zone.woodWeight -> ItemKey.OAK_WOOD
            roll < zone.woodWeight + zone.stoneWeight -> ItemKey.RIVER_STONE
            else -> ItemKey.SUNBERRY
        }
    }

    private fun activePartnerBonusDropChance(pet: Pet?): Double {
        if (pet == null || pet.stage == PetStage.EGG) return 0.0
        val stageBase = when (pet.stage) {
            PetStage.EGG -> 0.0
            PetStage.HATCHLING -> 0.08
            PetStage.JUVENILE -> 0.16
            PetStage.GUARDIAN -> 0.25
        }
        val bondBonus = (PetProgression.bondLevel(pet.bondXp) - 1) * 0.01
        return (stageBase + bondBonus).coerceAtMost(0.40)
    }

    companion object {
        const val BASE_XP_PER_ACTION: Long = 15L
        const val COMBAT_VICTORY_PLAYER_XP: Long = 10L
        const val BASE_GATHER_SKILL_XP: Long = 12L
        const val COMBAT_VICTORY_SKILL_XP: Long = 18L
        const val COMBAT_SKIRMISH_SKILL_XP: Long = 10L
        const val STEPS_PER_BEAST_TAMING_XP: Long = 25L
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
    val scoutingPointsEarned: Long,
    val petUpdate: PetStepUpdate?,
    val monstersDefeated: Int = 0,
    val combatEncounters: Int = 0,
    val skillXpGained: Map<SkillType, Long> = emptyMap(),
    val updatedSkills: PlayerSkillsMap = PlayerSkillsMap(),
    val leveledUpSkills: Map<SkillType, Int> = emptyMap(),
)
