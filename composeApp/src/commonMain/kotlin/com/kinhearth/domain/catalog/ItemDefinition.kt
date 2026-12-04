package com.kinhearth.domain.catalog

import com.kinhearth.ui.sprites.HasSprite

/**
 * Shared contract for inventory resources, gear, treats, meals, and Arena rewards.
 */
interface ItemDefinition : HasSprite {
    val id: String
    val displayName: String
    val description: String
}
