package com.aimfirststudios.walkrpg.data.local

import com.aimfirststudios.walkrpg.domain.engine.StepResolver
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.StarterZone
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class KinhearthGameLoopTest {

    @Test
    fun fullPhase1LoopCreateTribeEquipHatchDonateAndReturn() = runTest {
        val backend = InMemorySandboxBackend()
        val resolver = StepResolver(random = Random(99))

        backend.signUpWithEmail("rowan@kinhearth.dev", "secret123")
        val initialSnapshot = backend.loadSnapshot("sandbox-rowan@kinhearth.dev", "Rowan")
        assertNull(initialSnapshot.activeTribe)

        val createdTribe = backend.createTribeWithStarterEgg(initialSnapshot.player, "Oakhaven")
        assertTrue(createdTribe.inviteCode.startsWith("KH-"))

        val afterTribe = backend.loadSnapshot("sandbox-rowan@kinhearth.dev", "Rowan")
        assertEquals(1, afterTribe.tribePets.size)
        val starterEgg = afterTribe.tribePets.single().pet
        assertEquals(PetStage.EGG, starterEgg.stage)
        assertNull(afterTribe.activePartnerPet)

        // Equip starter egg via set_active_partner_pet semantics
        backend.equipPartnerPet(createdTribe.id, starterEgg.id)
        val equippedSnapshot = backend.loadSnapshot("sandbox-rowan@kinhearth.dev", "Rowan")
        assertNotNull(equippedSnapshot.activePartnerPet)

        // Walk 2,500 steps to hatch the egg (2,000) and earn 500 overflow Bond XP + resources
        val walkResult = resolver.resolve(
            stepDelta = 2_500L,
            zone = StarterZone.WHISPERING_WOODS,
            player = equippedSnapshot.player,
            activePartnerPet = equippedSnapshot.activePartnerPet,
        )
        backend.persistStepResolution(
            player = equippedSnapshot.player,
            tribeId = createdTribe.id,
            currentMembershipSteps = 0L,
            currentPersonalInventory = equippedSnapshot.personalInventory,
            currentTribeInventory = equippedSnapshot.tribeInventory,
            result = walkResult,
        )

        val postWalk = backend.loadSnapshot("sandbox-rowan@kinhearth.dev", "Rowan")
        val hatchedPartner = assertNotNull(postWalk.activePartnerPet)
        assertEquals(PetStage.HATCHLING, hatchedPartner.stage)
        assertEquals(500L, hatchedPartner.bondXp)
        assertEquals(2_500L, postWalk.tribeInventory.quantityOf(ItemKey.SCOUTING_POINTS))

        // Donate gathered Oak Wood to the shared Tribe storehouse
        val woodInPack = postWalk.personalInventory.quantityOf(ItemKey.OAK_WOOD)
        assertTrue(woodInPack > 0L)
        backend.donateToTribe(createdTribe.id, ItemKey.OAK_WOOD, 2L)

        val postDonate = backend.loadSnapshot("sandbox-rowan@kinhearth.dev", "Rowan")
        assertEquals(woodInPack - 2L, postDonate.personalInventory.quantityOf(ItemKey.OAK_WOOD))
        assertEquals(2L, postDonate.tribeInventory.quantityOf(ItemKey.OAK_WOOD))

        // Return companion to Sanctuary
        backend.returnPartnerPetToSanctuary(createdTribe.id, hatchedPartner.id)
        val postReturn = backend.loadSnapshot("sandbox-rowan@kinhearth.dev", "Rowan")
        assertNull(postReturn.activePartnerPet)
        assertTrue(postReturn.tribePets.single().isAvailableInSanctuary)
    }
}
