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
            partnerPetName = "Bramble",
            partnerPetSpecies = "Mosskit",
            partnerPetStage = "Juvenile",
            currentHexName = "Tier 2 Whispering Woods",
            overdriveRemaining = 1_250,
            todaySyncedSteps = 4_820L,
            updatedAtEpochMillis = 1_760_000_000_000L,
        )

        val encoded = WearSnapshotCodec.encode(original)
        val decoded = WearSnapshotCodec.decode(encoded)

        assertEquals(original, decoded)
        assertTrue(original.hasActiveOverdrive)
    }

    @Test
    fun decodesInvalidOrBlankJsonSafelyAsNull() {
        assertNull(WearSnapshotCodec.decode(""))
        assertNull(WearSnapshotCodec.decode("   "))
        assertNull(WearSnapshotCodec.decode("{not-valid-json"))
        assertFalse(WearStateSnapshot(overdriveRemaining = 0).hasActiveOverdrive)
    }
}
