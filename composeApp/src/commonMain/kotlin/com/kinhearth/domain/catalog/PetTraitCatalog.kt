package com.kinhearth.domain.catalog

import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetStage
import kotlin.math.abs

data class PetTraitEffects(
    val attackBonusPct: Double = 0.0,
    val defenseBonusPct: Double = 0.0,
    val worldBossDamageBonusPct: Double = 0.0,
    val resourceYieldBonusPct: Double = 0.0,
    val woodYieldBonusPct: Double = 0.0,
    val stoneYieldBonusPct: Double = 0.0,
    val berryYieldBonusPct: Double = 0.0,
    val rareDropChanceBonus: Double = 0.0,
    val stepsPerActionReduction: Int = 0,
    val expeditionSpeedBonusPct: Double = 0.0,
    val bondXpBonusPct: Double = 0.0,
) {
    operator fun plus(other: PetTraitEffects): PetTraitEffects = PetTraitEffects(
        attackBonusPct = attackBonusPct + other.attackBonusPct,
        defenseBonusPct = defenseBonusPct + other.defenseBonusPct,
        worldBossDamageBonusPct = worldBossDamageBonusPct + other.worldBossDamageBonusPct,
        resourceYieldBonusPct = resourceYieldBonusPct + other.resourceYieldBonusPct,
        woodYieldBonusPct = woodYieldBonusPct + other.woodYieldBonusPct,
        stoneYieldBonusPct = stoneYieldBonusPct + other.stoneYieldBonusPct,
        berryYieldBonusPct = berryYieldBonusPct + other.berryYieldBonusPct,
        rareDropChanceBonus = rareDropChanceBonus + other.rareDropChanceBonus,
        stepsPerActionReduction = stepsPerActionReduction + other.stepsPerActionReduction,
        expeditionSpeedBonusPct = expeditionSpeedBonusPct + other.expeditionSpeedBonusPct,
        bondXpBonusPct = bondXpBonusPct + other.bondXpBonusPct,
    )

    companion object {
        val NONE = PetTraitEffects()
    }
}

data class PetTrait(
    val key: String,
    val displayName: String,
    val description: String,
    val isSignature: Boolean,
    val effects: PetTraitEffects,
)

object PetTraitCatalog {
    // 8 Inheritable Pool Traits (Slots 1 & 2)
    val KeenEyed = PetTrait(
        key = "keen_eyed",
        displayName = "Keen-Eyed",
        description = "+5% rare drop chance on walks.",
        isSignature = false,
        effects = PetTraitEffects(rareDropChanceBonus = 0.05),
    )

    val SwiftFooted = PetTrait(
        key = "swift_footed",
        displayName = "Swift-Footed",
        description = "-2 steps per action and +8% Sanctuary Expedition speed.",
        isSignature = false,
        effects = PetTraitEffects(stepsPerActionReduction = 2, expeditionSpeedBonusPct = 0.08),
    )

    val Brawler = PetTrait(
        key = "brawler",
        displayName = "Brawler",
        description = "+10% Attack and +10% World Boss damage.",
        isSignature = false,
        effects = PetTraitEffects(attackBonusPct = 0.10, worldBossDamageBonusPct = 0.10),
    )

    val Lucky = PetTrait(
        key = "lucky",
        displayName = "Lucky",
        description = "+8% resource yield and +3% rare drop chance.",
        isSignature = false,
        effects = PetTraitEffects(resourceYieldBonusPct = 0.08, rareDropChanceBonus = 0.03),
    )

    val Prospector = PetTrait(
        key = "prospector",
        displayName = "Prospector",
        description = "+15% River Stone yield and +5% expedition speed.",
        isSignature = false,
        effects = PetTraitEffects(stoneYieldBonusPct = 0.15, expeditionSpeedBonusPct = 0.05),
    )

    val Trailblazer = PetTrait(
        key = "trailblazer",
        displayName = "Trailblazer",
        description = "+12% Bond XP and -1 step per action.",
        isSignature = false,
        effects = PetTraitEffects(bondXpBonusPct = 0.12, stepsPerActionReduction = 1),
    )

    val ForagersHeart = PetTrait(
        key = "forager_heart",
        displayName = "Forager's Heart",
        description = "+12% Oak Wood & Sunberry yield.",
        isSignature = false,
        effects = PetTraitEffects(woodYieldBonusPct = 0.12, berryYieldBonusPct = 0.12),
    )

    val Steadfast = PetTrait(
        key = "steadfast",
        displayName = "Steadfast",
        description = "+12% Defense and +8% World Boss damage.",
        isSignature = false,
        effects = PetTraitEffects(defenseBonusPct = 0.12, worldBossDamageBonusPct = 0.08),
    )

    // 14 Species Signature Adult Perks (Slot 3, unlocked at Lv. 20 / Adult)
    val HearthSpark = PetTrait(
        key = "hearth_spark",
        displayName = "Hearth Spark",
        description = "Signature: +14% Attack and +12% World Boss damage.",
        isSignature = true,
        effects = PetTraitEffects(attackBonusPct = 0.14, worldBossDamageBonusPct = 0.12),
    )

    val BriarSnout = PetTrait(
        key = "briar_snout",
        displayName = "Briar Snout",
        description = "Signature: +18% Oak Wood & Sunberry yield.",
        isSignature = true,
        effects = PetTraitEffects(woodYieldBonusPct = 0.18, berryYieldBonusPct = 0.18),
    )

    val GraniteShell = PetTrait(
        key = "granite_shell",
        displayName = "Granite Shell",
        description = "Signature: +18% Defense and +15% River Stone yield.",
        isSignature = true,
        effects = PetTraitEffects(defenseBonusPct = 0.18, stoneYieldBonusPct = 0.15),
    )

    val Snowstrider = PetTrait(
        key = "snowstrider",
        displayName = "Snowstrider",
        description = "Signature: -3 steps per action and +12% expedition speed.",
        isSignature = true,
        effects = PetTraitEffects(stepsPerActionReduction = 3, expeditionSpeedBonusPct = 0.12),
    )

    val StarlightGaze = PetTrait(
        key = "starlight_gaze",
        displayName = "Starlight Gaze",
        description = "Signature: +8% rare drop chance and +15% Bond XP.",
        isSignature = true,
        effects = PetTraitEffects(rareDropChanceBonus = 0.08, bondXpBonusPct = 0.15),
    )

    val MoltenScales = PetTrait(
        key = "molten_scales",
        displayName = "Molten Scales",
        description = "Signature: +18% Attack, +10% Defense, and +18% World Boss damage.",
        isSignature = true,
        effects = PetTraitEffects(
            attackBonusPct = 0.18,
            defenseBonusPct = 0.10,
            worldBossDamageBonusPct = 0.18,
        ),
    )

    val WildfireAntlers = PetTrait(
        key = "wildfire_antlers",
        displayName = "Wildfire Antlers",
        description = "Signature: +15% Attack and +15% all walk resource yields.",
        isSignature = true,
        effects = PetTraitEffects(attackBonusPct = 0.15, resourceYieldBonusPct = 0.15),
    )

    val GeyserGlide = PetTrait(
        key = "geyser_glide",
        displayName = "Geyser Glide",
        description = "Signature: -3 steps per action, +15% expedition speed, and +10% Bond XP.",
        isSignature = true,
        effects = PetTraitEffects(
            stepsPerActionReduction = 3,
            expeditionSpeedBonusPct = 0.15,
            bondXpBonusPct = 0.10,
        ),
    )

    val SolarRebirth = PetTrait(
        key = "solar_rebirth",
        displayName = "Solar Rebirth",
        description = "Signature: +20% World Boss damage, +15% Attack, and +15% Bond XP.",
        isSignature = true,
        effects = PetTraitEffects(
            attackBonusPct = 0.15,
            worldBossDamageBonusPct = 0.20,
            bondXpBonusPct = 0.15,
        ),
    )

    val PermafrostBastion = PetTrait(
        key = "permafrost_bastion",
        displayName = "Permafrost Bastion",
        description = "Signature: +22% Defense and +18% River Stone yield.",
        isSignature = true,
        effects = PetTraitEffects(defenseBonusPct = 0.22, stoneYieldBonusPct = 0.18),
    )

    val AncientCanopy = PetTrait(
        key = "ancient_canopy",
        displayName = "Ancient Canopy",
        description = "Signature: +20% all resource yields and +12% Defense.",
        isSignature = true,
        effects = PetTraitEffects(resourceYieldBonusPct = 0.20, defenseBonusPct = 0.12),
    )

    val LunarPollen = PetTrait(
        key = "lunar_pollen",
        displayName = "Lunar Pollen",
        description = "Signature: +10% rare drop chance and +18% expedition speed.",
        isSignature = true,
        effects = PetTraitEffects(rareDropChanceBonus = 0.10, expeditionSpeedBonusPct = 0.18),
    )

    val PrismaticTide = PetTrait(
        key = "prismatic_tide",
        displayName = "Prismatic Tide",
        description = "Signature: +25% resource yield, +12% rare drops, and +22% expedition speed.",
        isSignature = true,
        effects = PetTraitEffects(
            resourceYieldBonusPct = 0.25,
            rareDropChanceBonus = 0.12,
            expeditionSpeedBonusPct = 0.22,
        ),
    )

    val ApexDominion = PetTrait(
        key = "apex_dominion",
        displayName = "Apex Dominion",
        description = "Signature: +25% Attack, +25% World Boss damage, and +15% Defense.",
        isSignature = true,
        effects = PetTraitEffects(
            attackBonusPct = 0.25,
            defenseBonusPct = 0.15,
            worldBossDamageBonusPct = 0.25,
        ),
    )

    val inheritablePool: List<PetTrait> = listOf(
        KeenEyed,
        SwiftFooted,
        Brawler,
        Lucky,
        Prospector,
        Trailblazer,
        ForagersHeart,
        Steadfast,
    )

    val allSignatureTraits: List<PetTrait> = listOf(
        HearthSpark,
        BriarSnout,
        GraniteShell,
        Snowstrider,
        StarlightGaze,
        MoltenScales,
        WildfireAntlers,
        GeyserGlide,
        SolarRebirth,
        PermafrostBastion,
        AncientCanopy,
        LunarPollen,
        PrismaticTide,
        ApexDominion,
    )

    val allTraits: List<PetTrait> = inheritablePool + allSignatureTraits

    private val traitsByKey: Map<String, PetTrait> = allTraits.associateBy { it.key }

    fun byKey(key: String): PetTrait? =
        traitsByKey[key.trim().lowercase()]

    fun rollStarterTraits(seed: String): List<String> {
        val hash = abs(seed.hashCode())
        val firstIdx = hash % inheritablePool.size
        val step = 1 + ((hash / inheritablePool.size) % (inheritablePool.size - 1))
        val secondIdx = (firstIdx + step) % inheritablePool.size
        return listOf(inheritablePool[firstIdx].key, inheritablePool[secondIdx].key)
    }

    fun resolvedTraitKeys(pet: Pet): List<String> {
        val valid = pet.traits.mapNotNull { key -> byKey(key)?.takeIf { !it.isSignature }?.key }.distinct()
        return if (valid.size >= 2) {
            valid.take(2)
        } else {
            val fallback = rollStarterTraits("${pet.id}:${pet.speciesInfo.speciesKey}")
            (valid + fallback).distinct().take(2)
        }
    }

    fun unlockedTraitsFor(pet: Pet): List<PetTrait> {
        if (pet.stage == PetStage.EGG) return emptyList()
        val poolKeys = resolvedTraitKeys(pet)
        val slot1 = poolKeys.getOrNull(0)?.let { byKey(it) }
        val slot2 = poolKeys.getOrNull(1)?.let { byKey(it) }
        val slot3 = pet.speciesInfo.signatureTrait

        return when (pet.stage) {
            PetStage.EGG -> emptyList()
            PetStage.ADOLESCENT -> listOfNotNull(slot1)
            PetStage.TEEN -> listOfNotNull(slot1, slot2)
            PetStage.ADULT -> listOfNotNull(slot1, slot2, slot3)
        }
    }

    fun aggregateActiveEffects(pet: Pet): PetTraitEffects =
        unlockedTraitsFor(pet).fold(PetTraitEffects.NONE) { acc, trait ->
            acc + trait.effects
        }
}
