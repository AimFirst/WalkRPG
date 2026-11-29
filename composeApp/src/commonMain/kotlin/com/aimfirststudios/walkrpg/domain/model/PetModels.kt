package com.aimfirststudios.walkrpg.domain.model

import com.kinhearth.domain.catalog.PetElement
import com.kinhearth.domain.catalog.PetSpeciesCatalog
import com.kinhearth.domain.catalog.PetSpeciesInfo
import com.kinhearth.ui.sprites.HasSprite
import com.kinhearth.ui.sprites.SpriteSpec
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class PetStage(val displayName: String) {
    @SerialName("egg")
    EGG("Mystery Egg"),

    @SerialName("hatchling")
    HATCHLING("Hatchling"),

    @SerialName("juvenile")
    JUVENILE("Juvenile"),

    @SerialName("guardian")
    GUARDIAN("Guardian"),
}

@Serializable
enum class PetCustodyRole {
    @SerialName("active_partner")
    ACTIVE_PARTNER,

    @SerialName("sanctuary")
    SANCTUARY,

    @SerialName("expedition")
    EXPEDITION,
}

data class Pet(
    val id: String,
    val originTribeId: String,
    val name: String,
    val species: String,
    val stage: PetStage,
    val bondXp: Long,
    val hatchStepsRemaining: Int,
) : HasSprite {
    val isEgg: Boolean get() = stage == PetStage.EGG

    val speciesInfo: PetSpeciesInfo
        get() = PetSpeciesCatalog.infoFor(species)

    val element: PetElement
        get() = speciesInfo.element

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

    val isAvailableInSanctuary: Boolean
        get() = custody.role == PetCustodyRole.SANCTUARY && custody.custodianPlayerId == null

    val isOnExpedition: Boolean
        get() = custody.role == PetCustodyRole.EXPEDITION
}
