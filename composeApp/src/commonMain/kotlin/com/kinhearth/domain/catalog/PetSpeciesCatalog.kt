package com.kinhearth.domain.catalog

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

data class PetSpeciesInfo(
    val speciesKey: String,
    val displayName: String,
    val defaultHatchedName: String,
    val element: PetElement,
    val description: String,
)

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

    val allSpecies: List<PetSpeciesInfo> = listOf(
        Mosskit,
        Emberpup,
        Craglet,
        Frostling,
        Starwisp,
    )

    private val adoptionRotation: List<PetSpeciesInfo> = listOf(
        Emberpup,
        Craglet,
        Frostling,
        Starwisp,
        Mosskit,
    )

    fun infoFor(species: String): PetSpeciesInfo = when (species.trim().lowercase()) {
        "mosskit", "moss_fox" -> Mosskit
        "emberpup" -> Emberpup
        "craglet" -> Craglet
        "frostling" -> Frostling
        "starwisp" -> Starwisp
        else -> Mosskit
    }

    fun nextAdoptionSpecies(existingPetsCount: Int): PetSpeciesInfo {
        val index = existingPetsCount.coerceAtLeast(0) % adoptionRotation.size
        return adoptionRotation[index]
    }
}
