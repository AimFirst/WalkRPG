package com.aimfirststudios.kinhearth.wear.tile

import com.aimfirststudios.walkrpg.wear.contract.WearStateSnapshot
import java.text.NumberFormat
import java.util.Locale

internal object WearTileFormatter {

    fun formatStepCount(steps: Int, locale: Locale = Locale.US): String {
        val formatted = NumberFormat.getIntegerInstance(locale).format(steps.coerceAtLeast(0))
        return "$formatted steps"
    }

    fun formatStepsAgainstGoal(steps: Int, goal: Int, locale: Locale = Locale.US): String {
        val formatter = NumberFormat.getIntegerInstance(locale)
        val safeSteps = formatter.format(steps.coerceAtLeast(0))
        val safeGoal = formatter.format(goal.coerceAtLeast(1))
        return "$safeSteps / $safeGoal steps"
    }

    fun formatPartnerLine(snapshot: WearStateSnapshot): String =
        "${snapshot.partnerPetName} • ${snapshot.partnerPetStage}"

    fun formatStaminaLine(snapshot: WearStateSnapshot): String =
        "Campfire ${snapshot.campfireStamina} / ${snapshot.maxCampfireStamina}"
}
