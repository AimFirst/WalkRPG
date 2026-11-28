package com.aimfirststudios.walkrpg

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
