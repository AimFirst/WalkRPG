package com.aimfirststudios.walkrpg.domain.model

import com.kinhearth.domain.catalog.PetElement
import com.kinhearth.domain.catalog.PetRarity
import com.kinhearth.domain.catalog.PetSpeciesCatalog
import com.kinhearth.domain.catalog.PetSpeciesInfo
import com.kinhearth.domain.catalog.PetStats
import com.kinhearth.domain.catalog.PetTrait
import com.kinhearth.domain.catalog.PetTraitCatalog
import com.kinhearth.ui.sprites.HasSprite
import com.kinhearth.ui.sprites.SpriteSpec
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class PetStage(
    val dbKey: String,
    val displayName: String,
    val unlockedTraitSlots: Int,
) {
    @SerialName("egg")
    EGG("egg", "Mystery Egg", 0),

    @SerialName("adolescent")
    ADOLESCENT("adolescent", "Adolescent", 1),

    @SerialName("teen")
    TEEN("teen", "Teen", 2),

    @SerialName("adult")
    ADULT("adult", "Adult", 3);
}

@Serializable
enum class PetCustodyRole {
    @SerialName("active_partner")
    ACTIVE_PARTNER,

    @SerialName("sanctuary")
    SANCTUARY,

    @SerialName("expedition")
    EXPEDITION,

    @SerialName("camp_foraging")
    CAMP_FORAGING,
}

data class Pet(
    val id: String,
    val originTribeId: String,
    val name: String,
    val species: String,
    val stage: PetStage,
    val bondXp: Long,
    val hatchStepsRemaining: Int,
    val level: Int = 1,
    val rarity: PetRarity = PetSpeciesCatalog.infoFor(species).rarity,
    val traits: List<String> = emptyList(),
    val isAscended: Boolean = false,
) : HasSprite {
    val isEgg: Boolean get() = stage == PetStage.EGG

    val speciesInfo: PetSpeciesInfo
        get() = PetSpeciesCatalog.infoFor(species)

    val resolvedRarity: PetRarity
        get() = speciesInfo.rarity

    val element: PetElement
        get() = speciesInfo.element

    val currentStats: PetStats
        get() = speciesInfo.statsAtLevel(level, isAscended = isAscended)

    val unlockedTraits: List<PetTrait>
        get() = PetTraitCatalog.unlockedTraitsFor(this)

    fun isFavoriteTreat(treatId: String): Boolean =
        speciesInfo.favoriteTreatId == treatId

    override val sprite: SpriteSpec
        get() = speciesInfo.spriteForStage(stage)
}

data class PetCustody(
    val petId: String,
    val tribeId: String,
    val custodianPlayerId: String?,
    val role: PetCustodyRole,
)

data class TribePetWithCustody(
    val pet: Pet,
    val custody: PetCustody,
) {
    fun isEquippedBy(playerId: String): Boolean =
        custody.role == PetCustodyRole.ACTIVE_PARTNER && custody.custodianPlayerId == playerId

    fun isCampForagingFor(playerId: String): Boolean =
        custody.role == PetCustodyRole.CAMP_FORAGING && custody.custodianPlayerId == playerId

    val isAvailableInSanctuary: Boolean
        get() = custody.role == PetCustodyRole.SANCTUARY && custody.custodianPlayerId == null

    val isOnExpedition: Boolean
        get() = custody.role == PetCustodyRole.EXPEDITION

    val isCampForaging: Boolean
        get() = custody.role == PetCustodyRole.CAMP_FORAGING
}

data class TribeFusionCodexEntry(
    val tribeId: String,
    val resultSpecies: String,
    val parentASpecies: String,
    val parentBSpecies: String,
    val discoveredByPlayerId: String?,
    val discoveredAtEpochMillis: Long = 0L,
    val ascendedDiscovered: Boolean = false,
)
