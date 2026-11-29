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

typealias PetSpecies = PetSpeciesInfo

data class PetSpeciesInfo(
    val speciesKey: String,
    val displayName: String,
    val defaultHatchedName: String,
    val element: PetElement,
    val description: String,
    val secondaryElement: PetElement? = null,
    val isHybrid: Boolean = false,
    val spriteStem: String = speciesKey.toSpriteSnakeCase(),
) : HasSprite {
    val elements: List<PetElement>
        get() = listOfNotNull(element, secondaryElement)

    override val sprite: SpriteSpec
        get() = SpriteSpec(
            resourceKey = "pet_${spriteStem}_hatchling",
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
        PetStage.HATCHLING -> sprite
        PetStage.JUVENILE -> SpriteSpec(
            resourceKey = "pet_${spriteStem}_juvenile",
            frameCount = 4,
            frameWidthPx = 32,
            frameHeightPx = 32,
            fps = 6,
        )
        PetStage.GUARDIAN -> SpriteSpec(
            resourceKey = "pet_${spriteStem}_guardian",
            frameCount = 4,
            frameWidthPx = 32,
            frameHeightPx = 32,
            fps = 6,
        )
    }
}

private fun String.toSpriteSnakeCase(): String = buildString {
    this@toSpriteSnakeCase.forEachIndexed { index, ch ->
        if (ch.isUpperCase() && index > 0 && this@toSpriteSnakeCase[index - 1] != '_') {
            append('_')
        }
        append(ch.lowercaseChar())
    }
}

object PetSpeciesCatalog {
    val Mosskit = PetSpeciesInfo(
        speciesKey = "Mosskit",
        displayName = "Mosskit",
        defaultHatchedName = "Bramble",
        element = PetElement.MOSS,
        description = "A mossy woodland fox with keen foraging instincts.",
    )

    val Emberpup = PetSpeciesInfo(
        speciesKey = "Emberpup",
        displayName = "Emberpup",
        defaultHatchedName = "Cinder",
        element = PetElement.FLAME,
        description = "A warm hearth-hound whose embers dispel damp bog mists.",
    )

    val Craglet = PetSpeciesInfo(
        speciesKey = "Craglet",
        displayName = "Craglet",
        defaultHatchedName = "Pebble",
        element = PetElement.STONE,
        description = "A sturdy stone-plated badger born in deep quarry terraces.",
    )

    val Frostling = PetSpeciesInfo(
        speciesKey = "Frostling",
        displayName = "Frostling",
        defaultHatchedName = "Rime",
        element = PetElement.FROST,
        description = "A snow-tufted owl-lynx attuned to high alpine ridges.",
    )

    val Starwisp = PetSpeciesInfo(
        speciesKey = "Starwisp",
        displayName = "Starwisp",
        defaultHatchedName = "Luma",
        element = PetElement.ASTRAL,
        description = "A luminous crystal sprite resonating with subterranean geodes.",
    )

    // Dual-element rare hybrid species discovered via Sanctuary Pet Fusion
    val MagmaDrake = PetSpeciesInfo(
        speciesKey = "MagmaDrake",
        displayName = "Magma Drake",
        defaultHatchedName = "Pyroclast",
        element = PetElement.FLAME,
        secondaryElement = PetElement.STONE,
        isHybrid = true,
        spriteStem = "ember_drake",
        description = "A molten-scaled drake forged from Flame and Stone Guardians.",
    )

    val RimeStag = PetSpeciesInfo(
        speciesKey = "RimeStag",
        displayName = "Rime Stag",
        defaultHatchedName = "Borealis",
        element = PetElement.FROST,
        secondaryElement = PetElement.MOSS,
        isHybrid = true,
        description = "A frost-antlered forest guardian woven from Moss and Frost.",
    )

    val EmberbloomFox = PetSpeciesInfo(
        speciesKey = "EmberbloomFox",
        displayName = "Emberbloom Fox",
        defaultHatchedName = "Kindleleaf",
        element = PetElement.FLAME,
        secondaryElement = PetElement.MOSS,
        isHybrid = true,
        description = "A radiant woodland fox whose tail blossoms with warm embers.",
    )

    val SteamveilGriffon = PetSpeciesInfo(
        speciesKey = "SteamveilGriffon",
        displayName = "Steamveil Griffon",
        defaultHatchedName = "Vaporis",
        element = PetElement.FLAME,
        secondaryElement = PetElement.FROST,
        isHybrid = true,
        description = "A mist-winged sky guardian born where fire meets glacial frost.",
    )

    val SolarPhoenix = PetSpeciesInfo(
        speciesKey = "SolarPhoenix",
        displayName = "Solar Phoenix",
        defaultHatchedName = "Helios",
        element = PetElement.FLAME,
        secondaryElement = PetElement.ASTRAL,
        isHybrid = true,
        description = "A star-forged firebird blazing with Astral radiance.",
    )

    val GroveGolem = PetSpeciesInfo(
        speciesKey = "GroveGolem",
        displayName = "Grove Golem",
        defaultHatchedName = "Bouldermoss",
        element = PetElement.MOSS,
        secondaryElement = PetElement.STONE,
        isHybrid = true,
        description = "An ancient mossy monolith carrying living woodland roots.",
    )

    val SylvanMoth = PetSpeciesInfo(
        speciesKey = "SylvanMoth",
        displayName = "Sylvan Moth",
        defaultHatchedName = "Glimmerwing",
        element = PetElement.MOSS,
        secondaryElement = PetElement.ASTRAL,
        isHybrid = true,
        description = "A starlit forest moth guiding trailblazers through deep mist.",
    )

    val GlacierBear = PetSpeciesInfo(
        speciesKey = "GlacierBear",
        displayName = "Glacier Bear",
        defaultHatchedName = "Permafrost",
        element = PetElement.STONE,
        secondaryElement = PetElement.FROST,
        isHybrid = true,
        description = "An armored alpine bear clad in eternal crystal ice.",
    )

    val PrismLynx = PetSpeciesInfo(
        speciesKey = "PrismLynx",
        displayName = "Prism Lynx",
        defaultHatchedName = "Quartz",
        element = PetElement.STONE,
        secondaryElement = PetElement.ASTRAL,
        isHybrid = true,
        description = "A crystalline cavern stalker refracting starlight into shields.",
    )

    val AuroraOwl = PetSpeciesInfo(
        speciesKey = "AuroraOwl",
        displayName = "Aurora Owl",
        defaultHatchedName = "Celestia",
        element = PetElement.FROST,
        secondaryElement = PetElement.ASTRAL,
        isHybrid = true,
        description = "A nocturnal sentinel whose wings shimmer with northern lights.",
    )

    val baseSpecies: List<PetSpeciesInfo> = listOf(
        Mosskit,
        Emberpup,
        Craglet,
        Frostling,
        Starwisp,
    )

    val hybridSpecies: List<PetSpeciesInfo> = listOf(
        MagmaDrake,
        RimeStag,
        EmberbloomFox,
        SteamveilGriffon,
        SolarPhoenix,
        GroveGolem,
        SylvanMoth,
        GlacierBear,
        PrismLynx,
        AuroraOwl,
    )

    val allSpecies: List<PetSpeciesInfo> = baseSpecies + hybridSpecies

    private val adoptionRotation: List<PetSpeciesInfo> = listOf(
        Emberpup,
        Craglet,
        Frostling,
        Starwisp,
        Mosskit,
    )

    fun infoFor(species: String): PetSpeciesInfo {
        val normalized = species.trim().lowercase().replace(" ", "").replace("_", "")
        if (normalized == "mossfox") return Mosskit
        return allSpecies.firstOrNull { info ->
            info.speciesKey.lowercase() == normalized ||
                info.displayName.lowercase().replace(" ", "") == normalized
        } ?: Mosskit
    }

    fun nextAdoptionSpecies(existingPetsCount: Int): PetSpeciesInfo {
        val index = existingPetsCount.coerceAtLeast(0) % adoptionRotation.size
        return adoptionRotation[index]
    }
}
