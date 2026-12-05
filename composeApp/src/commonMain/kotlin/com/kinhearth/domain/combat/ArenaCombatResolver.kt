package com.kinhearth.domain.combat

import com.aimfirststudios.walkrpg.domain.engine.StaminaCalculator
import com.aimfirststudios.walkrpg.domain.model.AdventureSummaryAggregator
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.HeroBodyType
import com.aimfirststudios.walkrpg.domain.model.ItemDisplayResolver
import com.aimfirststudios.walkrpg.domain.model.LootStack
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.PlayerArenaProgress
import com.aimfirststudios.walkrpg.domain.model.PlayerLoadout
import com.aimfirststudios.walkrpg.domain.model.PlayerSkillsMap
import com.aimfirststudios.walkrpg.domain.model.TribeBuildingsMap
import com.aimfirststudios.walkrpg.domain.model.UnlockedAchievement
import com.kinhearth.domain.catalog.AchievementCatalog
import com.kinhearth.domain.catalog.ApexWardenDefinition
import com.kinhearth.domain.catalog.ArenaCatalog
import com.kinhearth.domain.catalog.ArenaRewardItem
import com.kinhearth.domain.catalog.BountyContractDefinition
import com.kinhearth.domain.catalog.CollectionLogBonuses
import com.kinhearth.domain.catalog.PetElement
import com.kinhearth.domain.stats.HeroStatCalculator
import com.kinhearth.ui.sprites.AdventureSprites
import com.kinhearth.ui.sprites.SpriteSpec
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

enum class ArenaMode {
    BOUNTY,
    APEX_WARDEN,
}

enum class CombatActor {
    HERO,
    ENEMY,
}

enum class DamagePopupKind {
    NORMAL,
    CRIT_GOLD,
    ELEMENTAL_BONUS,
    BLOCK_MITIGATION,
}

enum class SkirmishOutcome {
    VICTORY,
    DEFEAT,
    WARDEN_CHIP,
}

data class CombatTurnEvent(
    val turnNumber: Int,
    val actor: CombatActor,
    val damage: Int,
    val mitigatedAmount: Int,
    val popupKind: DamagePopupKind,
    val isCrit: Boolean,
    val isElementalBonus: Boolean,
    val didBlock: Boolean,
    val heroHpAfter: Int,
    val enemyHpAfter: Int,
    val label: String,
)

data class ArenaCombatantSnapshot(
    val heroMaxHp: Int,
    val heroAttack: Int,
    val heroDefense: Int,
    val heroMight: Int,
    val heroSpirit: Int,
    val critChance: Double,
    val blockChance: Double,
    val elementalMatchup: ElementalMatchupPreview,
)

data class ArenaSkirmishResolution(
    val skirmishId: String,
    val mode: ArenaMode,
    val targetId: String,
    val targetTitle: String,
    val targetLevel: Int,
    val targetTier: Int,
    val targetElement: PetElement,
    val targetSpriteSpec: SpriteSpec,
    val heroBodyType: HeroBodyType,
    val heroAccentHex: String,
    val partnerPetName: String?,
    val partnerPetSpriteSpec: SpriteSpec?,
    val combatant: ArenaCombatantSnapshot,
    val enemyStartingHp: Int,
    val enemyMaxHp: Int,
    val enemyRemainingHp: Int,
    val heroRemainingHp: Int,
    val turns: List<CombatTurnEvent>,
    val outcome: SkirmishOutcome,
    val totalDamageDealt: Int,
    val totalDamageTaken: Int,
    val critCount: Int,
    val elementalBonusHits: Int,
    val totalElementalBonusDamage: Int,
    val blocksTriggered: Int,
    val totalDamageMitigated: Int,
    val lootEarned: List<LootStack>,
    val rawItemDrops: Map<String, Long>,
    val xpGained: Long,
    val combatSkillXpGained: Long,
    val updatedArenaProgress: PlayerArenaProgress,
    val unlockedNextBountyLevel: Int? = null,
    val wardenRespawnedAtLevel: Int? = null,
    val staminaSpent: Int = StaminaCalculator.SKIRMISH_STAMINA_COST,
)

object ArenaCombatResolver {
    const val MAX_TURNS: Int = 10
    private const val CRIT_MULTIPLIER: Double = 1.60
    private const val BLOCK_DAMAGE_REDUCTION: Double = 0.40

    fun buildCombatantSnapshot(
        player: Player,
        playerSkills: PlayerSkillsMap,
        playerLoadout: PlayerLoadout,
        tribeBuildings: TribeBuildingsMap,
        unlockedAchievements: List<UnlockedAchievement>,
        activePartnerPet: Pet?,
        enemyElement: PetElement,
        exploredHexes: List<ExploredHex> = emptyList(),
        collectionBonuses: CollectionLogBonuses = CollectionLogBonuses.NONE,
    ): ArenaCombatantSnapshot {
        val statSummary = HeroStatCalculator.compute(
            player = player,
            skills = playerSkills,
            loadout = playerLoadout,
            tribeBuildings = tribeBuildings,
            unlockedAchievements = unlockedAchievements,
            activePartnerPet = activePartnerPet,
            activeBiome = null,
            exploredHexes = exploredHexes,
            collectionBonuses = collectionBonuses,
        )
        val eff = statSummary.effectiveStats
        val might = statSummary.might.totalValue
        val spirit = statSummary.spirit.totalValue

        val critChance = (0.10 + (might.coerceAtLeast(10) - 10) * 0.008).coerceIn(0.10, 0.55)
        val blockChance = (0.10 + (spirit.coerceAtLeast(10) - 10) * 0.008).coerceIn(0.10, 0.50)
        val matchup = ElementalAffinityRules.evaluateMatchup(
            enemyElement = enemyElement,
            activePartnerPet = activePartnerPet,
            gambit = player.combatGambit,
        )

        return ArenaCombatantSnapshot(
            heroMaxHp = eff.maxHp.coerceAtLeast(100),
            heroAttack = might.coerceAtLeast(eff.baseAttack),
            heroDefense = eff.effectiveDefenseInMonsterEncounter,
            heroMight = might,
            heroSpirit = spirit,
            critChance = critChance,
            blockChance = blockChance,
            elementalMatchup = matchup,
        )
    }

    fun resolveBounty(
        contract: BountyContractDefinition,
        selectedLevel: Int,
        player: Player,
        playerSkills: PlayerSkillsMap,
        playerLoadout: PlayerLoadout,
        tribeBuildings: TribeBuildingsMap,
        unlockedAchievements: List<UnlockedAchievement> = emptyList(),
        activePartnerPet: Pet? = null,
        exploredHexes: List<ExploredHex> = emptyList(),
        collectionBonuses: CollectionLogBonuses = CollectionLogBonuses.NONE,
        seed: Long = 42L,
    ): ArenaSkirmishResolution {
        val maxUnlocked = player.arenaProgress.maxUnlockedLevelFor(contract.contractId)
        val safeLevel = selectedLevel.coerceIn(1, maxUnlocked)
        val enemyMaxHp = contract.maxHpAtLevel(safeLevel)
        val enemyAttack = contract.attackAtLevel(safeLevel)
        val enemyDefense = contract.defenseAtLevel(safeLevel)

        val combatant = buildCombatantSnapshot(
            player = player,
            playerSkills = playerSkills,
            playerLoadout = playerLoadout,
            tribeBuildings = tribeBuildings,
            unlockedAchievements = unlockedAchievements,
            activePartnerPet = activePartnerPet,
            enemyElement = contract.element,
            exploredHexes = exploredHexes,
            collectionBonuses = collectionBonuses,
        )

        val sim = simulateTurns(
            combatant = combatant,
            enemyStartHp = enemyMaxHp,
            enemyAttack = enemyAttack,
            enemyDefense = enemyDefense,
            seed = seed,
        )

        val isVictory = sim.enemyRemainingHp <= 0
        val outcome = if (isVictory) SkirmishOutcome.VICTORY else SkirmishOutcome.DEFEAT

        val drops = linkedMapOf<String, Long>()
        var xpGained = 0L
        var combatSkillXp = 10L
        var nextArenaProgress = player.arenaProgress
        var unlockedLevel: Int? = null

        if (isVictory) {
            val (trophy, trophyQty) = contract.trophyRewardAtLevel(safeLevel)
            drops[trophy.id] = trophyQty
            drops[ArenaRewardItem.HunterRenown.id] = contract.renownRewardAtLevel(safeLevel)
            xpGained = contract.playerXpAtLevel(safeLevel)
            combatSkillXp = contract.combatSkillXpAtLevel(safeLevel)
            nextArenaProgress = player.arenaProgress.withBountyVictory(contract.contractId, safeLevel)
            if (safeLevel >= maxUnlocked) {
                unlockedLevel = maxUnlocked + 1
            }
        }

        return ArenaSkirmishResolution(
            skirmishId = "skirmish-${contract.contractId}-lv$safeLevel-$seed",
            mode = ArenaMode.BOUNTY,
            targetId = contract.contractId,
            targetTitle = "${contract.monster.displayName} (Lv. $safeLevel)",
            targetLevel = safeLevel,
            targetTier = contract.tier,
            targetElement = contract.element,
            targetSpriteSpec = contract.sprite,
            heroBodyType = player.heroBodyType,
            heroAccentHex = player.heroAccentHex,
            partnerPetName = activePartnerPet?.takeIf { !it.isEgg }?.name,
            partnerPetSpriteSpec = activePartnerPet?.takeIf { !it.isEgg }?.sprite,
            combatant = combatant,
            enemyStartingHp = enemyMaxHp,
            enemyMaxHp = enemyMaxHp,
            enemyRemainingHp = sim.enemyRemainingHp,
            heroRemainingHp = sim.heroRemainingHp,
            turns = sim.turns,
            outcome = outcome,
            totalDamageDealt = sim.totalDamageDealt,
            totalDamageTaken = sim.totalDamageTaken,
            critCount = sim.critCount,
            elementalBonusHits = sim.elementalBonusHits,
            totalElementalBonusDamage = sim.totalElementalBonusDamage,
            blocksTriggered = sim.blocksTriggered,
            totalDamageMitigated = sim.totalDamageMitigated,
            lootEarned = toLootStacks(drops),
            rawItemDrops = drops,
            xpGained = xpGained,
            combatSkillXpGained = combatSkillXp,
            updatedArenaProgress = nextArenaProgress,
            unlockedNextBountyLevel = unlockedLevel,
            wardenRespawnedAtLevel = null,
        )
    }

    fun resolveApexWarden(
        warden: ApexWardenDefinition,
        player: Player,
        playerSkills: PlayerSkillsMap,
        playerLoadout: PlayerLoadout,
        tribeBuildings: TribeBuildingsMap,
        unlockedAchievements: List<UnlockedAchievement> = emptyList(),
        activePartnerPet: Pet? = null,
        exploredHexes: List<ExploredHex> = emptyList(),
        collectionBonuses: CollectionLogBonuses = CollectionLogBonuses.NONE,
        seed: Long = 42L,
    ): ArenaSkirmishResolution {
        val currentWardenState = player.arenaProgress.stateForWarden(warden)
        val level = currentWardenState.level
        val enemyStartHp = currentWardenState.currentHp
        val enemyMaxHp = currentWardenState.maxHp
        val enemyAttack = warden.attackAtLevel(level)
        val enemyDefense = warden.defenseAtLevel(level)

        val combatant = buildCombatantSnapshot(
            player = player,
            playerSkills = playerSkills,
            playerLoadout = playerLoadout,
            tribeBuildings = tribeBuildings,
            unlockedAchievements = unlockedAchievements,
            activePartnerPet = activePartnerPet,
            enemyElement = warden.element,
            exploredHexes = exploredHexes,
            collectionBonuses = collectionBonuses,
        )

        val sim = simulateTurns(
            combatant = combatant,
            enemyStartHp = enemyStartHp,
            enemyAttack = enemyAttack,
            enemyDefense = enemyDefense,
            seed = seed,
        )

        val isVictory = sim.enemyRemainingHp <= 0
        val outcome = if (isVictory) SkirmishOutcome.VICTORY else SkirmishOutcome.WARDEN_CHIP

        val drops = linkedMapOf<String, Long>()
        var xpGained = 25L * warden.tier.toLong()
        var combatSkillXp = 20L * warden.tier.toLong()
        var respawnLevel: Int? = null

        if (isVictory) {
            drops.putAll(warden.wardenChestLoot(level))
            xpGained = warden.wardenDefeatXp(level)
            combatSkillXp = warden.wardenDefeatCombatXp(level)
            respawnLevel = level + 1
        } else {
            // Participation Renown for chipping the persistent Warden HP pool
            drops[ArenaRewardItem.HunterRenown.id] = warden.tier.toLong()
        }

        val nextArenaProgress = player.arenaProgress.withWardenSkirmishResult(
            definition = warden,
            remainingHpAfterSkirmish = sim.enemyRemainingHp,
        )

        return ArenaSkirmishResolution(
            skirmishId = "skirmish-${warden.wardenKey}-lv$level-$seed",
            mode = ArenaMode.APEX_WARDEN,
            targetId = warden.wardenKey,
            targetTitle = "${warden.displayName} (Lv. $level)",
            targetLevel = level,
            targetTier = warden.tier,
            targetElement = warden.element,
            targetSpriteSpec = warden.sprite,
            heroBodyType = player.heroBodyType,
            heroAccentHex = player.heroAccentHex,
            partnerPetName = activePartnerPet?.takeIf { !it.isEgg }?.name,
            partnerPetSpriteSpec = activePartnerPet?.takeIf { !it.isEgg }?.sprite,
            combatant = combatant,
            enemyStartingHp = enemyStartHp,
            enemyMaxHp = enemyMaxHp,
            enemyRemainingHp = sim.enemyRemainingHp,
            heroRemainingHp = sim.heroRemainingHp,
            turns = sim.turns,
            outcome = outcome,
            totalDamageDealt = sim.totalDamageDealt,
            totalDamageTaken = sim.totalDamageTaken,
            critCount = sim.critCount,
            elementalBonusHits = sim.elementalBonusHits,
            totalElementalBonusDamage = sim.totalElementalBonusDamage,
            blocksTriggered = sim.blocksTriggered,
            totalDamageMitigated = sim.totalDamageMitigated,
            lootEarned = toLootStacks(drops),
            rawItemDrops = drops,
            xpGained = xpGained,
            combatSkillXpGained = combatSkillXp,
            updatedArenaProgress = nextArenaProgress,
            unlockedNextBountyLevel = null,
            wardenRespawnedAtLevel = respawnLevel,
        )
    }

    private data class SimulationResult(
        val turns: List<CombatTurnEvent>,
        val heroRemainingHp: Int,
        val enemyRemainingHp: Int,
        val totalDamageDealt: Int,
        val totalDamageTaken: Int,
        val critCount: Int,
        val elementalBonusHits: Int,
        val totalElementalBonusDamage: Int,
        val blocksTriggered: Int,
        val totalDamageMitigated: Int,
    )

    private fun simulateTurns(
        combatant: ArenaCombatantSnapshot,
        enemyStartHp: Int,
        enemyAttack: Int,
        enemyDefense: Int,
        seed: Long,
    ): SimulationResult {
        val rng = Random(seed)
        // Always start every skirmish at 100% Hero HP
        var heroHp = combatant.heroMaxHp.coerceAtLeast(1)
        var enemyHp = enemyStartHp.coerceAtLeast(1)

        val turns = mutableListOf<CombatTurnEvent>()
        var totalDealt = 0
        var totalTaken = 0
        var critCount = 0
        var elemHits = 0
        var elemBonusTotal = 0
        var blocksTriggered = 0
        var totalMitigated = 0
        var turnCounter = 0

        for (round in 1..MAX_TURNS) {
            if (heroHp <= 0 || enemyHp <= 0) break

            // 1. Hero + Partner Pet Strike
            turnCounter += 1
            val variance = 0.92 + (rng.nextDouble() * 0.16)
            val rawBase = max(
                4.0,
                (combatant.heroAttack.toDouble() * 1.45 - enemyDefense.toDouble() * 0.45) * variance,
            )
            val isCrit = rng.nextDouble() < combatant.critChance
            val critMult = if (isCrit) CRIT_MULTIPLIER else 1.0
            val postCritDamage = rawBase * critMult

            val elemMult = combatant.elementalMatchup.totalMultiplier
            val hasElemBonus = combatant.elementalMatchup.isAdvantageActive && elemMult > 1.0
            val finalHeroDamage = max(3, (postCritDamage * elemMult).roundToInt())
            val elemDelta = if (hasElemBonus) {
                (finalHeroDamage - postCritDamage.roundToInt()).coerceAtLeast(1)
            } else {
                0
            }

            enemyHp = (enemyHp - finalHeroDamage).coerceAtLeast(0)
            totalDealt += finalHeroDamage
            if (isCrit) critCount += 1
            if (hasElemBonus) {
                elemHits += 1
                elemBonusTotal += elemDelta
            }

            val heroPopupKind = when {
                isCrit -> DamagePopupKind.CRIT_GOLD
                hasElemBonus -> DamagePopupKind.ELEMENTAL_BONUS
                else -> DamagePopupKind.NORMAL
            }
            val heroLabel = when {
                isCrit && hasElemBonus -> "CRIT + ELEM -$finalHeroDamage"
                isCrit -> "CRIT -$finalHeroDamage"
                hasElemBonus -> "ELEM -$finalHeroDamage"
                else -> "-$finalHeroDamage"
            }

            turns += CombatTurnEvent(
                turnNumber = turnCounter,
                actor = CombatActor.HERO,
                damage = finalHeroDamage,
                mitigatedAmount = 0,
                popupKind = heroPopupKind,
                isCrit = isCrit,
                isElementalBonus = hasElemBonus,
                didBlock = false,
                heroHpAfter = heroHp,
                enemyHpAfter = enemyHp,
                label = heroLabel,
            )

            if (enemyHp <= 0) break

            // 2. Enemy / Warden Counterstrike
            turnCounter += 1
            val enemyVariance = 0.92 + (rng.nextDouble() * 0.16)
            val rawEnemyStrike = max(4.0, enemyAttack.toDouble() * 1.30 * enemyVariance)
            val armorMitigation = (combatant.heroDefense.toDouble() * 0.50)
            val postArmor = max(2.0, rawEnemyStrike - armorMitigation)
            val didBlock = rng.nextDouble() < combatant.blockChance
            val finalEnemyDamage = if (didBlock) {
                max(1, (postArmor * (1.0 - BLOCK_DAMAGE_REDUCTION)).roundToInt())
            } else {
                max(2, postArmor.roundToInt())
            }
            val mitigated = (rawEnemyStrike.roundToInt() - finalEnemyDamage).coerceAtLeast(0)

            heroHp = (heroHp - finalEnemyDamage).coerceAtLeast(0)
            totalTaken += finalEnemyDamage
            totalMitigated += mitigated
            if (didBlock) blocksTriggered += 1

            turns += CombatTurnEvent(
                turnNumber = turnCounter,
                actor = CombatActor.ENEMY,
                damage = finalEnemyDamage,
                mitigatedAmount = mitigated,
                popupKind = if (didBlock) DamagePopupKind.BLOCK_MITIGATION else DamagePopupKind.NORMAL,
                isCrit = false,
                isElementalBonus = false,
                didBlock = didBlock,
                heroHpAfter = heroHp,
                enemyHpAfter = enemyHp,
                label = if (didBlock) "BLOCK -$finalEnemyDamage" else "-$finalEnemyDamage",
            )
        }

        return SimulationResult(
            turns = turns,
            heroRemainingHp = heroHp,
            enemyRemainingHp = enemyHp,
            totalDamageDealt = totalDealt,
            totalDamageTaken = totalTaken,
            critCount = critCount,
            elementalBonusHits = elemHits,
            totalElementalBonusDamage = elemBonusTotal,
            blocksTriggered = blocksTriggered,
            totalDamageMitigated = totalMitigated,
        )
    }

    private fun toLootStacks(rawDrops: Map<String, Long>): List<LootStack> {
        val stacks = rawDrops.entries.mapNotNull { (itemKey, qty) ->
            if (qty <= 0L) return@mapNotNull null
            val info = ItemDisplayResolver.resolve(itemKey)
            LootStack(
                itemKey = itemKey,
                displayName = info.displayName,
                quantity = qty.toInt(),
                spriteKey = info.sprite?.resourceKey ?: "item_$itemKey",
            )
        }
        return AdventureSummaryAggregator.aggregateLootStacks(stacks)
    }
}
