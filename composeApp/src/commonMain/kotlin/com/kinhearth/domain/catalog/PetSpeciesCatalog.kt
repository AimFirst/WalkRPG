package com.kinhearth.domain.catalog

import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.kinhearth.ui.sprites.HasSprite
import com.kinhearth.ui.sprites.SpriteSpec
import kotlin.math.roundToInt
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class PetElement(
    val dbKey: String,
    val displayName: String,
    val icon: String,
    val accentColorHex: Long,
) {
    @SerialName("terra")
    TERRA("terra", "Terra", "🌿", 0xFF49AD6FL),

    @SerialName("frost")
    FROST("frost", "Frost", "❄️", 0xFF56CFE1L),

    @SerialName("ember")
    EMBER("ember", "Ember", "🔥", 0xFFFF8A3DL),

    @SerialName("gale")
    GALE("gale", "Gale", "💨", 0xFF64DFDFL),

    @SerialName("astral")
    ASTRAL("astral", "Astral", "✨", 0xFFC59BFFL);

    companion object {
        fun fromDbKey(raw: String): PetElement? = when (raw.trim().lowercase()) {
            "terra", "moss", "stone" -> TERRA
            "frost" -> FROST
            "ember", "flame" -> EMBER
            "gale", "wind" -> GALE
            "astral" -> ASTRAL
            else -> entries.firstOrNull { it.dbKey.equals(raw.trim(), ignoreCase = true) }
        }
    }
}

enum class PetPrimaryStat(val label: String) {
    MIGHT("Might"),
    FORAGING("Foraging"),
    SPIRIT("Spirit"),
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
typealias PetCatalog = PetSpeciesCatalog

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
    val tertiaryElement: PetElement? = null,
    val spriteStem: String = speciesKey,
    val primaryStat: PetPrimaryStat = when {
        baseStats.might >= baseStats.foraging && baseStats.might >= baseStats.spirit -> PetPrimaryStat.MIGHT
        baseStats.foraging >= baseStats.spirit -> PetPrimaryStat.FORAGING
        else -> PetPrimaryStat.SPIRIT
    },
    val ascendedTraitKey: String = PetTraitCatalog.ascendedTraitFor(element, rarity == PetRarity.MYTHIC).key,
) : HasSprite {
    init {
        require(statGrowthPerLevel.total == rarity.totalStatGrowthPerLevel) {
            "$displayName growth total ${statGrowthPerLevel.total} must equal ${rarity.displayName} (${rarity.totalStatGrowthPerLevel})"
        }
    }

    val isHybrid: Boolean
        get() = rarity != PetRarity.COMMON

    val elements: List<PetElement>
        get() = listOfNotNull(element, secondaryElement, tertiaryElement)

    val favoriteTreat: PetTreatItem
        get() = ConsumableCatalog.byId(favoriteTreatId) ?: PetTreatItem.SunberryTart

    val signatureTrait: PetTrait
        get() = PetTraitCatalog.byKey(signatureTraitKey) ?: PetTraitCatalog.HearthSpark

    val ascendedTrait: PetTrait
        get() = PetTraitCatalog.byKey(ascendedTraitKey)
            ?: PetTraitCatalog.ascendedTraitFor(element, rarity == PetRarity.MYTHIC)

    val ascendedVariantKey: String
        get() = "pet_${spriteStem}_ascended"

    fun statsAtLevel(level: Int, isAscended: Boolean = false): PetStats {
        val levelsGained = (level.coerceAtLeast(1) - 1)
        val raw = baseStats + (statGrowthPerLevel * levelsGained)
        if (!isAscended) return raw
        return when (primaryStat) {
            PetPrimaryStat.MIGHT -> raw.copy(might = (raw.might * 1.5).roundToInt())
            PetPrimaryStat.FORAGING -> raw.copy(foraging = (raw.foraging * 1.5).roundToInt())
            PetPrimaryStat.SPIRIT -> raw.copy(spirit = (raw.spirit * 1.5).roundToInt())
        }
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
    const val TOTAL_CODEX_ENTRIES: Int = 60

    // =========================================================================
    // 5 Pure Base Elementals (1 per Element, Common, +2 total stats/level)
    // =========================================================================
    val BramblePup = PetSpeciesInfo(
        speciesKey = "bramble_pup",
        displayName = "Bramble Pup",
        defaultHatchedName = "Bramble",
        element = PetElement.TERRA,
        rarity = PetRarity.COMMON,
        baseStats = PetStats(might = 5, foraging = 7, spirit = 4),
        statGrowthPerLevel = PetStats(might = 0, foraging = 1, spirit = 1),
        favoriteTreatId = PetTreatItem.SunberryTart.id,
        signatureTraitKey = PetTraitCatalog.BriarSnout.key,
        fusionClue = "Pure Terra starter hatched from Sanctuary Eggs.",
        description = "A mossy woodland hound with keen foraging instincts for timber, stone, and wild berries.",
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
        fusionClue = "Pure Frost starter hatched from Sanctuary Eggs.",
        description = "A swift snow-tufted fox attuned to high alpine ridges and brisk expedition trails.",
        primaryStat = PetPrimaryStat.SPIRIT,
    )

    val EmberNewt = PetSpeciesInfo(
        speciesKey = "ember_newt",
        displayName = "Ember Newt",
        defaultHatchedName = "Cinder",
        element = PetElement.EMBER,
        rarity = PetRarity.COMMON,
        baseStats = PetStats(might = 7, foraging = 4, spirit = 5),
        statGrowthPerLevel = PetStats(might = 1, foraging = 0, spirit = 1),
        favoriteTreatId = PetTreatItem.EmberSpiceBiscuit.id,
        signatureTraitKey = PetTraitCatalog.HearthSpark.key,
        fusionClue = "Pure Ember starter hatched from Sanctuary Eggs.",
        description = "A fiery hearth-newt whose embers dispel damp mists and bolster combat might.",
    )

    val ZephyrLynx = PetSpeciesInfo(
        speciesKey = "zephyr_lynx",
        displayName = "Zephyr Lynx",
        defaultHatchedName = "Zephyr",
        element = PetElement.GALE,
        rarity = PetRarity.COMMON,
        baseStats = PetStats(might = 6, foraging = 4, spirit = 6),
        statGrowthPerLevel = PetStats(might = 1, foraging = 0, spirit = 1),
        favoriteTreatId = PetTreatItem.AmberNectarTreat.id,
        signatureTraitKey = PetTraitCatalog.ZephyrPounce.key,
        fusionClue = "Pure Gale starter hatched from Sanctuary Eggs.",
        description = "A nimble wind-tufted lynx riding brisk updrafts across Misty Bog and alpine passes.",
        primaryStat = PetPrimaryStat.SPIRIT,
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
        fusionClue = "Pure Astral starter hatched from Sanctuary Eggs.",
        description = "A luminous star-owl resonating with subterranean geodes and rare finds.",
    )

    // =========================================================================
    // 20 Ordered Dual-Element Hybrids (5 x 4 = 20, Rare, +3 total stats/level)
    // Primary Element + Secondary Element order yields distinct species!
    // =========================================================================

    // --- TERRA Primary (4) ---
    val GlacierBear = PetSpeciesInfo(
        speciesKey = "glacier_bear",
        displayName = "Glacier Bear",
        defaultHatchedName = "Permafrost",
        element = PetElement.TERRA,
        secondaryElement = PetElement.FROST,
        rarity = PetRarity.RARE,
        baseStats = PetStats(might = 9, foraging = 6, spirit = 6),
        statGrowthPerLevel = PetStats(might = 1, foraging = 1, spirit = 1),
        favoriteTreatId = PetTreatItem.AmberNectarTreat.id,
        signatureTraitKey = PetTraitCatalog.PermafrostBastion.key,
        fusionClue = "Primary Terra + Secondary Frost.",
        description = "An armored alpine bear clad in granite plates and eternal crystal ice.",
    )

    val MagmaDrake = PetSpeciesInfo(
        speciesKey = "magma_drake",
        displayName = "Magma Drake",
        defaultHatchedName = "Pyroclast",
        element = PetElement.TERRA,
        secondaryElement = PetElement.EMBER,
        rarity = PetRarity.RARE,
        baseStats = PetStats(might = 10, foraging = 5, spirit = 6),
        statGrowthPerLevel = PetStats(might = 2, foraging = 0, spirit = 1),
        favoriteTreatId = PetTreatItem.EmberSpiceBiscuit.id,
        signatureTraitKey = PetTraitCatalog.MoltenScales.key,
        fusionClue = "Primary Terra + Secondary Ember.",
        description = "A molten-scaled drake whose granite hide glows with subterranean magma.",
    )

    val ElderwoodTreant = PetSpeciesInfo(
        speciesKey = "elderwood_treant",
        displayName = "Elderwood Treant",
        defaultHatchedName = "Oakheart",
        element = PetElement.TERRA,
        secondaryElement = PetElement.GALE,
        rarity = PetRarity.RARE,
        baseStats = PetStats(might = 7, foraging = 9, spirit = 5),
        statGrowthPerLevel = PetStats(might = 1, foraging = 2, spirit = 0),
        favoriteTreatId = PetTreatItem.SunberryTart.id,
        signatureTraitKey = PetTraitCatalog.AncientCanopy.key,
        fusionClue = "Primary Terra + Secondary Gale.",
        description = "An ancient mossy guardian swaying in forest winds with abundant woodland harvests.",
    )

    val MoonlightMoth = PetSpeciesInfo(
        speciesKey = "moonlight_moth",
        displayName = "Moonlight Moth",
        defaultHatchedName = "Glimmerwing",
        element = PetElement.TERRA,
        secondaryElement = PetElement.ASTRAL,
        rarity = PetRarity.RARE,
        baseStats = PetStats(might = 5, foraging = 8, spirit = 8),
        statGrowthPerLevel = PetStats(might = 0, foraging = 2, spirit = 1),
        favoriteTreatId = PetTreatItem.StarlightHoneyDrop.id,
        signatureTraitKey = PetTraitCatalog.LunarPollen.key,
        fusionClue = "Primary Terra + Secondary Astral.",
        description = "A starlit forest moth guiding trailblazers toward rare treasures through deep mist.",
        primaryStat = PetPrimaryStat.FORAGING,
    )

    // --- FROST Primary (4) ---
    val PermafrostStag = PetSpeciesInfo(
        speciesKey = "permafrost_stag",
        displayName = "Permafrost Stag",
        defaultHatchedName = "Rimehorn",
        element = PetElement.FROST,
        secondaryElement = PetElement.TERRA,
        rarity = PetRarity.RARE,
        baseStats = PetStats(might = 7, foraging = 7, spirit = 7),
        statGrowthPerLevel = PetStats(might = 1, foraging = 1, spirit = 1),
        favoriteTreatId = PetTreatItem.FrostmintWafer.id,
        signatureTraitKey = PetTraitCatalog.GlacialAntlers.key,
        fusionClue = "Primary Frost + Secondary Terra.",
        description = "A crowned ice-antlered stag roaming frozen quarry terraces with tireless poise.",
        primaryStat = PetPrimaryStat.SPIRIT,
    )

    val SteamOtter = PetSpeciesInfo(
        speciesKey = "steam_otter",
        displayName = "Steam Otter",
        defaultHatchedName = "Geyser",
        element = PetElement.FROST,
        secondaryElement = PetElement.EMBER,
        rarity = PetRarity.RARE,
        baseStats = PetStats(might = 6, foraging = 7, spirit = 8),
        statGrowthPerLevel = PetStats(might = 1, foraging = 1, spirit = 1),
        favoriteTreatId = PetTreatItem.FrostmintWafer.id,
        signatureTraitKey = PetTraitCatalog.GeyserGlide.key,
        fusionClue = "Primary Frost + Secondary Ember.",
        description = "A mist-cloaked river companion born where glacial frost meets volcanic heat.",
    )

    val BlizzardFalcon = PetSpeciesInfo(
        speciesKey = "blizzard_falcon",
        displayName = "Blizzard Falcon",
        defaultHatchedName = "Squall",
        element = PetElement.FROST,
        secondaryElement = PetElement.GALE,
        rarity = PetRarity.RARE,
        baseStats = PetStats(might = 7, foraging = 5, spirit = 9),
        statGrowthPerLevel = PetStats(might = 1, foraging = 0, spirit = 2),
        favoriteTreatId = PetTreatItem.FrostmintWafer.id,
        signatureTraitKey = PetTraitCatalog.GalewingDive.key,
        fusionClue = "Primary Frost + Secondary Gale.",
        description = "A razor-winged snow falcon carving supersonic trails through winter gales.",
    )

    val AuroraFox = PetSpeciesInfo(
        speciesKey = "aurora_fox",
        displayName = "Aurora Fox",
        defaultHatchedName = "Borealis",
        element = PetElement.FROST,
        secondaryElement = PetElement.ASTRAL,
        rarity = PetRarity.RARE,
        baseStats = PetStats(might = 5, foraging = 8, spirit = 8),
        statGrowthPerLevel = PetStats(might = 0, foraging = 1, spirit = 2),
        favoriteTreatId = PetTreatItem.StarlightHoneyDrop.id,
        signatureTraitKey = PetTraitCatalog.AuroraVeil.key,
        fusionClue = "Primary Frost + Secondary Astral.",
        description = "A ribbon-tailed arctic fox trailing shimmering northern lights across starlit snow.",
        primaryStat = PetPrimaryStat.SPIRIT,
    )

    // --- EMBER Primary (4) ---
    val CinderStag = PetSpeciesInfo(
        speciesKey = "cinder_stag",
        displayName = "Cinder Stag",
        defaultHatchedName = "Kindlehorn",
        element = PetElement.EMBER,
        secondaryElement = PetElement.TERRA,
        rarity = PetRarity.RARE,
        baseStats = PetStats(might = 8, foraging = 8, spirit = 5),
        statGrowthPerLevel = PetStats(might = 1, foraging = 1, spirit = 1),
        favoriteTreatId = PetTreatItem.SunberryTart.id,
        signatureTraitKey = PetTraitCatalog.WildfireAntlers.key,
        fusionClue = "Primary Ember + Secondary Terra.",
        description = "A radiant woodland stag whose antlers bloom with warm hearth-embers.",
        primaryStat = PetPrimaryStat.MIGHT,
    )

    val GeyserSalamander = PetSpeciesInfo(
        speciesKey = "geyser_salamander",
        displayName = "Geyser Salamander",
        defaultHatchedName = "Scalder",
        element = PetElement.EMBER,
        secondaryElement = PetElement.FROST,
        rarity = PetRarity.RARE,
        baseStats = PetStats(might = 9, foraging = 5, spirit = 7),
        statGrowthPerLevel = PetStats(might = 2, foraging = 0, spirit = 1),
        favoriteTreatId = PetTreatItem.EmberSpiceBiscuit.id,
        signatureTraitKey = PetTraitCatalog.SteamVentBurst.key,
        fusionClue = "Primary Ember + Secondary Frost.",
        description = "A pressurized magma-newt channeling superheated vapor jets into fierce strikes.",
    )

    val AshwingGriffin = PetSpeciesInfo(
        speciesKey = "ashwing_griffin",
        displayName = "Ashwing Griffin",
        defaultHatchedName = "Cindergale",
        element = PetElement.EMBER,
        secondaryElement = PetElement.GALE,
        rarity = PetRarity.RARE,
        baseStats = PetStats(might = 10, foraging = 4, spirit = 7),
        statGrowthPerLevel = PetStats(might = 2, foraging = 0, spirit = 1),
        favoriteTreatId = PetTreatItem.CalderaCinderCake.id,
        signatureTraitKey = PetTraitCatalog.CinderPlume.key,
        fusionClue = "Primary Ember + Secondary Gale.",
        description = "A soaring cinder-plumed griffin riding scorching volcanic thermals.",
    )

    val StarfirePhoenix = PetSpeciesInfo(
        speciesKey = "starfire_phoenix",
        displayName = "Starfire Phoenix",
        defaultHatchedName = "Helios",
        element = PetElement.EMBER,
        secondaryElement = PetElement.ASTRAL,
        rarity = PetRarity.RARE,
        baseStats = PetStats(might = 9, foraging = 5, spirit = 7),
        statGrowthPerLevel = PetStats(might = 2, foraging = 0, spirit = 1),
        favoriteTreatId = PetTreatItem.StarlightHoneyDrop.id,
        signatureTraitKey = PetTraitCatalog.SolarRebirth.key,
        fusionClue = "Primary Ember + Secondary Astral.",
        description = "A star-forged firebird blazing with celestial radiance and boss-slaying fury.",
    )

    // --- GALE Primary (4) ---
    val DustdevilBadger = PetSpeciesInfo(
        speciesKey = "dustdevil_badger",
        displayName = "Dustdevil Badger",
        defaultHatchedName = "Gritwind",
        element = PetElement.GALE,
        secondaryElement = PetElement.TERRA,
        rarity = PetRarity.RARE,
        baseStats = PetStats(might = 7, foraging = 9, spirit = 5),
        statGrowthPerLevel = PetStats(might = 1, foraging = 2, spirit = 0),
        favoriteTreatId = PetTreatItem.AmberNectarTreat.id,
        signatureTraitKey = PetTraitCatalog.QuarryBurrow.key,
        fusionClue = "Primary Gale + Secondary Terra.",
        description = "A whirlwind digger unearthing rich iron veins and timber caches at blistering speed.",
    )

    val HailcrestOwl = PetSpeciesInfo(
        speciesKey = "hailcrest_owl",
        displayName = "Hailcrest Owl",
        defaultHatchedName = "Sleetwing",
        element = PetElement.GALE,
        secondaryElement = PetElement.FROST,
        rarity = PetRarity.RARE,
        baseStats = PetStats(might = 5, foraging = 7, spirit = 9),
        statGrowthPerLevel = PetStats(might = 0, foraging = 1, spirit = 2),
        favoriteTreatId = PetTreatItem.FrostmintWafer.id,
        signatureTraitKey = PetTraitCatalog.FrostwindWatch.key,
        fusionClue = "Primary Gale + Secondary Frost.",
        description = "A frost-crested storm owl spotting rare caches through blinding ridge blizzards.",
    )

    val SiroccoJackal = PetSpeciesInfo(
        speciesKey = "sirocco_jackal",
        displayName = "Sirocco Jackal",
        defaultHatchedName = "Mirage",
        element = PetElement.GALE,
        secondaryElement = PetElement.EMBER,
        rarity = PetRarity.RARE,
        baseStats = PetStats(might = 9, foraging = 5, spirit = 7),
        statGrowthPerLevel = PetStats(might = 2, foraging = 0, spirit = 1),
        favoriteTreatId = PetTreatItem.EmberSpiceBiscuit.id,
        signatureTraitKey = PetTraitCatalog.SiroccoFang.key,
        fusionClue = "Primary Gale + Secondary Ember.",
        description = "A desert-wind hound dashing through heat mirages with ember-tipped fangs.",
    )

    val NebulaSwallow = PetSpeciesInfo(
        speciesKey = "nebula_swallow",
        displayName = "Nebula Swallow",
        defaultHatchedName = "Zephyrus",
        element = PetElement.GALE,
        secondaryElement = PetElement.ASTRAL,
        rarity = PetRarity.RARE,
        baseStats = PetStats(might = 5, foraging = 7, spirit = 9),
        statGrowthPerLevel = PetStats(might = 0, foraging = 1, spirit = 2),
        favoriteTreatId = PetTreatItem.StarlightHoneyDrop.id,
        signatureTraitKey = PetTraitCatalog.StarstreamSlip.key,
        fusionClue = "Primary Gale + Secondary Astral.",
        description = "An iridescent sky-swallow weaving tailwinds from shimmering astral currents.",
    )

    // --- ASTRAL Primary (4) ---
    val RunestoneTortoise = PetSpeciesInfo(
        speciesKey = "runestone_tortoise",
        displayName = "Runestone Tortoise",
        defaultHatchedName = "Monolith",
        element = PetElement.ASTRAL,
        secondaryElement = PetElement.TERRA,
        rarity = PetRarity.RARE,
        baseStats = PetStats(might = 7, foraging = 6, spirit = 8),
        statGrowthPerLevel = PetStats(might = 1, foraging = 1, spirit = 1),
        favoriteTreatId = PetTreatItem.AmberNectarTreat.id,
        signatureTraitKey = PetTraitCatalog.GraniteShell.key,
        fusionClue = "Primary Astral + Secondary Terra.",
        description = "A rune-inlaid stone tortoise whose starlit shell shields allies and amplifies ore hauls.",
    )

    val CometLynx = PetSpeciesInfo(
        speciesKey = "comet_lynx",
        displayName = "Comet Lynx",
        defaultHatchedName = "Halley",
        element = PetElement.ASTRAL,
        secondaryElement = PetElement.FROST,
        rarity = PetRarity.RARE,
        baseStats = PetStats(might = 8, foraging = 6, spirit = 7),
        statGrowthPerLevel = PetStats(might = 1, foraging = 1, spirit = 1),
        favoriteTreatId = PetTreatItem.StarlightHoneyDrop.id,
        signatureTraitKey = PetTraitCatalog.CometTail.key,
        fusionClue = "Primary Astral + Secondary Frost.",
        description = "A crystal-maned star lynx streaking across frozen skies like a winter comet.",
    )

    val SolarisWyvern = PetSpeciesInfo(
        speciesKey = "solaris_wyvern",
        displayName = "Solaris Wyvern",
        defaultHatchedName = "Corona",
        element = PetElement.ASTRAL,
        secondaryElement = PetElement.EMBER,
        rarity = PetRarity.RARE,
        baseStats = PetStats(might = 10, foraging = 4, spirit = 7),
        statGrowthPerLevel = PetStats(might = 2, foraging = 0, spirit = 1),
        favoriteTreatId = PetTreatItem.CalderaCinderCake.id,
        signatureTraitKey = PetTraitCatalog.SolarisFlare.key,
        fusionClue = "Primary Astral + Secondary Ember.",
        description = "A celestial sun-wyvern wielding solar plasma against towering Apex Wardens.",
    )

    val VoidstrideCrane = PetSpeciesInfo(
        speciesKey = "voidstride_crane",
        displayName = "Voidstride Crane",
        defaultHatchedName = "Eon",
        element = PetElement.ASTRAL,
        secondaryElement = PetElement.GALE,
        rarity = PetRarity.RARE,
        baseStats = PetStats(might = 6, foraging = 7, spirit = 8),
        statGrowthPerLevel = PetStats(might = 1, foraging = 1, spirit = 1),
        favoriteTreatId = PetTreatItem.AstralAmbrosia.id,
        signatureTraitKey = PetTraitCatalog.VoidstrideGrace.key,
        fusionClue = "Primary Astral + Secondary Gale.",
        description = "A graceful starlight crane stepping effortlessly between wind currents and sanctum rifts.",
    )

    // =========================================================================
    // 5 Tri-Element Apex Mythics (Endgame Fusions, +4 total stats/level)
    // =========================================================================
    val SovereignChimera = PetSpeciesInfo(
        speciesKey = "sovereign_chimera",
        displayName = "Sovereign Chimera",
        defaultHatchedName = "Apexis",
        element = PetElement.TERRA,
        secondaryElement = PetElement.EMBER,
        tertiaryElement = PetElement.GALE,
        rarity = PetRarity.MYTHIC,
        baseStats = PetStats(might = 12, foraging = 8, spirit = 8),
        statGrowthPerLevel = PetStats(might = 2, foraging = 1, spirit = 1),
        favoriteTreatId = PetTreatItem.CalderaCinderCake.id,
        signatureTraitKey = PetTraitCatalog.ApexDominion.key,
        fusionClue = "Tri-Element Mythic: Fuse Magma Drake + Elderwood Treant.",
        description = "A mythic tri-aspect sovereign uniting Terra, Ember, and Gale into relentless battle mastery.",
    )

    val PrismLeviathan = PetSpeciesInfo(
        speciesKey = "prism_leviathan",
        displayName = "Prism Leviathan",
        defaultHatchedName = "Aetherfin",
        element = PetElement.FROST,
        secondaryElement = PetElement.EMBER,
        tertiaryElement = PetElement.ASTRAL,
        rarity = PetRarity.MYTHIC,
        baseStats = PetStats(might = 8, foraging = 10, spirit = 10),
        statGrowthPerLevel = PetStats(might = 1, foraging = 2, spirit = 1),
        favoriteTreatId = PetTreatItem.StarlightHoneyDrop.id,
        signatureTraitKey = PetTraitCatalog.PrismaticTide.key,
        fusionClue = "Tri-Element Mythic: Fuse Steam Otter + Aurora Fox.",
        description = "A mythic aurora-scaled serpent forged from Frost, Ember, and Astral starlight.",
        primaryStat = PetPrimaryStat.FORAGING,
    )

    val TempestColossus = PetSpeciesInfo(
        speciesKey = "tempest_colossus",
        displayName = "Tempest Colossus",
        defaultHatchedName = "Typhoon",
        element = PetElement.GALE,
        secondaryElement = PetElement.TERRA,
        tertiaryElement = PetElement.FROST,
        rarity = PetRarity.MYTHIC,
        baseStats = PetStats(might = 10, foraging = 8, spirit = 10),
        statGrowthPerLevel = PetStats(might = 1, foraging = 1, spirit = 2),
        favoriteTreatId = PetTreatItem.AmberNectarTreat.id,
        signatureTraitKey = PetTraitCatalog.TempestBastion.key,
        fusionClue = "Tri-Element Mythic: Fuse Glacier Bear + Blizzard Falcon.",
        description = "A mythic storm-titan anchoring Gale, Terra, and Frost into an unbreakable bastion.",
        primaryStat = PetPrimaryStat.SPIRIT,
    )

    val EclipseSeraph = PetSpeciesInfo(
        speciesKey = "eclipse_seraph",
        displayName = "Eclipse Seraph",
        defaultHatchedName = "Solstice",
        element = PetElement.ASTRAL,
        secondaryElement = PetElement.GALE,
        tertiaryElement = PetElement.EMBER,
        rarity = PetRarity.MYTHIC,
        baseStats = PetStats(might = 11, foraging = 7, spirit = 10),
        statGrowthPerLevel = PetStats(might = 2, foraging = 0, spirit = 2),
        favoriteTreatId = PetTreatItem.AstralAmbrosia.id,
        signatureTraitKey = PetTraitCatalog.EclipseCorona.key,
        fusionClue = "Tri-Element Mythic: Fuse Ashwing Griffin + Nebula Swallow.",
        description = "A six-winged celestial seraph blazing with Astral, Gale, and Ember radiance.",
    )

    val WorldrootDragon = PetSpeciesInfo(
        speciesKey = "worldroot_dragon",
        displayName = "Worldroot Dragon",
        defaultHatchedName = "Yggdrasil",
        element = PetElement.TERRA,
        secondaryElement = PetElement.FROST,
        tertiaryElement = PetElement.ASTRAL,
        rarity = PetRarity.MYTHIC,
        baseStats = PetStats(might = 9, foraging = 11, spirit = 8),
        statGrowthPerLevel = PetStats(might = 1, foraging = 2, spirit = 1),
        favoriteTreatId = PetTreatItem.AstralAmbrosia.id,
        signatureTraitKey = PetTraitCatalog.WorldrootBloom.key,
        fusionClue = "Tri-Element Mythic: Fuse Permafrost Stag + Moonlight Moth.",
        description = "An ancient starlit forest dragon whose crystalline boughs unite Terra, Frost, and Astral.",
    )

    val commonSpecies: List<PetSpeciesInfo> = listOf(
        BramblePup,
        RimeFox,
        EmberNewt,
        ZephyrLynx,
        WispOwl,
    )

    val rareSpecies: List<PetSpeciesInfo> = listOf(
        GlacierBear,
        MagmaDrake,
        ElderwoodTreant,
        MoonlightMoth,
        PermafrostStag,
        SteamOtter,
        BlizzardFalcon,
        AuroraFox,
        CinderStag,
        GeyserSalamander,
        AshwingGriffin,
        StarfirePhoenix,
        DustdevilBadger,
        HailcrestOwl,
        SiroccoJackal,
        NebulaSwallow,
        RunestoneTortoise,
        CometLynx,
        SolarisWyvern,
        VoidstrideCrane,
    )

    val mythicSpecies: List<PetSpeciesInfo> = listOf(
        SovereignChimera,
        PrismLeviathan,
        TempestColossus,
        EclipseSeraph,
        WorldrootDragon,
    )

    val baseSpecies: List<PetSpeciesInfo> = commonSpecies

    val hybridSpecies: List<PetSpeciesInfo> = rareSpecies + mythicSpecies

    val allSpecies: List<PetSpeciesInfo> = commonSpecies + rareSpecies + mythicSpecies

    private val adoptionRotation: List<PetSpeciesInfo> = listOf(
        EmberNewt,
        BramblePup,
        RimeFox,
        ZephyrLynx,
        WispOwl,
    )

    private val legacyAliases: Map<String, PetSpeciesInfo> = mapOf(
        "mosskit" to BramblePup,
        "mossfox" to BramblePup,
        "emberpup" to EmberNewt,
        "craglet" to BramblePup,
        "pebbletortoise" to BramblePup,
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
