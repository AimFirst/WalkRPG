package com.aimfirststudios.walkrpg.domain.engine

import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.PlayerLoadout
import com.aimfirststudios.walkrpg.domain.model.PlayerSkillsMap
import com.aimfirststudios.walkrpg.domain.model.StarterZone
import com.aimfirststudios.walkrpg.domain.model.TribeBuildingsMap
import com.kinhearth.domain.catalog.AchievementStatBonuses
import com.kinhearth.domain.catalog.BuildingCatalog
import com.kinhearth.domain.catalog.BuildingType
import com.kinhearth.domain.catalog.CollectionLogBonuses
import com.kinhearth.domain.catalog.CraftingStation
import com.kinhearth.domain.catalog.HomesteadPerkBonuses
import com.kinhearth.domain.catalog.SkillCatalog
import com.kinhearth.domain.catalog.SkillType
import com.kinhearth.domain.catalog.TierMasteryGlobalBonuses
import kotlin.math.max
import kotlin.math.roundToInt

data class EffectivePlayerStats(
    val stepsPerAction: Int,
    val baseAttack: Int,
    val baseDefense: Int,
    val effectiveDefenseInMonsterEncounter: Int,
    val maxHp: Int,
    val critRareDropChance: Double,
    val woodYieldMultiplier: Double,
    val stoneYieldMultiplier: Double,
    val berryYieldMultiplier: Double,
    val petBondMultiplier: Double,
    val petHatchSpeedMultiplier: Double,
    val beastDamageBonusPct: Double,
    val blacksmithSpeedReductionPct: Double,
    val alchemySpeedReductionPct: Double,
    val alchemyTreatBonusPct: Double,
    val rareEggChanceBonusPct: Double = 0.0,
    val scoutingGainMultiplier: Double = 1.0,
    val worldBossDamageBonusPct: Double = 0.0,
    val passivePartnerBondXpPerSync: Long = 0L,
    val maxCampfireStamina: Int = BASE_CAMPFIRE_STAMINA,
    val campfireRestRegenBonusPct: Double = 0.0,
) {
    fun effectiveAttack(zone: StarterZone?): Int =
        if (zone?.hasBeasts == true) {
            (baseAttack * (1.0 + beastDamageBonusPct)).roundToInt()
        } else {
            baseAttack
        }

    fun effectiveAttack(biome: HexBiome?): Int =
        if (biome?.hasBeasts == true) {
            (baseAttack * (1.0 + beastDamageBonusPct)).roundToInt()
        } else {
            baseAttack
        }

    fun craftSpeedReductionPct(station: CraftingStation): Double = when (station) {
        CraftingStation.BLACKSMITH -> blacksmithSpeedReductionPct
        CraftingStation.ALCHEMY_LAB -> alchemySpeedReductionPct
    }

    companion object {
        const val BASE_CAMPFIRE_STAMINA: Int = 100
    }
}

object PlayerStatsCalculator {
    private const val BASE_STEPS_PER_ACTION: Int = 50
    private const val MIN_STEPS_PER_ACTION: Int = 10
    private const val BASE_ATTACK: Int = 10
    private const val BASE_DEFENSE: Int = 10
    private const val BASE_MAX_HP: Int = 100

    fun compute(
        player: Player,
        skills: PlayerSkillsMap,
        loadout: PlayerLoadout,
        tribeBuildings: TribeBuildingsMap,
        achievementBonuses: AchievementStatBonuses = AchievementStatBonuses.NONE,
        homesteadPerks: HomesteadPerkBonuses = HomesteadPerkBonuses.NONE,
        tierMasteryBonuses: TierMasteryGlobalBonuses = TierMasteryGlobalBonuses.NONE,
        collectionBonuses: CollectionLogBonuses = CollectionLogBonuses.NONE,
    ): EffectivePlayerStats {
        val equip = loadout.aggregatedStats()

        val foragingLv = skills.levelOf(SkillType.FORAGING)
        val slayingLv = skills.levelOf(SkillType.SLAYING)
        val forgingLv = skills.levelOf(SkillType.FORGING)
        val bondingLv = skills.levelOf(SkillType.BONDING)

        val blacksmithLv = tribeBuildings.levelOf(BuildingType.BLACKSMITH)
        val alchemyLv = tribeBuildings.levelOf(BuildingType.ALCHEMY_LAB)
        val sanctuaryLv = tribeBuildings.levelOf(BuildingType.PET_SANCTUARY)
        val watchtowerLv = tribeBuildings.levelOf(BuildingType.WATCHTOWER)
        val storehouseLv = tribeBuildings.levelOf(BuildingType.STOREHOUSE)
        val campfireLv = tribeBuildings.levelOf(BuildingType.CENTRAL_CAMPFIRE)

        val rawStepsPerAction = max(
            MIN_STEPS_PER_ACTION,
            BASE_STEPS_PER_ACTION - equip.stepsPerActionReduction - collectionBonuses.stepsPerActionReduction,
        )
        val stepsPerAction = if (tierMasteryBonuses.strideReductionPct > 0.0) {
            max(
                MIN_STEPS_PER_ACTION,
                (rawStepsPerAction.toDouble() * (1.0 - tierMasteryBonuses.strideReductionPct)).roundToInt(),
            )
        } else {
            rawStepsPerAction
        }

        val rawAttack = BASE_ATTACK + SkillCatalog.slayingAttackBonus(slayingLv) + equip.attack
        val baseAttack = (
            rawAttack.toDouble() * (
                1.0 +
                    achievementBonuses.combatAttackBonusPct +
                    tierMasteryBonuses.mightBonusPct +
                    SkillCatalog.slayingMightMasteryBonusPct(slayingLv) +
                    collectionBonuses.mightBonusPct
                )
            ).roundToInt()
        val baseDefense = BASE_DEFENSE + SkillCatalog.slayingDefenseBonus(slayingLv) + equip.defense
        val effectiveMonsterDef = (baseDefense * (1.0 + equip.monsterZoneDefenseBonusPct)).roundToInt()
        val maxHp = BASE_MAX_HP +
            (player.level - 1).coerceAtLeast(0) * 10 +
            equip.maxHpBonus +
            SkillCatalog.slayingMaxHpMasteryBonus(slayingLv)

        val critRareDropChance = (
            equip.critRareDropChanceBonus +
                BuildingCatalog.watchtowerRareDropBonusPct(watchtowerLv) +
                SkillCatalog.foragingRareDropBonusPct(foragingLv) +
                collectionBonuses.critRareDropBonusPct
            ).coerceIn(0.0, 0.75)

        val storehouseBonus = BuildingCatalog.storehouseYieldBonusPct(storehouseLv)
        val achievementYieldBonus = achievementBonuses.resourceYieldBonusPct
        val foragingSkillYield = SkillCatalog.foragingYieldBonusPct(foragingLv)
        val collectionYield = collectionBonuses.resourceYieldBonusPct

        val woodYieldMultiplier = 1.0 +
            foragingSkillYield +
            equip.woodcuttingYieldBonusPct +
            equip.lootCapacityBonusPct +
            storehouseBonus +
            achievementYieldBonus +
            collectionYield

        val stoneYieldMultiplier = 1.0 +
            foragingSkillYield +
            equip.miningYieldBonusPct +
            equip.lootCapacityBonusPct +
            storehouseBonus +
            achievementYieldBonus +
            collectionYield

        val berryYieldMultiplier = 1.0 +
            foragingSkillYield +
            equip.foragingYieldBonusPct +
            equip.lootCapacityBonusPct +
            storehouseBonus +
            achievementYieldBonus +
            collectionYield

        val petBondMultiplier = 1.0 +
            SkillCatalog.bondingXpBonusPct(bondingLv) +
            equip.petXpBonusPct +
            BuildingCatalog.petSanctuaryBondXpPct(sanctuaryLv) +
            homesteadPerks.petBondRateBonusPct +
            achievementBonuses.petBondXpBonusPct +
            tierMasteryBonuses.petBondXpBonusPct +
            collectionBonuses.petBondXpBonusPct

        val petHatchSpeedMultiplier = 1.0 +
            SkillCatalog.bondingHatchSpeedPct(bondingLv) +
            equip.petXpBonusPct +
            BuildingCatalog.petSanctuaryHatchSpeedPct(sanctuaryLv)

        val craftingSkillRed = SkillCatalog.forgingSpeedReductionPct(forgingLv)
        val achievementCraftRed = achievementBonuses.craftDurationReductionPct
        val blacksmithSpeedRed = (
            craftingSkillRed +
                BuildingCatalog.blacksmithCraftSpeedReductionPct(blacksmithLv) +
                achievementCraftRed
            ).coerceAtMost(0.75)
        val alchemySpeedRed = (
            craftingSkillRed +
                BuildingCatalog.alchemyCraftSpeedReductionPct(alchemyLv) +
                achievementCraftRed +
                homesteadPerks.alchemyCraftSpeedReductionPct
            ).coerceAtMost(0.75)

        return EffectivePlayerStats(
            stepsPerAction = stepsPerAction,
            baseAttack = baseAttack,
            baseDefense = baseDefense,
            effectiveDefenseInMonsterEncounter = effectiveMonsterDef,
            maxHp = maxHp,
            critRareDropChance = critRareDropChance,
            woodYieldMultiplier = woodYieldMultiplier,
            stoneYieldMultiplier = stoneYieldMultiplier,
            berryYieldMultiplier = berryYieldMultiplier,
            petBondMultiplier = petBondMultiplier,
            petHatchSpeedMultiplier = petHatchSpeedMultiplier,
            beastDamageBonusPct = equip.beastDamageBonusPct,
            blacksmithSpeedReductionPct = blacksmithSpeedRed,
            alchemySpeedReductionPct = alchemySpeedRed,
            alchemyTreatBonusPct = BuildingCatalog.alchemyTreatBonusPct(alchemyLv) +
                homesteadPerks.alchemyTreatBonusPct,
            rareEggChanceBonusPct = achievementBonuses.rareEggChanceBonusPct,
            scoutingGainMultiplier = 1.0 +
                achievementBonuses.scoutingGainBonusPct +
                homesteadPerks.scoutingGainBonusPct,
            worldBossDamageBonusPct = achievementBonuses.worldBossDamageBonusPct,
            passivePartnerBondXpPerSync = homesteadPerks.passivePartnerBondXpPerSync,
            maxCampfireStamina = EffectivePlayerStats.BASE_CAMPFIRE_STAMINA +
                homesteadPerks.maxCampfireStaminaBonus +
                BuildingCatalog.centralCampfireStaminaBonus(campfireLv) +
                tierMasteryBonuses.maxStaminaFlatBonus +
                collectionBonuses.maxStaminaFlatBonus,
            campfireRestRegenBonusPct = homesteadPerks.campfireRestRegenBonusPct,
        )
    }
}
