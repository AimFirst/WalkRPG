package com.aimfirststudios.walkrpg.data.supabase

import kotlin.random.Random

object InviteCodeGenerator {
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    fun generate(random: Random = Random.Default): String {
        val suffix = buildString(6) {
            repeat(6) {
                append(ALPHABET[random.nextInt(ALPHABET.length)])
            }
        }
        return "KH-$suffix"
    }
}
