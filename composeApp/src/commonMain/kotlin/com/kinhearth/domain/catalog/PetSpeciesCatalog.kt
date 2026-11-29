package com.kinhearth.domain.catalog

import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.kinhearth.ui.sprites.HasSprite
import com.kinhearth.ui.sprites.SpriteSpec
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class PetElement(
    val dbKey: String,
    val displayName: String,
    val icon: String,
) {
    @SerialName("flame")
    FLAME("flame", "Flame", "🔥"),

    @SerialName("moss")
    MOSS("moss", "Moss", "🌿"),

    @SerialName("stone")
    STONE("stone", "Stone", "🪨"),

    @SerialName("frost")
    FROST("frost", "Frost", "❄️"),

    @SerialName("astral")
    ASTRAL("astral", "Astral", "✨");

    companion object {
        fun fromDbKey(raw: String): PetElement? =
            entries.firstOrNull { it.dbKey.equals(raw, ignoreCase = true) }
    }
}

@Serializable
enum class PetRarity(
    val dbKey: String,
    val displayName: String,
    val totalStatGrowthPerLevel: Int,
    val hatchSteps: Int,
) {
    @SerialName("common")
    COMMON("common", "Common", totalStatGrowthPerLevel = 2, hatchSteps = 2_000),

    @SerialName("rare")
    RARE("rare", "Rare", totalStatGrowthPerLevel = 3, hatchSteps = 3_500),

    @SerialName("mythic")
    MYTHIC("mythic", "Mythic", totalStatGrowthPerLevel = 4, hatchSteps = 5_000);

    companion object {
        fun fromDbKey(raw: String): PetRarity =
            entries.firstOrNull { it.dbKey.equals(raw.trim(), ignoreCase = true) } ?: COMMON
    }
}

data class PetStats(
    val might: Int,
    val foraging: Int,
    val spirit: Int,
) {
    val total: Int get() = might + foraging + spirit

    operator fun plus(other: PetStats): PetStats = PetStats(
        might = might + other.might,
        foraging = foraging + other.foraging,
        spirit = spirit + other.spirit,
    )

    operator fun times(multiplier: Int): PetStats = PetStats(
        might = might * multiplier,
        foraging = foraging * multiplier,
        spirit = spirit * multiplier,
    )
}

typealias PetSpecies = PetSpeciesInfo

data class PetSpeciesInfo(
    val speciesKey: String,
    val displayName: String,
    val defaultHatchedName: String,
    val element: PetElement,
    val rarity: PetRarity,
    val baseStats: PetStats,
    val statGrowthPerLevel: PetStats,
    val favoriteTreatId: String,
    val signatureTraitKey: String,
    val fusionClue: String,
    val description: String,
    val secondaryElement: PetElement? = null,
    val spriteStem: String = speciesKey,
) : HasSprite {
    init {
        require(statGrowthPerLevel.total == rarity.totalStatGrowthPerLevel) {
            "$displayName growth total ${statGrowthPerLevel.total} must equal ${rarity.displayName} (${rarity.totalStatGrowthPerLevel})"
        }
    }

    val isHybrid: Boolean
        get() = rarity != PetRarity.COMMON

    val elements: List<PetElement>
        get() = listOfNotNull(element, secondaryElement)

    val favoriteTreat: PetTreatItem
        get() = ConsumableCatalog.byId(favoriteTreatId) ?: PetTreatItem.SunberryTart

    val signatureTrait: PetTrait
        get() = PetTraitCatalog.byKey(signatureTraitKey) ?: PetTraitCatalog.HearthSpark

    fun statsAtLevel(level: Int): PetStats {
        val levelsGained = (level.coerceAtLeast(1) - 1)
        return baseStats + (statGrowthPerLevel * levelsGained)
    }

    override val sprite: SpriteSpec
        get() = SpriteSpec(
            resourceKey = "pet_${spriteStem}_adolescent",
            frameCount = 4,
            frameWidthPx = 32,
            frameHeightPx = 32,
            fps = 6,
        )

    fun spriteForStage(stage: PetStage): SpriteSpec = when (stage) {
        PetStage.EGG -> SpriteSpec(
            resourceKey = "pet_${spriteStem}_egg",
            frameCount = 4,
            frameWidthPx = 32,
            frameHeightPx = 32,
            fps = 4,
        )
        PetStage.ADOLESCENT -> sprite
        PetStage.TEEN -> SpriteSpec(
            resourceKey = "pet_${spriteStem}_teen",
            frameCount = 4,
            frameWidthPx = 32,
            frameHeightPx = 32,
            fps = 6,
        )
        PetStage.ADULT -> SpriteSpec(
            resourceKey = "pet_${spriteStem}_adult",
            frameCount = 4,
            frameWidthPx = 32,
            frameHeightPx = 32,
            fps = 6,
        )
    }
}

object PetSpeciesCatalog {
    // 5 Common Starters (Single Element, +2 total stats/level)
    val EmberNewt = PetSpeciesInfo(
        speciesKey = "ember_newt",
        displayName = "Ember Newt",
        defaultHatchedName = "Cinder",
        element = PetElement.FLAME,
        rarity = PetRarity.COMMON,
        baseStats = PetStats(might = 7, foraging = 4, spirit = 5),
        statGrowthPerLevel = PetStats(might = 1, foraging = 0, spirit = 1),
        favoriteTreatId = PetTreatItem.EmberSpiceBiscuit.id,
        signatureTraitKey = PetTraitCatalog.HearthSpark.key,
        fusionClue = "Common Flame starter hatched from Sanctuary Eggs.",
        description = "A fiery hearth-newt whose embers dispel damp bog mists and bolster combat might.",
    )

    val BramblePup = PetSpeciesInfo(
        speciesKey = "bramble_pup",
        displayName = "Bramble Pup",
        defaultHatchedName = "Bramble",
        element = PetElement.MOSS,
        rarity = PetRarity.COMMON,
        baseStats = PetStats(might = 5, foraging = 7, spirit = 4),
        statGrowthPerLevel = PetStats(might = 0, foraging = 1, spirit = 1),
        favoriteTreatId = PetTreatItem.SunberryTart.id,
        signatureTraitKey = PetTraitCatalog.BriarSnout.key,
        fusionClue = "Common Moss starter hatched from Sanctuary Eggs.",
        description = "A mossy woodland hound with keen foraging instincts for timber and wild berries.",
    )

    val PebbleTortoise = PetSpeciesInfo(
        speciesKey = "pebble_tortoise",
        displayName = "Pebble Tortoise",
        defaultHatchedName = "Pebble",
        element = PetElement.STONE,
        rarity = PetRarity.COMMON,
        baseStats = PetStats(might = 7, foraging = 5, spirit = 4),
        statGrowthPerLevel = PetStats(might = 1, foraging = 1, spirit = 0),
        favoriteTreatId = PetTreatItem.AmberNectarTreat.id,
        signatureTraitKey = PetTraitCatalog.GraniteShell.key,
        fusionClue = "Common Stone starter hatched from Sanctuary Eggs.",
        description = "A sturdy stone-plated tortoise born in deep quarry terraces.",
    )

    val RimeFox = PetSpeciesInfo(
        speciesKey = "rime_fox",
        displayName = "Rime Fox",
        defaultHatchedName = "Rime",
        element = PetElement.FROST,
        rarity = PetRarity.COMMON,
        baseStats = PetStats(might = 4, foraging = 6, spirit = 6),
        statGrowthPerLevel = PetStats(might = 0, foraging = 1, spirit = 1),
        favoriteTreatId = PetTreatItem.FrostmintWafer.id,
        signatureTraitKey = PetTraitCatalog.Snowstrider.key,
        fusionClue = "Common Frost starter hatched from Sanctuary Eggs.",
        description = "A swift snow-tufted fox attuned to high alpine ridges and brisk expedition trails.",
    )

    val WispOwl = PetSpeciesInfo(
        speciesKey = "wisp_owl",
        displayName = "Wisp Owl",
        defaultHatchedName = "Luma",
        element = PetElement.ASTRAL,
        rarity = PetRarity.COMMON,
        baseStats = PetStats(might = 4, foraging = 5, spirit = 7),
        statGrowthPerLevel = PetStats(might = 0, foraging = 1, spirit = 1),
        favoriteTreatId = PetTreatItem.StarlightHoneyDrop.id,
        signatureTraitKey = PetTraitCatalog.StarlightGaze.key,
        fusionClue = "Common Astral starter hatched from Sanctuary Eggs.",
        description = "A luminous star-owl resonating with subterranean geodes and rare finds.",
    )

    // 7 Rare Hybrids (Dual Element Fusions, +3 total stats/level)
    val MagmaDrake = PetSpeciesInfo(
        speciesKey = "magma_drake",
        displayName = "Magma Drake",
        defaultHatchedName = "Pyroclast",
        element = PetElement.FLAME,
        secondaryElement = PetElement.STONE,
        rarity = PetRarity.RARE,
        baseStats = PetStats(might = 10, foraging = 5, spirit = 6),
        statGrowthPerLevel = PetStats(might = 2, foraging = 0, spirit = 1),
        favoriteTreatId = PetTreatItem.EmberSpiceBiscuit.id,
        signatureTraitKey = PetTraitCatalog.MoltenScales.key,
        fusionClue = "Born of Flame and Stone.",
        description = "A molten-scaled drake forged from Flame and Stone Adults.",
    )

    val CinderStag = PetSpeciesInfo(
        speciesKey = "cinder_stag",
        displayName = "Cinder Stag",
        defaultHatchedName = "Kindlehorn",
        element = PetElement.FLAME,
        secondaryElement = PetElement.MOSS,
        rarity = PetRarity.RARE,
        baseStats = PetStats(might = 8, foraging = 8, spirit = 5),
        statGrowthPerLevel = PetStats(might = 1, foraging = 1, spirit = 1),
        favoriteTreatId = PetTreatItem.SunberryTart.id,
        signatureTraitKey = PetTraitCatalog.WildfireAntlers.key,
        fusionClue = "Born of Flame and Moss.",
        description = "A radiant woodland stag whose antlers bloom with warm hearth-embers.",
    )

    val SteamOtter = PetSpeciesInfo(
        speciesKey = "steam_otter",
        displayName = "Steam Otter",
        defaultHatchedName = "Geyser",
        element = PetElement.FLAME,
        secondaryElement = PetElement.FROST,
        rarity = PetRarity.RARE,
        baseStats = PetStats(might = 6, foraging = 7, spirit = 8),
        statGrowthPerLevel = PetStats(might = 1, foraging = 1, spirit = 1),
        favoriteTreatId = PetTreatItem.FrostmintWafer.id,
        signatureTraitKey = PetTraitCatalog.GeyserGlide.key,
        fusionClue = "Born of Flame and Frost.",
        description = "A mist-cloaked river companion born where volcanic heat meets glacial frost.",
    )

    val StarfirePhoenix = PetSpeciesInfo(
        speciesKey = "starfire_phoenix",
        displayName = "Starfire Phoenix",
        defaultHatchedName = "Helios",
        element = PetElement.FLAME,
        secondaryElement = PetElement.ASTRAL,
        rarity = PetRarity.RARE,
        baseStats = PetStats(might = 9, foraging = 5, spirit = 7),
        statGrowthPerLevel = PetStats(might = 2, foraging = 0, spirit = 1),
        favoriteTreatId = PetTreatItem.StarlightHoneyDrop.id,
        signatureTraitKey = PetTraitCatalog.SolarRebirth.key,
        fusionClue = "Born of Flame and Astral.",
        description = "A star-forged firebird blazing with celestial radiance and boss-slaying fury.",
    )

    val GlacierBear = PetSpeciesInfo(
        speciesKey = "glacier_bear",
        displayName = "Glacier Bear",
        defaultHatchedName = "Permafrost",
        element = PetElement.FROST,
        secondaryElement = PetElement.STONE,
        rarity = PetRarity.RARE,
        baseStats = PetStats(might = 9, foraging = 6, spirit = 6),
        statGrowthPerLevel = PetStats(might = 1, foraging = 1, spirit = 1),
        favoriteTreatId = PetTreatItem.AmberNectarTreat.id,
        signatureTraitKey = PetTraitCatalog.PermafrostBastion.key,
        fusionClue = "Born of Frost and Stone.",
        description = "An armored alpine bear clad in eternal crystal ice and granite plates.",
    )

    val ElderwoodTreant = PetSpeciesInfo(
        speciesKey = "elderwood_treant",
        displayName = "Elderwood Treant",
        defaultHatchedName = "Oakheart",
        element = PetElement.MOSS,
        secondaryElement = PetElement.STONE,
        rarity = PetRarity.RARE,
        baseStats = PetStats(might = 7, foraging = 9, spirit = 5),
        statGrowthPerLevel = PetStats(might = 1, foraging = 2, spirit = 0),
        favoriteTreatId = PetTreatItem.SunberryTart.id,
        signatureTraitKey = PetTraitCatalog.AncientCanopy.key,
        fusionClue = "Born of Moss and Stone.",
        description = "An ancient mossy monolith carrying living woodland roots and rich harvests.",
    )

    val MoonlightMoth = PetSpeciesInfo(
        speciesKey = "moonlight_moth",
        displayName = "Moonlight Moth",
        defaultHatchedName = "Glimmerwing",
        element = PetElement.MOSS,
        secondaryElement = PetElement.ASTRAL,
        rarity = PetRarity.RARE,
        baseStats = PetStats(might = 5, foraging = 8, spirit = 8),
        statGrowthPerLevel = PetStats(might = 0, foraging = 2, spirit = 1),
        favoriteTreatId = PetTreatItem.StarlightHoneyDrop.id,
        signatureTraitKey = PetTraitCatalog.LunarPollen.key,
        fusionClue = "Born of Moss and Astral.",
        description = "A starlit forest moth guiding trailblazers toward rare treasures through deep mist.",
    )

    // 2 Mythic Crown Hybrids (Fusing specific Rare pairs, +4 total stats/level)
    val PrismLeviathan = PetSpeciesInfo(
        speciesKey = "prism_leviathan",
        displayName = "Prism Leviathan",
        defaultHatchedName = "Aetherfin",
        element = PetElement.FROST,
        secondaryElement = PetElement.ASTRAL,
        rarity = PetRarity.MYTHIC,
        baseStats = PetStats(might = 8, foraging = 10, spirit = 10),
        statGrowthPerLevel = PetStats(might = 1, foraging = 2, spirit = 1),
        favoriteTreatId = PetTreatItem.StarlightHoneyDrop.id,
        signatureTraitKey = PetTraitCatalog.PrismaticTide.key,
        fusionClue = "Crowned from two Rare wanderers of mist and moonlight.",
        description = "A mythic aurora-scaled serpent forged by uniting a Steam Otter and a Moonlight Moth.",
    )

    val SovereignChimera = PetSpeciesInfo(
        speciesKey = "sovereign_chimera",
        displayName = "Sovereign Chimera",
        defaultHatchedName = "Apexis",
        element = PetElement.FLAME,
        secondaryElement = PetElement.MOSS,
        rarity = PetRarity.MYTHIC,
        baseStats = PetStats(might = 12, foraging = 8, spirit = 8),
        statGrowthPerLevel = PetStats(might = 2, foraging = 1, spirit = 1),
        favoriteTreatId = PetTreatItem.AmberNectarTreat.id,
        signatureTraitKey = PetTraitCatalog.ApexDominion.key,
        fusionClue = "Crowned from two Rare titans of magma and elderwood.",
        description = "A mythic tri-aspect sovereign awakened by uniting a Magma Drake and an Elderwood Treant.",
    )

    val commonSpecies: List<PetSpeciesInfo> = listOf(
        EmberNewt,
        BramblePup,
        PebbleTortoise,
        RimeFox,
        WispOwl,
    )

    val rareSpecies: List<PetSpeciesInfo> = listOf(
        MagmaDrake,
        CinderStag,
        SteamOtter,
        StarfirePhoenix,
        GlacierBear,
        ElderwoodTreant,
        MoonlightMoth,
    )

    val mythicSpecies: List<PetSpeciesInfo> = listOf(
        PrismLeviathan,
        SovereignChimera,
    )

    val baseSpecies: List<PetSpeciesInfo> = commonSpecies

    val hybridSpecies: List<PetSpeciesInfo> = rareSpecies + mythicSpecies

    val allSpecies: List<PetSpeciesInfo> = commonSpecies + rareSpecies + mythicSpecies

    private val adoptionRotation: List<PetSpeciesInfo> = listOf(
        EmberNewt,
        PebbleTortoise,
        RimeFox,
        WispOwl,
        BramblePup,
    )

    private val legacyAliases: Map<String, PetSpeciesInfo> = mapOf(
        "mosskit" to BramblePup,
        "mossfox" to BramblePup,
        "emberpup" to EmberNewt,
        "craglet" to PebbleTortoise,
        "frostling" to RimeFox,
        "starwisp" to WispOwl,
        "emberbloomfox" to CinderStag,
        "steamveilgriffon" to SteamOtter,
        "solarphoenix" to StarfirePhoenix,
        "grovegolem" to ElderwoodTreant,
        "sylvanmoth" to MoonlightMoth,
        "rimestag" to GlacierBear,
        "prismlynx" to PrismLeviathan,
        "auroraowl" to SovereignChimera,
    )

    fun infoFor(species: String): PetSpeciesInfo {
        val normalized = species.trim().lowercase().replace(" ", "").replace("_", "")
        legacyAliases[normalized]?.let { return it }
        return allSpecies.firstOrNull { info ->
            info.speciesKey.replace("_", "") == normalized ||
                info.displayName.lowercase().replace(" ", "") == normalized
        } ?: BramblePup
    }

    fun nextAdoptionSpecies(existingPetsCount: Int): PetSpeciesInfo {
        val index = existingPetsCount.coerceAtLeast(0) % adoptionRotation.size
        return adoptionRotation[index]
    }
}
