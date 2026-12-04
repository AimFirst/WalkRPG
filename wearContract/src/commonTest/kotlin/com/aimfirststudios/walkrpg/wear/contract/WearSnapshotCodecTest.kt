package com.aimfirststudios.walkrpg.wear.contract

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WearSnapshotCodecTest {

    @Test
    fun roundTripsWearStateSnapshotWithAllFields() {
        val original = WearStateSnapshot(
            todaySteps = 4_250,
            stepGoal = 6_000,
            activeHexName = "Whispering Woods",
            partnerPetName = "Bramble",
            partnerPetSpecies = "Mosskit",
            partnerPetStage = "Juvenile",
            currentStamina = 80,
            maxStamina = 100,
            bountiesReady = 3,
            masteryStars = 2,
            overdriveRemaining = 1_250,
            updatedAtEpochMillis = 1_760_000_000_000L,
        )

        val encoded = WearSnapshotCodec.encode(original)
        val decoded = WearSnapshotCodec.decode(encoded)

        assertEquals(original, decoded)
        assertEquals(3, decoded?.bountiesReady)
        assertTrue(original.hasActiveOverdrive)
        assertEquals(2, original.clampedMasteryStars)
        assertEquals("★★☆", original.masteryStarTrack)
        assertEquals("Whispering Woods ★★☆", original.hexTitleWithStars)
        assertEquals(4_250f / 6_000f, original.stepProgressFraction)
    }

    @Test
    fun clampsMasteryStarsAndDecodesInvalidOrBlankJsonSafelyAsNull() {
        assertNull(WearSnapshotCodec.decode(""))
        assertNull(WearSnapshotCodec.decode("   "))
        assertNull(WearSnapshotCodec.decode("{not-valid-json"))
        assertFalse(WearStateSnapshot(overdriveRemaining = 0).hasActiveOverdrive)

        val overflowStars = WearStateSnapshot(activeHexName = "Mossy Quarry", masteryStars = 9)
        assertEquals(3, overflowStars.clampedMasteryStars)
        assertEquals("★★★", overflowStars.masteryStarTrack)
        assertEquals("Mossy Quarry ★★★", overflowStars.hexTitleWithStars)
    }
}
