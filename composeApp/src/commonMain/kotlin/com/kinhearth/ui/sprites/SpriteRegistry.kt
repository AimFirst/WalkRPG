package com.kinhearth.ui.sprites

import com.kinhearth.generated.resources.Res
import com.kinhearth.generated.resources.pet_ember_drake_hatchling
import com.kinhearth.generated.resources.pet_mosskit_egg
import com.kinhearth.generated.resources.pet_mosskit_hatchling
import com.kinhearth.generated.resources.village_campfire
import org.jetbrains.compose.resources.DrawableResource

/**
 * Central mapping from [SpriteSpec.resourceKey] to generated Compose Multiplatform [DrawableResource]s.
 *
 * Unregistered keys return `null` so [SpriteStripAnimator] and [drawSpriteFrame] gracefully render
 * a clean pixel-styled placeholder badge while artwork is pending.
 */
object SpriteRegistry {
    private val resourcesByKey: Map<String, DrawableResource> = mapOf(
        "pet_ember_drake_hatchling" to Res.drawable.pet_ember_drake_hatchling,
        "pet_mosskit_egg" to Res.drawable.pet_mosskit_egg,
        "pet_mosskit_hatchling" to Res.drawable.pet_mosskit_hatchling,
        "village_campfire" to Res.drawable.village_campfire,
    )

    val registeredKeys: Set<String>
        get() = resourcesByKey.keys

    fun drawableOrNull(resourceKey: String): DrawableResource? =
        resourcesByKey[resourceKey]

    fun hasAsset(resourceKey: String): Boolean =
        resourceKey in resourcesByKey
}
