package com.aimfirststudios.walkrpg.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetCustodyRole
import com.aimfirststudios.walkrpg.domain.model.PetExpedition
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.TribeActivityEvent
import com.aimfirststudios.walkrpg.domain.model.TribeBuildingsMap
import com.aimfirststudios.walkrpg.domain.model.TribeMemberProfile
import com.aimfirststudios.walkrpg.domain.model.TribePetWithCustody
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.catalog.BuildingCatalog
import com.kinhearth.domain.catalog.BuildingType
import com.kinhearth.domain.catalog.PetElement
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

enum class VillageTimeOfDay(val label: String) {
    DAY("Day"),
    SUNSET("Sunset"),
    NIGHT("Night"),
    ;

    companion object {
        fun fromHour(hour: Int): VillageTimeOfDay {
            val h = ((hour % 24) + 24) % 24
            return when (h) {
                in 7..16 -> DAY
                in 5..6, in 17..19 -> SUNSET
                else -> NIGHT
            }
        }
    }
}

@OptIn(ExperimentalTime::class)
fun resolveLocalTimeOfDay(): VillageTimeOfDay {
    val hour = runCatching {
        Clock.System.now()
            .toLocalDateTime(TimeZone.currentSystemDefault())
            .hour
    }.getOrDefault(12)
    return VillageTimeOfDay.fromHour(hour)
}

enum class BuildingVisualTier(val label: String) {
    OUTPOST("Outpost"),
    GUILDHALL("Guildhall"),
    CITADEL("Citadel"),
}

fun buildingVisualTier(level: Int): BuildingVisualTier = when {
    level <= 2 -> BuildingVisualTier.OUTPOST
    level <= 4 -> BuildingVisualTier.GUILDHALL
    else -> BuildingVisualTier.CITADEL
}

fun isBuildingUpgradeReady(
    type: BuildingType,
    tribeBuildings: TribeBuildingsMap,
    tribeInventory: InventoryMap,
): Boolean {
    val currentLevel = tribeBuildings.levelOf(type)
    if (currentLevel >= BuildingCatalog.MAX_LEVEL) return false
    val cost = BuildingCatalog.upgradeCost(type, currentLevel)
    return tribeInventory.canAfford(cost.costsByItem)
}

sealed interface VillageHitTarget {
    data class Building(val type: BuildingType) : VillageHitTarget
    data class Homestead(val memberId: String) : VillageHitTarget
    data class SanctuaryPet(val pet: Pet) : VillageHitTarget
    data object Campfire : VillageHitTarget
}

data class HomesteadMemberMarker(
    val member: TribeMemberProfile,
    val isCurrentPlayer: Boolean,
    val statusLabel: String,
    val badgeColor: Color,
)

fun resolveMemberMarkerStatus(
    member: TribeMemberProfile,
    isCurrentPlayer: Boolean,
    activeAdventureHex: ExploredHex?,
    exploredHexes: List<ExploredHex>,
    activeExpeditions: List<PetExpedition>,
    tribePets: List<TribePetWithCustody>,
    tribeActivityFeed: List<TribeActivityEvent>,
): HomesteadMemberMarker {
    if (isCurrentPlayer) {
        val label = if (activeAdventureHex != null && !activeAdventureHex.isCitadel) {
            activeAdventureHex.biome.shortVillageTag()
        } else {
            "Camp"
        }
        val color = activeAdventureHex?.biome?.markerColor() ?: KinhearthPalette.HearthAmber
        return HomesteadMemberMarker(
            member = member,
            isCurrentPlayer = true,
            statusLabel = label,
            badgeColor = color,
        )
    }

    val expedition = activeExpeditions.firstOrNull {
        it.dispatchedByPlayerId == member.playerId && !it.claimed
    }
    if (expedition != null) {
        val hex = exploredHexes.firstOrNull { it.coordinate == expedition.targetCoordinate }
        val label = hex?.biome?.shortVillageTag() ?: "Expedition"
        val color = hex?.biome?.markerColor() ?: KinhearthPalette.MossGreen
        return HomesteadMemberMarker(
            member = member,
            isCurrentPlayer = false,
            statusLabel = label,
            badgeColor = color,
        )
    }

    val partner = tribePets.firstOrNull { it.isEquippedBy(member.playerId) }
    if (partner != null) {
        return HomesteadMemberMarker(
            member = member,
            isCurrentPlayer = false,
            statusLabel = partner.pet.name.take(8),
            badgeColor = partner.pet.element.badgeColor(),
        )
    }

    val recentEvent = tribeActivityFeed.firstOrNull { it.actorPlayerId == member.playerId }
    if (recentEvent != null) {
        val tag = when (recentEvent.eventType) {
            "hex_unlocked" -> "Scouting"
            "building_upgraded" -> "Building"
            "boss_defeated", "boss_damage" -> "Raiding"
            "craft_claimed" -> "Forging"
            "pet_hatched", "expedition_claimed" -> "Taming"
            else -> "Active"
        }
        return HomesteadMemberMarker(
            member = member,
            isCurrentPlayer = false,
            statusLabel = tag,
            badgeColor = KinhearthPalette.QuarrySlate,
        )
    }

    return HomesteadMemberMarker(
        member = member,
        isCurrentPlayer = false,
        statusLabel = "At Hearth",
        badgeColor = KinhearthPalette.MutedSage,
    )
}

private fun HexBiome.shortVillageTag(): String = when (this) {
    HexBiome.CITADEL -> "Camp"
    HexBiome.WHISPERING_WOODS -> "Woods"
    HexBiome.MOSSY_QUARRY -> "Quarry"
    HexBiome.MISTY_BOG -> "Bog"
    HexBiome.CRYSTAL_CAVERN -> "Cavern"
    HexBiome.FROSTPEAK_RIDGE -> "Ridge"
}

private fun HexBiome.markerColor(): Color = when (this) {
    HexBiome.CITADEL -> KinhearthPalette.HearthAmber
    HexBiome.WHISPERING_WOODS -> KinhearthPalette.MossGreen
    HexBiome.MOSSY_QUARRY -> KinhearthPalette.QuarrySlate
    HexBiome.MISTY_BOG -> Color(0xFF7FD19E)
    HexBiome.CRYSTAL_CAVERN -> Color(0xFFC59BFF)
    HexBiome.FROSTPEAK_RIDGE -> Color(0xFF8BE0FF)
}

data class VillageSceneLayout(
    val width: Float,
    val height: Float,
    val unit: Float,
    val campfireCenter: Offset,
    val buildingPlots: Map<BuildingType, Offset>,
    val homesteadPlots: List<Pair<TribeMemberProfile, Offset>>,
) {
    val petHitRadius: Float get() = 26f * unit
    val buildingHitRadius: Float get() = 42f * unit
    val homesteadHitRadius: Float get() = 36f * unit
    val campfireHitRadius: Float get() = 28f * unit

    companion object {
        fun compute(
            width: Float,
            height: Float,
            currentPlayerId: String,
            tribeMembers: List<TribeMemberProfile>,
        ): VillageSceneLayout {
            val safeW = width.coerceAtLeast(1f)
            val safeH = height.coerceAtLeast(1f)
            val unit = min(safeW / 440f, safeH / 390f).coerceIn(0.65f, 2.2f)

            val orderedMembers = tribeMembers.sortedWith(
                compareByDescending<TribeMemberProfile> { it.playerId == currentPlayerId }
                    .thenByDescending { it.homestead.cabinTier }
                    .thenBy { it.displayName }
            )

            val ridgeY = 0.21f * safeH
            val homesteadPlots = when (orderedMembers.size) {
                0 -> emptyList()
                1 -> listOf(orderedMembers.first() to Offset(0.50f * safeW, ridgeY))
                else -> {
                    val lastIdx = orderedMembers.size - 1
                    orderedMembers.mapIndexed { index, member ->
                        val nx = 0.16f + (0.68f * index.toFloat() / lastIdx.toFloat())
                        member to Offset(nx * safeW, ridgeY)
                    }
                }
            }

            val buildingPlots = mapOf(
                BuildingType.STOREHOUSE to Offset(0.50f * safeW, 0.40f * safeH),
                BuildingType.WATCHTOWER to Offset(0.18f * safeW, 0.45f * safeH),
                BuildingType.BLACKSMITH to Offset(0.82f * safeW, 0.46f * safeH),
                BuildingType.PET_SANCTUARY to Offset(0.22f * safeW, 0.76f * safeH),
                BuildingType.ALCHEMY_LAB to Offset(0.79f * safeW, 0.76f * safeH),
            )

            return VillageSceneLayout(
                width = safeW,
                height = safeH,
                unit = unit,
                campfireCenter = Offset(0.50f * safeW, 0.57f * safeH),
                buildingPlots = buildingPlots,
                homesteadPlots = homesteadPlots,
            )
        }
    }
}

fun computeWanderingPetPosition(
    pet: Pet,
    index: Int,
    totalCount: Int,
    elapsedSeconds: Float,
    width: Float,
    height: Float,
    campfireCenter: Offset,
): Offset {
    if (pet.isEgg) {
        val nx = (0.32f + (index % 3) * 0.04f).coerceIn(0.26f, 0.44f)
        val ny = (0.75f + (index / 3) * 0.03f).coerceIn(0.70f, 0.84f)
        val wobble = sin(elapsedSeconds * 2.6f + index * 1.4f) * 2.2f
        return Offset(nx * width + wobble, ny * height)
    }

    val seedBits = abs(pet.id.hashCode()) + index * 97
    val phase = ((seedBits % 628) / 100f) + index * (2f * PI.toFloat() / totalCount.coerceAtLeast(1))
    val freqX = 0.24f + (seedBits % 5) * 0.045f
    val freqY = 0.31f + ((seedBits / 7) % 5) * 0.042f

    val centerNx = 0.36f + ((seedBits % 100) / 100f) * 0.28f
    val centerNy = 0.58f + (((seedBits / 13) % 100) / 100f) * 0.16f
    val ampNx = 0.12f + ((seedBits / 17) % 5) * 0.02f
    val ampNy = 0.08f + ((seedBits / 23) % 5) * 0.015f

    val rawNx = (centerNx + sin(elapsedSeconds * freqX + phase) * ampNx).coerceIn(0.28f, 0.72f)
    val rawNy = (centerNy + sin(elapsedSeconds * freqY + phase * 1.3f) * ampNy).coerceIn(0.49f, 0.84f)

    var px = rawNx * width
    var py = rawNy * height

    // Gently repel wandering pets outside a safe clearance around the central campfire
    val dx = px - campfireCenter.x
    val dy = py - campfireCenter.y
    val dist = hypot(dx, dy)
    val minClearance = min(width, height) * 0.115f
    if (dist < minClearance) {
        val safeAngle = if (dist > 0.001f) null else (phase)
        val ux = if (safeAngle != null) cos(safeAngle) else dx / dist
        val uy = if (safeAngle != null) sin(safeAngle) else dy / dist
        px = (campfireCenter.x + ux * minClearance).coerceIn(0.28f * width, 0.72f * width)
        py = (campfireCenter.y + uy * minClearance).coerceIn(0.49f * height, 0.84f * height)
    }

    return Offset(px, py)
}

fun hitTestVillage(
    tapOffset: Offset,
    layout: VillageSceneLayout,
    petPositions: List<Pair<Pet, Offset>>,
): VillageHitTarget? {
    // 1. Wandering Sanctuary pets first (compact moving targets)
    val hitPet = petPositions
        .map { (pet, pos) -> pet to hypot(tapOffset.x - pos.x, tapOffset.y - pos.y) }
        .filter { (_, dist) -> dist <= layout.petHitRadius }
        .minByOrNull { (_, dist) -> dist }
    if (hitPet != null) {
        return VillageHitTarget.SanctuaryPet(hitPet.first)
    }

    // 2. Five building plots
    val hitBuilding = layout.buildingPlots.entries
        .map { (type, pos) -> type to hypot(tapOffset.x - pos.x, tapOffset.y - pos.y) }
        .filter { (_, dist) -> dist <= layout.buildingHitRadius }
        .minByOrNull { (_, dist) -> dist }
    if (hitBuilding != null) {
        return VillageHitTarget.Building(hitBuilding.first)
    }

    // 3. North ridge homestead cabins
    val hitHomestead = layout.homesteadPlots
        .map { (member, pos) -> member to hypot(tapOffset.x - pos.x, tapOffset.y - pos.y) }
        .filter { (_, dist) -> dist <= layout.homesteadHitRadius }
        .minByOrNull { (_, dist) -> dist }
    if (hitHomestead != null) {
        return VillageHitTarget.Homestead(hitHomestead.first.playerId)
    }

    // 4. Central campfire
    val campfireDist = hypot(tapOffset.x - layout.campfireCenter.x, tapOffset.y - layout.campfireCenter.y)
    if (campfireDist <= layout.campfireHitRadius) {
        return VillageHitTarget.Campfire
    }

    return null
}

@Composable
fun TribeVillageCanvas(
    currentPlayerId: String,
    tribeBuildings: TribeBuildingsMap,
    tribeInventory: InventoryMap,
    tribeMembers: List<TribeMemberProfile>,
    tribePets: List<TribePetWithCustody>,
    exploredHexes: List<ExploredHex>,
    activeAdventureHex: ExploredHex?,
    activeExpeditions: List<PetExpedition>,
    tribeActivityFeed: List<TribeActivityEvent>,
    selectedBuilding: BuildingType?,
    selectedMemberId: String?,
    timeOfDayOverride: VillageTimeOfDay? = null,
    onSelectBuilding: (BuildingType) -> Unit,
    onSelectHomestead: (TribeMemberProfile) -> Unit,
    onTapEmptyGround: () -> Unit,
    onTapCampfire: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val timeOfDay = timeOfDayOverride ?: remember { resolveLocalTimeOfDay() }
    val textMeasurer = rememberTextMeasurer()

    val infiniteTransition = rememberInfiniteTransition(label = "villageAmbient")
    val ambientPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ambientPhase",
    )

    var elapsedSeconds by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    elapsedSeconds += dt
                }
                lastNanos = frameNanos
            }
        }
    }

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val petReactions = remember { mutableStateMapOf<String, Float>() }

    val sanctuaryPets = remember(tribePets) {
        tribePets
            .filter { it.custody.role == PetCustodyRole.SANCTUARY }
            .map { it.pet }
    }

    val memberMarkers = remember(
        tribeMembers,
        currentPlayerId,
        activeAdventureHex,
        exploredHexes,
        activeExpeditions,
        tribePets,
        tribeActivityFeed,
    ) {
        tribeMembers.associate { member ->
            member.playerId to resolveMemberMarkerStatus(
                member = member,
                isCurrentPlayer = member.playerId == currentPlayerId,
                activeAdventureHex = activeAdventureHex,
                exploredHexes = exploredHexes,
                activeExpeditions = activeExpeditions,
                tribePets = tribePets,
                tribeActivityFeed = tribeActivityFeed,
            )
        }
    }

    val layout = remember(canvasSize, currentPlayerId, tribeMembers) {
        VillageSceneLayout.compute(
            width = canvasSize.width.toFloat(),
            height = canvasSize.height.toFloat(),
            currentPlayerId = currentPlayerId,
            tribeMembers = tribeMembers,
        )
    }

    val petPositions = remember(sanctuaryPets, elapsedSeconds, layout) {
        sanctuaryPets.mapIndexed { idx, pet ->
            pet to computeWanderingPetPosition(
                pet = pet,
                index = idx,
                totalCount = sanctuaryPets.size,
                elapsedSeconds = elapsedSeconds,
                width = layout.width,
                height = layout.height,
                campfireCenter = layout.campfireCenter,
            )
        }
    }

    val latestLayout by rememberUpdatedState(layout)
    val latestPetPositions by rememberUpdatedState(petPositions)
    val latestMembers by rememberUpdatedState(tribeMembers)
    val latestElapsed by rememberUpdatedState(elapsedSeconds)
    val latestOnSelectBuilding by rememberUpdatedState(onSelectBuilding)
    val latestOnSelectHomestead by rememberUpdatedState(onSelectHomestead)
    val latestOnTapEmpty by rememberUpdatedState(onTapEmptyGround)
    val latestOnTapCampfire by rememberUpdatedState(onTapCampfire)

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { canvasSize = it }
            .pointerInput(Unit) {
                detectTapGestures { tapOffset ->
                    when (val hit = hitTestVillage(tapOffset, latestLayout, latestPetPositions)) {
                        is VillageHitTarget.SanctuaryPet -> {
                            petReactions[hit.pet.id] = latestElapsed
                        }

                        is VillageHitTarget.Building -> {
                            latestOnSelectBuilding(hit.type)
                        }

                        is VillageHitTarget.Homestead -> {
                            latestMembers.firstOrNull { it.playerId == hit.memberId }?.let { member ->
                                latestOnSelectHomestead(member)
                            }
                        }

                        VillageHitTarget.Campfire -> {
                            latestOnTapCampfire()
                        }

                        null -> {
                            latestOnTapEmpty()
                        }
                    }
                }
            },
    ) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas
        val activeLayout = VillageSceneLayout.compute(
            width = size.width,
            height = size.height,
            currentPlayerId = currentPlayerId,
            tribeMembers = tribeMembers,
        )
        val u = activeLayout.unit

        // 1. Sky & Horizon Backdrop
        drawSkyAndHorizon(
            timeOfDay = timeOfDay,
            ambientPhase = ambientPhase,
            unit = u,
        )

        // 2. Ridgeline, Clearing Ground, Meadow & Glade Pond
        drawClearingTerrain(
            timeOfDay = timeOfDay,
            ambientPhase = ambientPhase,
            unit = u,
        )

        // 3. Winding Dirt Paths & Stepping Stones
        drawWindingPaths(
            layout = activeLayout,
            unit = u,
        )

        // 4. North Ridge Homestead Row
        drawNorthRidgeHomesteads(
            layout = activeLayout,
            memberMarkers = memberMarkers,
            selectedMemberId = selectedMemberId,
            timeOfDay = timeOfDay,
            ambientPhase = ambientPhase,
            elapsedSeconds = elapsedSeconds,
            textMeasurer = textMeasurer,
        )

        // 5. Back Perimeter Trees
        drawBackPerimeterTrees(
            timeOfDay = timeOfDay,
            ambientPhase = ambientPhase,
            unit = u,
        )

        // 6. Five Village Buildings (sorted back-to-front by Y)
        val sortedBuildings = activeLayout.buildingPlots.entries.sortedBy { it.value.y }
        sortedBuildings.forEach { (buildingType, center) ->
            val level = tribeBuildings.levelOf(buildingType)
            val visualTier = buildingVisualTier(level)
            val upgradeReady = isBuildingUpgradeReady(buildingType, tribeBuildings, tribeInventory)
            drawVillageBuildingPlot(
                type = buildingType,
                center = center,
                level = level,
                visualTier = visualTier,
                isSelected = selectedBuilding == buildingType,
                isUpgradeReady = upgradeReady,
                timeOfDay = timeOfDay,
                ambientPhase = ambientPhase,
                elapsedSeconds = elapsedSeconds,
                unit = u,
                textMeasurer = textMeasurer,
            )
        }

        // 7. Central Glowing Campfire Plaza
        drawCampfirePlaza(
            center = activeLayout.campfireCenter,
            timeOfDay = timeOfDay,
            ambientPhase = ambientPhase,
            elapsedSeconds = elapsedSeconds,
            unit = u,
        )

        // 8. Path Lantern Posts
        drawClearingLanterns(
            layout = activeLayout,
            timeOfDay = timeOfDay,
            ambientPhase = ambientPhase,
            unit = u,
        )

        // 9. Wandering Sanctuary Pets (sorted back-to-front by Y)
        val livePets = sanctuaryPets.mapIndexed { idx, pet ->
            val pos = computeWanderingPetPosition(
                pet = pet,
                index = idx,
                totalCount = sanctuaryPets.size,
                elapsedSeconds = elapsedSeconds,
                width = size.width,
                height = size.height,
                campfireCenter = activeLayout.campfireCenter,
            )
            val prevPos = computeWanderingPetPosition(
                pet = pet,
                index = idx,
                totalCount = sanctuaryPets.size,
                elapsedSeconds = (elapsedSeconds - 0.1f).coerceAtLeast(0f),
                width = size.width,
                height = size.height,
                campfireCenter = activeLayout.campfireCenter,
            )
            Triple(pet, pos, pos.x >= prevPos.x)
        }.sortedBy { it.second.y }

        livePets.forEach { (pet, pos, facingRight) ->
            val reactionStart = petReactions[pet.id]
            val reactionAge = if (reactionStart != null) elapsedSeconds - reactionStart else 99f
            drawWanderingSanctuaryPet(
                pet = pet,
                center = pos,
                facingRight = facingRight,
                reactionAge = reactionAge,
                ambientPhase = ambientPhase,
                elapsedSeconds = elapsedSeconds,
                unit = u,
                textMeasurer = textMeasurer,
            )
        }

        // 10. Foreground Perimeter Trees & Atmospheric Tint / Fireflies
        drawForegroundTreesAndAtmosphere(
            timeOfDay = timeOfDay,
            ambientPhase = ambientPhase,
            elapsedSeconds = elapsedSeconds,
            unit = u,
        )
    }
}

private fun DrawScope.drawSkyAndHorizon(
    timeOfDay: VillageTimeOfDay,
    ambientPhase: Float,
    unit: Float,
) {
    val horizonY = size.height * 0.23f
    val skyColors = when (timeOfDay) {
        VillageTimeOfDay.DAY -> listOf(
            Color(0xFF3E7FA8),
            Color(0xFF6BB2CE),
            Color(0xFF9ED4C2),
        )
        VillageTimeOfDay.SUNSET -> listOf(
            Color(0xFF3B2854),
            Color(0xFF9B4F62),
            Color(0xFFE8945A),
        )
        VillageTimeOfDay.NIGHT -> listOf(
            Color(0xFF0A1224),
            Color(0xFF13223B),
            Color(0xFF1C3042),
        )
    }

    drawRect(
        brush = Brush.verticalGradient(
            colors = skyColors,
            startY = 0f,
            endY = horizonY,
        ),
        topLeft = Offset.Zero,
        size = Size(size.width, horizonY + 12f * unit),
    )

    when (timeOfDay) {
        VillageTimeOfDay.DAY -> {
            val sunPos = Offset(size.width * 0.84f, size.height * 0.08f)
            drawCircle(
                color = Color(0xFFFFE58F).copy(alpha = 0.25f),
                radius = 28f * unit,
                center = sunPos,
            )
            drawCircle(
                color = Color(0xFFFFF2B2),
                radius = 14f * unit,
                center = sunPos,
            )
        }
        VillageTimeOfDay.SUNSET -> {
            val sunPos = Offset(size.width * 0.78f, horizonY - 12f * unit)
            drawCircle(
                color = Color(0xFFFF9E5E).copy(alpha = 0.35f),
                radius = 34f * unit,
                center = sunPos,
            )
            drawCircle(
                color = Color(0xFFFFD07B),
                radius = 16f * unit,
                center = sunPos,
            )
        }
        VillageTimeOfDay.NIGHT -> {
            // Twinkling stars & crescent moon
            for (i in 0 until 16) {
                val sx = size.width * ((i * 37 % 92 + 4) / 100f)
                val sy = size.height * ((i * 19 % 14 + 2) / 100f)
                val twinkle = 0.35f + 0.6f * ((sin(ambientPhase * 1.4f + i * 0.9f) + 1f) * 0.5f)
                drawCircle(
                    color = Color(0xFFFFF3C4).copy(alpha = twinkle),
                    radius = (if (i % 4 == 0) 2.2f else 1.4f) * unit,
                    center = Offset(sx, sy),
                )
            }
            val moonPos = Offset(size.width * 0.85f, size.height * 0.075f)
            drawCircle(
                color = Color(0xFFFFF2C6).copy(alpha = 0.16f),
                radius = 24f * unit,
                center = moonPos,
            )
            drawCircle(
                color = Color(0xFFFFF4D2),
                radius = 11f * unit,
                center = moonPos,
            )
            drawCircle(
                color = Color(0xFF101D34),
                radius = 9.5f * unit,
                center = Offset(moonPos.x + 4.5f * unit, moonPos.y - 2.5f * unit),
            )
        }
    }

    // Distant mountain/pine ridge silhouette
    val ridgeBaseY = size.height * 0.19f
    val mountainColor = when (timeOfDay) {
        VillageTimeOfDay.DAY -> Color(0xFF285245)
        VillageTimeOfDay.SUNSET -> Color(0xFF33304A)
        VillageTimeOfDay.NIGHT -> Color(0xFF11212B)
    }
    val ridgePath = Path().apply {
        moveTo(0f, ridgeBaseY + 20f * unit)
        lineTo(0f, ridgeBaseY)
        lineTo(size.width * 0.14f, ridgeBaseY - 18f * unit)
        lineTo(size.width * 0.30f, ridgeBaseY - 4f * unit)
        lineTo(size.width * 0.48f, ridgeBaseY - 22f * unit)
        lineTo(size.width * 0.67f, ridgeBaseY - 6f * unit)
        lineTo(size.width * 0.86f, ridgeBaseY - 20f * unit)
        lineTo(size.width, ridgeBaseY - 5f * unit)
        lineTo(size.width, ridgeBaseY + 20f * unit)
        close()
    }
    drawPath(ridgePath, color = mountainColor)
}

private fun DrawScope.drawClearingTerrain(
    timeOfDay: VillageTimeOfDay,
    ambientPhase: Float,
    unit: Float,
) {
    val groundTopY = size.height * 0.18f
    val meadowColors = when (timeOfDay) {
        VillageTimeOfDay.DAY -> listOf(Color(0xFF2F6444), Color(0xFF234E36), Color(0xFF1A3C29))
        VillageTimeOfDay.SUNSET -> listOf(Color(0xFF2C503B), Color(0xFF213D2E), Color(0xFF172D23))
        VillageTimeOfDay.NIGHT -> listOf(Color(0xFF163127), Color(0xFF11261E), Color(0xFF0C1C16))
    }

    drawRect(
        brush = Brush.verticalGradient(
            colors = meadowColors,
            startY = groundTopY,
            endY = size.height,
        ),
        topLeft = Offset(0f, groundTopY),
        size = Size(size.width, size.height - groundTopY),
    )

    // North ridge terrace lip behind homesteads
    val terraceColor = when (timeOfDay) {
        VillageTimeOfDay.DAY -> Color(0xFF3A7350)
        VillageTimeOfDay.SUNSET -> Color(0xFF365C44)
        VillageTimeOfDay.NIGHT -> Color(0xFF1C3B2F)
    }
    drawOval(
        color = terraceColor,
        topLeft = Offset(size.width * 0.04f, size.height * 0.15f),
        size = Size(size.width * 0.92f, size.height * 0.16f),
    )
    drawLine(
        color = Color.Black.copy(alpha = 0.22f),
        start = Offset(size.width * 0.05f, size.height * 0.285f),
        end = Offset(size.width * 0.95f, size.height * 0.285f),
        strokeWidth = 3f * unit,
    )

    // Cozy grassy central glade highlight
    val clearingGlow = when (timeOfDay) {
        VillageTimeOfDay.DAY -> Color(0xFF3B7850).copy(alpha = 0.45f)
        VillageTimeOfDay.SUNSET -> Color(0xFF3C5F42).copy(alpha = 0.40f)
        VillageTimeOfDay.NIGHT -> Color(0xFF1B3A2C).copy(alpha = 0.45f)
    }
    drawOval(
        color = clearingGlow,
        topLeft = Offset(size.width * 0.13f, size.height * 0.34f),
        size = Size(size.width * 0.74f, size.height * 0.56f),
    )

    // Shimmering glade pond near lower center-left
    val pondCenter = Offset(size.width * 0.37f, size.height * 0.87f)
    drawOval(
        color = Color(0xFF28574A),
        topLeft = Offset(pondCenter.x - 38f * unit, pondCenter.y - 14f * unit),
        size = Size(76f * unit, 28f * unit),
    )
    drawOval(
        color = when (timeOfDay) {
            VillageTimeOfDay.DAY -> Color(0xFF53A8BA)
            VillageTimeOfDay.SUNSET -> Color(0xFF7B7FA6)
            VillageTimeOfDay.NIGHT -> Color(0xFF295670)
        },
        topLeft = Offset(pondCenter.x - 32f * unit, pondCenter.y - 10f * unit),
        size = Size(64f * unit, 20f * unit),
    )
    val rippleOffset = sin(ambientPhase * 1.5f) * 3f * unit
    drawLine(
        color = Color.White.copy(alpha = 0.35f),
        start = Offset(pondCenter.x - 14f * unit + rippleOffset, pondCenter.y - 2f * unit),
        end = Offset(pondCenter.x + 8f * unit + rippleOffset, pondCenter.y - 2f * unit),
        strokeWidth = 1.6f * unit,
        cap = StrokeCap.Round,
    )

    // Subtle meadow wildflowers & grass tufts
    val tuftColor = when (timeOfDay) {
        VillageTimeOfDay.DAY -> Color(0xFF4F9365)
        VillageTimeOfDay.SUNSET -> Color(0xFF477553)
        VillageTimeOfDay.NIGHT -> Color(0xFF224637)
    }
    val flowerSpots = listOf(
        0.29f to 0.36f,
        0.68f to 0.37f,
        0.34f to 0.67f,
        0.64f to 0.65f,
        0.48f to 0.82f,
        0.58f to 0.86f,
    )
    flowerSpots.forEachIndexed { idx, (fx, fy) ->
        val p = Offset(fx * size.width, fy * size.height)
        drawCircle(tuftColor, radius = 3.5f * unit, center = p)
        val petalColor = if (idx % 2 == 0) KinhearthPalette.HearthAmber else KinhearthPalette.SunberryCoral
        drawCircle(
            color = petalColor.copy(alpha = if (timeOfDay == VillageTimeOfDay.NIGHT) 0.45f else 0.8f),
            radius = 1.8f * unit,
            center = Offset(p.x + 2f * unit, p.y - 2f * unit),
        )
    }
}

private fun DrawScope.drawWindingPaths(
    layout: VillageSceneLayout,
    unit: Float,
) {
    val campfire = layout.campfireCenter
    val borderDirt = Color(0xFF4E3924)
    val innerDirt = Color(0xFF7A5A3A)

    fun drawCurvedPath(from: Offset, to: Offset, bendX: Float, bendY: Float, widthScale: Float = 1f) {
        val mid = Offset((from.x + to.x) * 0.5f + bendX, (from.y + to.y) * 0.5f + bendY)
        val path = Path().apply {
            moveTo(from.x, from.y)
            quadraticTo(mid.x, mid.y, to.x, to.y)
        }
        drawPath(
            path = path,
            color = borderDirt,
            style = Stroke(width = 16f * unit * widthScale, cap = StrokeCap.Round),
        )
        drawPath(
            path = path,
            color = innerDirt,
            style = Stroke(width = 11f * unit * widthScale, cap = StrokeCap.Round),
        )
    }

    // Central plaza dirt circle
    drawOval(
        color = borderDirt,
        topLeft = Offset(campfire.x - 48f * unit, campfire.y - 28f * unit),
        size = Size(96f * unit, 56f * unit),
    )
    drawOval(
        color = innerDirt,
        topLeft = Offset(campfire.x - 42f * unit, campfire.y - 24f * unit),
        size = Size(84f * unit, 48f * unit),
    )

    // Connect campfire to all 5 building plots
    layout.buildingPlots.forEach { (type, target) ->
        val bendX = when (type) {
            BuildingType.WATCHTOWER -> -16f * unit
            BuildingType.BLACKSMITH -> 16f * unit
            BuildingType.PET_SANCTUARY -> -12f * unit
            BuildingType.ALCHEMY_LAB -> 12f * unit
            BuildingType.STOREHOUSE -> 8f * unit
        }
        val bendY = when (type) {
            BuildingType.STOREHOUSE -> 0f
            BuildingType.WATCHTOWER, BuildingType.BLACKSMITH -> 14f * unit
            else -> -12f * unit
        }
        drawCurvedPath(campfire, target, bendX, bendY)
    }

    // North ridge promenade connecting Storehouse up to Homestead Row
    val storehouse = layout.buildingPlots[BuildingType.STOREHOUSE] ?: Offset(size.width * 0.5f, size.height * 0.4f)
    val ridgeCenter = Offset(size.width * 0.50f, size.height * 0.255f)
    drawCurvedPath(storehouse, ridgeCenter, -10f * unit, 0f, widthScale = 0.85f)

    if (layout.homesteadPlots.size >= 2) {
        val leftX = layout.homesteadPlots.first().second.x
        val rightX = layout.homesteadPlots.last().second.x
        drawLine(
            color = borderDirt,
            start = Offset(leftX, ridgeCenter.y),
            end = Offset(rightX, ridgeCenter.y),
            strokeWidth = 11f * unit,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = innerDirt,
            start = Offset(leftX, ridgeCenter.y),
            end = Offset(rightX, ridgeCenter.y),
            strokeWidth = 7f * unit,
            cap = StrokeCap.Round,
        )
    }

    // Stepping stones near campfire
    for (i in 0 until 5) {
        val angle = i * 1.25f + 0.3f
        val sx = campfire.x + cos(angle) * 32f * unit
        val sy = campfire.y + sin(angle) * 19f * unit
        drawOval(
            color = Color(0xFF939DA3).copy(alpha = 0.72f),
            topLeft = Offset(sx - 4f * unit, sy - 2.5f * unit),
            size = Size(8f * unit, 5f * unit),
        )
    }
}

private fun DrawScope.drawNorthRidgeHomesteads(
    layout: VillageSceneLayout,
    memberMarkers: Map<String, HomesteadMemberMarker>,
    selectedMemberId: String?,
    timeOfDay: VillageTimeOfDay,
    ambientPhase: Float,
    elapsedSeconds: Float,
    textMeasurer: TextMeasurer,
) {
    val u = layout.unit
    val narrowSpacing = layout.homesteadPlots.size >= 4
    val scale = if (narrowSpacing) 0.82f * u else 0.96f * u

    layout.homesteadPlots.forEachIndexed { idx, (member, center) ->
        val isOwn = memberMarkers[member.playerId]?.isCurrentPlayer == true
        val isSelected = selectedMemberId == member.playerId
        val tier = member.homestead.cabinTier.coerceIn(1, 5)

        // Selection ring / plot pad
        drawOval(
            color = Color.Black.copy(alpha = 0.25f),
            topLeft = Offset(center.x - 28f * scale, center.y + 8f * scale),
            size = Size(56f * scale, 16f * scale),
        )
        if (isSelected) {
            drawOval(
                color = KinhearthPalette.HearthAmber,
                topLeft = Offset(center.x - 32f * scale, center.y + 4f * scale),
                size = Size(64f * scale, 22f * scale),
                style = Stroke(width = 2.5f * u),
            )
        }

        // Draw cabin architecture reflecting tier
        drawMiniHomesteadCabin(
            center = center,
            tier = tier,
            isOwn = isOwn,
            timeOfDay = timeOfDay,
            ambientPhase = ambientPhase,
            elapsedSeconds = elapsedSeconds,
            scale = scale,
        )

        // Render placed trophies as tiny shining medallions along cabin front
        val trophies = member.homestead.placedTrophies.take(6)
        if (trophies.isNotEmpty()) {
            val spacing = 8.5f * scale
            val startX = center.x - ((trophies.size - 1) * spacing) * 0.5f
            trophies.forEachIndexed { tIdx, trophyKey ->
                val tx = startX + tIdx * spacing
                val ty = center.y + 15f * scale
                val badgeColor = when (trophyKey) {
                    "world_boss_slayer_banner" -> KinhearthPalette.SunberryCoral
                    "master_forager_wreath" -> KinhearthPalette.MossGreen
                    "guardian_hatcher_statue" -> KinhearthPalette.QuarrySlate
                    "frontier_trailblazer_compass" -> KinhearthPalette.HearthAmber
                    "master_artisan_anvil" -> Color(0xFFD0A9F5)
                    else -> Color(0xFFFFD166)
                }
                drawCircle(Color(0xFF2B1C10), radius = 3.6f * scale, center = Offset(tx, ty))
                drawCircle(badgeColor, radius = 2.5f * scale, center = Offset(tx, ty))
            }
        }

        // Tiny character marker indicating active hex or status
        val marker = memberMarkers[member.playerId]
        val avatarPos = Offset(center.x + 25f * scale, center.y + 6f * scale)
        val avatarBob = sin(ambientPhase * 1.5f + idx) * 1.4f * scale
        drawCircle(
            color = Color.Black.copy(alpha = 0.28f),
            radius = 5.5f * scale,
            center = Offset(avatarPos.x, avatarPos.y + 5f * scale),
        )
        val cloakColor = marker?.badgeColor ?: KinhearthPalette.MossGreen
        // Cloak body
        val cloakPath = Path().apply {
            moveTo(avatarPos.x, avatarPos.y - 4f * scale + avatarBob)
            lineTo(avatarPos.x - 5.5f * scale, avatarPos.y + 5f * scale + avatarBob)
            lineTo(avatarPos.x + 5.5f * scale, avatarPos.y + 5f * scale + avatarBob)
            close()
        }
        drawPath(cloakPath, color = cloakColor)
        // Head
        drawCircle(
            color = KinhearthPalette.Parchment,
            radius = 3.6f * scale,
            center = Offset(avatarPos.x, avatarPos.y - 6.5f * scale + avatarBob),
        )

        // Member nameplate & status pill
        val nameLabel = if (isOwn) "${member.displayName.take(9)} (You)" else member.displayName.take(10)
        drawCompactPillLabel(
            text = nameLabel,
            centerX = center.x,
            topY = center.y + 20f * scale,
            textColor = if (isOwn) KinhearthPalette.HearthAmber else KinhearthPalette.Parchment,
            bgColor = Color(0xCC13221A),
            borderColor = if (isOwn) KinhearthPalette.HearthAmber.copy(alpha = 0.7f) else null,
            fontSizeSp = (9.5f * u).coerceIn(8f, 12f),
            unit = u,
            textMeasurer = textMeasurer,
        )

        if (marker != null) {
            drawCompactPillLabel(
                text = marker.statusLabel,
                centerX = avatarPos.x + 2f * scale,
                topY = avatarPos.y - 22f * scale,
                textColor = Color(0xFF0A140F),
                bgColor = marker.badgeColor.copy(alpha = 0.92f),
                borderColor = null,
                fontSizeSp = (7.5f * u).coerceIn(7f, 10f),
                unit = u,
                textMeasurer = textMeasurer,
            )
        }
    }
}

private fun DrawScope.drawMiniHomesteadCabin(
    center: Offset,
    tier: Int,
    isOwn: Boolean,
    timeOfDay: VillageTimeOfDay,
    ambientPhase: Float,
    elapsedSeconds: Float,
    scale: Float,
) {
    val windowAlpha = when (timeOfDay) {
        VillageTimeOfDay.DAY -> 0.55f
        VillageTimeOfDay.SUNSET -> 0.85f
        VillageTimeOfDay.NIGHT -> 0.95f
    }

    if (tier == 1) {
        // Cozy canvas tent
        val tentPath = Path().apply {
            moveTo(center.x, center.y - 24f * scale)
            lineTo(center.x - 20f * scale, center.y + 10f * scale)
            lineTo(center.x + 20f * scale, center.y + 10f * scale)
            close()
        }
        drawPath(tentPath, color = Color(0xFFC98B4B))
        val flapPath = Path().apply {
            moveTo(center.x, center.y - 8f * scale)
            lineTo(center.x - 7f * scale, center.y + 10f * scale)
            lineTo(center.x + 7f * scale, center.y + 10f * scale)
            close()
        }
        drawPath(flapPath, color = Color(0xFF3A2414))
        // Warm tent lantern
        drawCircle(
            color = KinhearthPalette.HearthAmber.copy(alpha = windowAlpha),
            radius = 3f * scale,
            center = Offset(center.x - 11f * scale, center.y + 7f * scale),
        )
        return
    }

    val width = (34f + (tier - 2) * 5f) * scale
    val height = (19f + (tier - 2) * 2.5f) * scale
    val left = center.x - width * 0.5f
    val top = center.y + 10f * scale - height

    // Stone chimney + rising smoke for Tier 3+
    if (tier >= 3) {
        val chimX = center.x + width * 0.24f
        drawRoundRect(
            color = Color(0xFF7B8E9B),
            topLeft = Offset(chimX, top - 16f * scale),
            size = Size(7f * scale, 15f * scale),
            cornerRadius = CornerRadius(1.5f * scale, 1.5f * scale),
        )
        drawRisingSmokePuffs(
            origin = Offset(chimX + 3.5f * scale, top - 18f * scale),
            elapsedSeconds = elapsedSeconds,
            smokeColor = Color(0xFFDCE7EE),
            scale = scale * 0.65f,
            puffCount = 3,
        )
    }

    // Walls
    val wallColor = when {
        tier >= 5 -> Color(0xFF75607A)
        tier >= 4 -> Color(0xFF6B4C32)
        else -> Color(0xFF7E5736)
    }
    drawRoundRect(
        color = wallColor,
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(3f * scale, 3f * scale),
    )

    // Roof
    val roofColor = when {
        tier >= 5 -> Color(0xFF56398A)
        tier >= 4 -> Color(0xFF2D6A4F)
        else -> Color(0xFF9C4B32)
    }
    val roofPath = Path().apply {
        moveTo(center.x, top - 18f * scale)
        lineTo(left - 5f * scale, top + 2f * scale)
        lineTo(left + width + 5f * scale, top + 2f * scale)
        close()
    }
    drawPath(roofPath, color = roofColor)

    if (tier >= 5) {
        // Astral star peak & gold trim
        drawSparkle(
            center = Offset(center.x, top - 20f * scale),
            radius = 5f * scale,
            color = Color(0xFFFFE57F),
        )
    } else if (tier >= 4 || isOwn) {
        // Tiny fluttering pennant banner
        val wave = sin(ambientPhase * 2f) * 2f * scale
        drawLine(
            color = Color(0xFFD7CCC8),
            start = Offset(center.x, top - 18f * scale),
            end = Offset(center.x, top - 27f * scale),
            strokeWidth = 1.6f * scale,
        )
        val bannerPath = Path().apply {
            moveTo(center.x, top - 27f * scale)
            lineTo(center.x + 9f * scale, top - 24f * scale + wave * 0.4f)
            lineTo(center.x, top - 21f * scale)
            close()
        }
        drawPath(bannerPath, color = if (isOwn) KinhearthPalette.HearthAmber else KinhearthPalette.MossGreen)
    }

    // Door & glowing hearth windows
    drawRoundRect(
        color = Color(0xFF3A2312),
        topLeft = Offset(center.x - 4f * scale, center.y + 10f * scale - 11f * scale),
        size = Size(8f * scale, 11f * scale),
        cornerRadius = CornerRadius(2f * scale, 2f * scale),
    )

    val flicker = 0.85f + 0.15f * sin(ambientPhase * 2f)
    val glowColor = KinhearthPalette.HearthAmber.copy(alpha = (windowAlpha * flicker).coerceIn(0f, 1f))
    drawRoundRect(
        color = glowColor,
        topLeft = Offset(left + 5f * scale, top + 5f * scale),
        size = Size(6.5f * scale, 6.5f * scale),
        cornerRadius = CornerRadius(1.5f * scale, 1.5f * scale),
    )
    if (tier >= 3) {
        drawRoundRect(
            color = glowColor,
            topLeft = Offset(left + width - 11.5f * scale, top + 5f * scale),
            size = Size(6.5f * scale, 6.5f * scale),
            cornerRadius = CornerRadius(1.5f * scale, 1.5f * scale),
        )
    }
}

private fun DrawScope.drawBackPerimeterTrees(
    timeOfDay: VillageTimeOfDay,
    ambientPhase: Float,
    unit: Float,
) {
    val sway = sin(ambientPhase) * 1.8f * unit
    val backTrees = listOf(
        Triple(0.06f, 0.30f, 0.92f),
        Triple(0.11f, 0.35f, 0.85f),
        Triple(0.94f, 0.31f, 0.92f),
        Triple(0.89f, 0.36f, 0.85f),
        Triple(0.05f, 0.56f, 1.00f),
        Triple(0.95f, 0.57f, 1.00f),
    )
    backTrees.forEachIndexed { idx, (nx, ny, s) ->
        drawPineTree(
            base = Offset(nx * size.width, ny * size.height),
            scale = s * unit,
            sway = if (idx % 2 == 0) sway else -sway * 0.7f,
            timeOfDay = timeOfDay,
        )
    }
}

private fun DrawScope.drawForegroundTreesAndAtmosphere(
    timeOfDay: VillageTimeOfDay,
    ambientPhase: Float,
    elapsedSeconds: Float,
    unit: Float,
) {
    val sway = sin(ambientPhase + 0.8f) * 2.0f * unit
    val frontTrees = listOf(
        Triple(0.06f, 0.89f, 1.15f),
        Triple(0.13f, 0.94f, 1.02f),
        Triple(0.94f, 0.89f, 1.15f),
        Triple(0.87f, 0.95f, 1.02f),
    )
    frontTrees.forEachIndexed { idx, (nx, ny, s) ->
        if (idx % 2 == 0) {
            drawPineTree(
                base = Offset(nx * size.width, ny * size.height),
                scale = s * unit,
                sway = sway,
                timeOfDay = timeOfDay,
            )
        } else {
            drawOakTree(
                base = Offset(nx * size.width, ny * size.height),
                scale = s * unit,
                sway = -sway * 0.6f,
                timeOfDay = timeOfDay,
            )
        }
    }

    // Subtle time-of-day atmospheric glaze & fireflies at night/sunset
    when (timeOfDay) {
        VillageTimeOfDay.DAY -> {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFF1C4).copy(alpha = 0.05f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.75f, size.height * 0.15f),
                    radius = size.maxDimension * 0.75f,
                ),
                size = size,
            )
        }
        VillageTimeOfDay.SUNSET -> {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFFF8C42).copy(alpha = 0.11f),
                        Color(0xFF4A2545).copy(alpha = 0.12f),
                    ),
                ),
                size = size,
            )
        }
        VillageTimeOfDay.NIGHT -> {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFF050A18).copy(alpha = 0.34f),
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.55f),
                    radius = size.maxDimension * 0.62f,
                ),
                size = size,
            )
            // Drifting evening fireflies
            for (i in 0 until 10) {
                val fx = size.width * (0.14f + (i * 0.078f)) + cos(elapsedSeconds * 0.7f + i * 1.7f) * 14f * unit
                val fy = size.height * (0.36f + ((i * 23) % 50) / 100f) + sin(elapsedSeconds * 0.9f + i * 1.1f) * 10f * unit
                val pulse = 0.25f + 0.75f * ((sin(ambientPhase * 2f + i * 1.3f) + 1f) * 0.5f)
                drawCircle(
                    color = Color(0xFFFFE680).copy(alpha = pulse * 0.28f),
                    radius = 6f * unit,
                    center = Offset(fx, fy),
                )
                drawCircle(
                    color = Color(0xFFFFF3A8).copy(alpha = pulse),
                    radius = 1.9f * unit,
                    center = Offset(fx, fy),
                )
            }
        }
    }
}

private fun DrawScope.drawPineTree(
    base: Offset,
    scale: Float,
    sway: Float,
    timeOfDay: VillageTimeOfDay,
) {
    drawOval(
        color = Color.Black.copy(alpha = 0.24f),
        topLeft = Offset(base.x - 16f * scale, base.y - 4f * scale),
        size = Size(32f * scale, 10f * scale),
    )
    drawRoundRect(
        color = Color(0xFF4E3422),
        topLeft = Offset(base.x - 3.5f * scale, base.y - 12f * scale),
        size = Size(7f * scale, 14f * scale),
        cornerRadius = CornerRadius(2f * scale, 2f * scale),
    )

    val (darkFoliage, midFoliage, tipFoliage) = when (timeOfDay) {
        VillageTimeOfDay.DAY -> Triple(Color(0xFF1A4731), Color(0xFF235E40), Color(0xFF337852))
        VillageTimeOfDay.SUNSET -> Triple(Color(0xFF1A3C2F), Color(0xFF254E3E), Color(0xFF36684E))
        VillageTimeOfDay.NIGHT -> Triple(Color(0xFF0E261E), Color(0xFF143429), Color(0xFF1E483A))
    }

    val tiers = listOf(
        Triple(-8f, 20f, darkFoliage),
        Triple(-18f, 16f, midFoliage),
        Triple(-28f, 12f, tipFoliage),
    )
    tiers.forEachIndexed { idx, (yOff, halfW, color) ->
        val path = Path().apply {
            moveTo(base.x + sway * (idx + 1) * 0.35f, base.y + (yOff - 16f) * scale)
            lineTo(base.x - halfW * scale, base.y + yOff * scale)
            lineTo(base.x + halfW * scale, base.y + yOff * scale)
            close()
        }
        drawPath(path, color = color)
    }
}

private fun DrawScope.drawOakTree(
    base: Offset,
    scale: Float,
    sway: Float,
    timeOfDay: VillageTimeOfDay,
) {
    drawOval(
        color = Color.Black.copy(alpha = 0.24f),
        topLeft = Offset(base.x - 16f * scale, base.y - 4f * scale),
        size = Size(32f * scale, 10f * scale),
    )
    drawRoundRect(
        color = Color(0xFF563925),
        topLeft = Offset(base.x - 4f * scale, base.y - 16f * scale),
        size = Size(8f * scale, 18f * scale),
        cornerRadius = CornerRadius(2f * scale, 2f * scale),
    )
    val leafDark = when (timeOfDay) {
        VillageTimeOfDay.DAY -> Color(0xFF245B3A)
        VillageTimeOfDay.SUNSET -> Color(0xFF264D35)
        VillageTimeOfDay.NIGHT -> Color(0xFF123022)
    }
    val leafLight = when (timeOfDay) {
        VillageTimeOfDay.DAY -> Color(0xFF397C4E)
        VillageTimeOfDay.SUNSET -> Color(0xFF3B6644)
        VillageTimeOfDay.NIGHT -> Color(0xFF1B4431)
    }
    drawCircle(leafDark, radius = 16f * scale, center = Offset(base.x + sway * 0.5f, base.y - 24f * scale))
    drawCircle(leafDark, radius = 13f * scale, center = Offset(base.x - 10f * scale + sway * 0.4f, base.y - 20f * scale))
    drawCircle(leafLight, radius = 12f * scale, center = Offset(base.x + 8f * scale + sway * 0.6f, base.y - 22f * scale))
}

private fun DrawScope.drawVillageBuildingPlot(
    type: BuildingType,
    center: Offset,
    level: Int,
    visualTier: BuildingVisualTier,
    isSelected: Boolean,
    isUpgradeReady: Boolean,
    timeOfDay: VillageTimeOfDay,
    ambientPhase: Float,
    elapsedSeconds: Float,
    unit: Float,
    textMeasurer: TextMeasurer,
) {
    // Plot shadow & selection ring
    drawOval(
        color = Color.Black.copy(alpha = 0.28f),
        topLeft = Offset(center.x - 36f * unit, center.y + 8f * unit),
        size = Size(72f * unit, 22f * unit),
    )
    if (isSelected) {
        val ringPulse = 1f + sin(ambientPhase * 2f) * 0.04f
        drawOval(
            color = KinhearthPalette.HearthAmber.copy(alpha = 0.22f),
            topLeft = Offset(center.x - 42f * unit * ringPulse, center.y + 4f * unit),
            size = Size(84f * unit * ringPulse, 28f * unit * ringPulse),
        )
        drawOval(
            color = KinhearthPalette.HearthAmber,
            topLeft = Offset(center.x - 42f * unit * ringPulse, center.y + 4f * unit),
            size = Size(84f * unit * ringPulse, 28f * unit * ringPulse),
            style = Stroke(width = 2.6f * unit),
        )
    }

    val roofTopY: Float = when (type) {
        BuildingType.BLACKSMITH -> drawBlacksmithBuilding(center, visualTier, timeOfDay, ambientPhase, elapsedSeconds, unit)
        BuildingType.ALCHEMY_LAB -> drawAlchemyLabBuilding(center, visualTier, timeOfDay, ambientPhase, elapsedSeconds, unit)
        BuildingType.PET_SANCTUARY -> drawSanctuaryBuilding(center, visualTier, timeOfDay, ambientPhase, unit)
        BuildingType.WATCHTOWER -> drawWatchtowerBuilding(center, visualTier, timeOfDay, ambientPhase, unit)
        BuildingType.STOREHOUSE -> drawStorehouseBuilding(center, visualTier, timeOfDay, ambientPhase, unit)
    }

    if (isUpgradeReady) {
        drawUpgradeReadyBadge(
            center = Offset(center.x, roofTopY - 14f * unit),
            ambientPhase = ambientPhase,
            unit = unit,
        )
    }

    drawCompactPillLabel(
        text = "${type.shortVillageName()} Lv.$level",
        centerX = center.x,
        topY = center.y + 24f * unit,
        textColor = if (isSelected) KinhearthPalette.HearthAmber else KinhearthPalette.Parchment,
        bgColor = Color(0xD8111F18),
        borderColor = if (isSelected) KinhearthPalette.HearthAmber else Color(0xFF335241),
        fontSizeSp = (9.5f * uOrDefault(unit)).coerceIn(8f, 12f),
        unit = unit,
        textMeasurer = textMeasurer,
    )
}

private fun uOrDefault(unit: Float): Float = unit

private fun BuildingType.shortVillageName(): String = when (this) {
    BuildingType.BLACKSMITH -> "Blacksmith"
    BuildingType.ALCHEMY_LAB -> "Alchemy"
    BuildingType.PET_SANCTUARY -> "Sanctuary"
    BuildingType.WATCHTOWER -> "Watchtower"
    BuildingType.STOREHOUSE -> "Storehouse"
}

private fun windowGlowAlpha(timeOfDay: VillageTimeOfDay, ambientPhase: Float): Float {
    val base = when (timeOfDay) {
        VillageTimeOfDay.DAY -> 0.55f
        VillageTimeOfDay.SUNSET -> 0.85f
        VillageTimeOfDay.NIGHT -> 0.96f
    }
    return (base * (0.88f + 0.12f * sin(ambientPhase * 2f))).coerceIn(0f, 1f)
}

private fun DrawScope.drawBlacksmithBuilding(
    center: Offset,
    tier: BuildingVisualTier,
    timeOfDay: VillageTimeOfDay,
    ambientPhase: Float,
    elapsedSeconds: Float,
    unit: Float,
): Float {
    val w = when (tier) {
        BuildingVisualTier.OUTPOST -> 52f * unit
        BuildingVisualTier.GUILDHALL -> 58f * unit
        BuildingVisualTier.CITADEL -> 66f * unit
    }
    val h = when (tier) {
        BuildingVisualTier.OUTPOST -> 28f * unit
        BuildingVisualTier.GUILDHALL -> 33f * unit
        BuildingVisualTier.CITADEL -> 38f * unit
    }
    val baseY = center.y + 16f * unit
    val top = baseY - h
    val left = center.x - w * 0.5f

    // Forge chimney + rising smoke
    val chimX = center.x + w * 0.20f
    drawRoundRect(
        color = if (tier == BuildingVisualTier.OUTPOST) Color(0xFF6B7780) else Color(0xFF535E68),
        topLeft = Offset(chimX, top - 22f * unit),
        size = Size(10f * unit, 22f * unit),
        cornerRadius = CornerRadius(2f * unit, 2f * unit),
    )
    drawRisingSmokePuffs(
        origin = Offset(chimX + 5f * unit, top - 24f * unit),
        elapsedSeconds = elapsedSeconds,
        smokeColor = Color(0xFFD0D8DE),
        scale = unit * 0.85f,
        puffCount = 4,
    )

    // Walls
    val wallColor = when (tier) {
        BuildingVisualTier.OUTPOST -> Color(0xFF7D5434)
        BuildingVisualTier.GUILDHALL -> Color(0xFF616B73)
        BuildingVisualTier.CITADEL -> Color(0xFF434C56)
    }
    drawRoundRect(
        color = wallColor,
        topLeft = Offset(left, top),
        size = Size(w, h),
        cornerRadius = CornerRadius(4f * unit, 4f * unit),
    )
    if (tier != BuildingVisualTier.OUTPOST) {
        // Timber / stone crossbeam
        drawRect(
            color = Color(0xFF362417),
            topLeft = Offset(left, top + h * 0.45f),
            size = Size(w, 3.5f * unit),
        )
    }

    // Roof
    val roofPeakY = top - when (tier) {
        BuildingVisualTier.OUTPOST -> 18f * unit
        BuildingVisualTier.GUILDHALL -> 23f * unit
        BuildingVisualTier.CITADEL -> 28f * unit
    }
    val roofColor = when (tier) {
        BuildingVisualTier.OUTPOST -> Color(0xFFA86438)
        BuildingVisualTier.GUILDHALL -> Color(0xFF7A3526)
        BuildingVisualTier.CITADEL -> Color(0xFF5E231D)
    }
    val roofPath = Path().apply {
        moveTo(center.x, roofPeakY)
        lineTo(left - 6f * unit, top + 3f * unit)
        lineTo(left + w + 6f * unit, top + 3f * unit)
        close()
    }
    drawPath(roofPath, color = roofColor)

    // Glowing forge hearth arch + tiny anvil outside
    val forgePulse = 0.78f + 0.22f * sin(ambientPhase * 3f)
    drawRoundRect(
        color = Color(0xFF2B1810),
        topLeft = Offset(center.x - 10f * unit, baseY - 17f * unit),
        size = Size(20f * unit, 17f * unit),
        cornerRadius = CornerRadius(8f * unit, 8f * unit),
    )
    drawOval(
        color = Color(0xFFFF7A2F).copy(alpha = forgePulse),
        topLeft = Offset(center.x - 7f * unit, baseY - 11f * unit),
        size = Size(14f * unit, 9f * unit),
    )
    // Outdoor anvil
    drawRoundRect(
        color = Color(0xFF2B3137),
        topLeft = Offset(left - 8f * unit, baseY - 6f * unit),
        size = Size(10f * unit, 5f * unit),
        cornerRadius = CornerRadius(1.5f * unit, 1.5f * unit),
    )

    if (tier == BuildingVisualTier.CITADEL) {
        // Glowing forge rune & gilded banners
        val runeAlpha = 0.65f + 0.35f * sin(ambientPhase * 2f)
        drawSparkle(
            center = Offset(center.x, roofPeakY + 13f * unit),
            radius = 5.5f * unit,
            color = KinhearthPalette.HearthAmber.copy(alpha = runeAlpha),
        )
        drawCitadelBanner(Offset(left + 3f * unit, top), KinhearthPalette.SunberryCoral, ambientPhase, unit)
    }

    return roofPeakY
}

private fun DrawScope.drawAlchemyLabBuilding(
    center: Offset,
    tier: BuildingVisualTier,
    timeOfDay: VillageTimeOfDay,
    ambientPhase: Float,
    elapsedSeconds: Float,
    unit: Float,
): Float {
    val w = when (tier) {
        BuildingVisualTier.OUTPOST -> 48f * unit
        BuildingVisualTier.GUILDHALL -> 56f * unit
        BuildingVisualTier.CITADEL -> 64f * unit
    }
    val h = when (tier) {
        BuildingVisualTier.OUTPOST -> 28f * unit
        BuildingVisualTier.GUILDHALL -> 34f * unit
        BuildingVisualTier.CITADEL -> 40f * unit
    }
    val baseY = center.y + 16f * unit
    val top = baseY - h
    val left = center.x - w * 0.5f

    // Alchemical vent + violet/emerald rising wisps
    val ventX = center.x - w * 0.24f
    drawRoundRect(
        color = Color(0xFF564B6B),
        topLeft = Offset(ventX, top - 19f * unit),
        size = Size(7f * unit, 19f * unit),
        cornerRadius = CornerRadius(2f * unit, 2f * unit),
    )
    drawRisingSmokePuffs(
        origin = Offset(ventX + 3.5f * unit, top - 21f * unit),
        elapsedSeconds = elapsedSeconds + 1.2f,
        smokeColor = Color(0xFFB39DFF),
        scale = unit * 0.72f,
        puffCount = 3,
    )

    // Walls
    val wallColor = when (tier) {
        BuildingVisualTier.OUTPOST -> Color(0xFF6B5A45)
        BuildingVisualTier.GUILDHALL -> Color(0xFF4B4766)
        BuildingVisualTier.CITADEL -> Color(0xFF393259)
    }
    drawRoundRect(
        color = wallColor,
        topLeft = Offset(left, top),
        size = Size(w, h),
        cornerRadius = CornerRadius(6f * unit, 6f * unit),
    )

    // Conical / domed roof
    val roofPeakY = top - when (tier) {
        BuildingVisualTier.OUTPOST -> 19f * unit
        BuildingVisualTier.GUILDHALL -> 25f * unit
        BuildingVisualTier.CITADEL -> 32f * unit
    }
    val roofColor = when (tier) {
        BuildingVisualTier.OUTPOST -> Color(0xFF3C7860)
        BuildingVisualTier.GUILDHALL -> Color(0xFF2F7A78)
        BuildingVisualTier.CITADEL -> Color(0xFF5D3BA3)
    }
    val roofPath = Path().apply {
        moveTo(center.x, roofPeakY)
        lineTo(left - 5f * unit, top + 4f * unit)
        lineTo(left + w + 5f * unit, top + 4f * unit)
        close()
    }
    drawPath(roofPath, color = roofColor)

    // Glowing potion window + doorway
    val wAlpha = windowGlowAlpha(timeOfDay, ambientPhase)
    drawCircle(
        color = Color(0xFF7BFFB5).copy(alpha = wAlpha),
        radius = 5.5f * unit,
        center = Offset(center.x - 11f * unit, top + 14f * unit),
    )
    drawCircle(
        color = Color(0xFFC59BFF).copy(alpha = wAlpha),
        radius = 5.5f * unit,
        center = Offset(center.x + 11f * unit, top + 14f * unit),
    )
    drawRoundRect(
        color = Color(0xFF281F33),
        topLeft = Offset(center.x - 5.5f * unit, baseY - 14f * unit),
        size = Size(11f * unit, 14f * unit),
        cornerRadius = CornerRadius(4f * unit, 4f * unit),
    )

    if (tier == BuildingVisualTier.CITADEL) {
        // Floating astral crystal spire
        val bob = sin(ambientPhase * 2f) * 2.5f * unit
        drawSparkle(
            center = Offset(center.x, roofPeakY - 6f * unit + bob),
            radius = 7f * unit,
            color = Color(0xFFE1B8FF),
        )
        drawCitadelBanner(Offset(left + w - 5f * unit, top), Color(0xFF9C72FF), ambientPhase, unit)
    }

    return roofPeakY
}

private fun DrawScope.drawSanctuaryBuilding(
    center: Offset,
    tier: BuildingVisualTier,
    timeOfDay: VillageTimeOfDay,
    ambientPhase: Float,
    unit: Float,
): Float {
    val w = when (tier) {
        BuildingVisualTier.OUTPOST -> 52f * unit
        BuildingVisualTier.GUILDHALL -> 60f * unit
        BuildingVisualTier.CITADEL -> 68f * unit
    }
    val h = when (tier) {
        BuildingVisualTier.OUTPOST -> 24f * unit
        BuildingVisualTier.GUILDHALL -> 30f * unit
        BuildingVisualTier.CITADEL -> 35f * unit
    }
    val baseY = center.y + 16f * unit
    val top = baseY - h
    val left = center.x - w * 0.5f

    // Cozy fenced paddock arc on the right side for eggs/pets
    drawOval(
        color = Color(0xFF473422).copy(alpha = 0.45f),
        topLeft = Offset(center.x + w * 0.25f, baseY - 12f * unit),
        size = Size(30f * unit, 16f * unit),
        style = Stroke(width = 2.2f * unit),
    )

    // Pavilion / Barn walls
    val wallColor = when (tier) {
        BuildingVisualTier.OUTPOST -> Color(0xFF8C6239)
        BuildingVisualTier.GUILDHALL -> Color(0xFF497D5B)
        BuildingVisualTier.CITADEL -> Color(0xFF2D6A4F)
    }
    drawRoundRect(
        color = wallColor,
        topLeft = Offset(left, top),
        size = Size(w, h),
        cornerRadius = CornerRadius(6f * unit, 6f * unit),
    )

    // Curved sanctuary dome / timber roof
    val roofPeakY = top - when (tier) {
        BuildingVisualTier.OUTPOST -> 16f * unit
        BuildingVisualTier.GUILDHALL -> 22f * unit
        BuildingVisualTier.CITADEL -> 27f * unit
    }
    val roofColor = when (tier) {
        BuildingVisualTier.OUTPOST -> Color(0xFF488A5E)
        BuildingVisualTier.GUILDHALL -> Color(0xFF2F6946)
        BuildingVisualTier.CITADEL -> Color(0xFF1F4E3B)
    }
    val roofPath = Path().apply {
        moveTo(left - 6f * unit, top + 3f * unit)
        quadraticTo(center.x, roofPeakY - 8f * unit, left + w + 6f * unit, top + 3f * unit)
        close()
    }
    drawPath(roofPath, color = roofColor)

    // Warm sanctuary windows + nest arch
    val wAlpha = windowGlowAlpha(timeOfDay, ambientPhase)
    drawCircle(
        color = KinhearthPalette.HearthAmber.copy(alpha = wAlpha),
        radius = 4.5f * unit,
        center = Offset(left + 12f * unit, top + h * 0.45f),
    )
    drawCircle(
        color = KinhearthPalette.HearthAmber.copy(alpha = wAlpha),
        radius = 4.5f * unit,
        center = Offset(left + w - 12f * unit, top + h * 0.45f),
    )
    drawRoundRect(
        color = Color(0xFF2C1D11),
        topLeft = Offset(center.x - 8f * unit, baseY - 14f * unit),
        size = Size(16f * unit, 14f * unit),
        cornerRadius = CornerRadius(7f * unit, 7f * unit),
    )

    if (tier == BuildingVisualTier.CITADEL) {
        val runeAlpha = 0.65f + 0.35f * sin(ambientPhase * 1.8f)
        drawSparkle(
            center = Offset(center.x, roofPeakY + 4f * unit),
            radius = 6f * unit,
            color = KinhearthPalette.MossGreen.copy(alpha = runeAlpha),
        )
        drawCitadelBanner(Offset(left + 3f * unit, top), KinhearthPalette.MossGreen, ambientPhase, unit)
    }

    return roofPeakY
}

private fun DrawScope.drawWatchtowerBuilding(
    center: Offset,
    tier: BuildingVisualTier,
    timeOfDay: VillageTimeOfDay,
    ambientPhase: Float,
    unit: Float,
): Float {
    val w = when (tier) {
        BuildingVisualTier.OUTPOST -> 28f * unit
        BuildingVisualTier.GUILDHALL -> 34f * unit
        BuildingVisualTier.CITADEL -> 40f * unit
    }
    val h = when (tier) {
        BuildingVisualTier.OUTPOST -> 46f * unit
        BuildingVisualTier.GUILDHALL -> 56f * unit
        BuildingVisualTier.CITADEL -> 66f * unit
    }
    val baseY = center.y + 16f * unit
    val top = baseY - h
    val left = center.x - w * 0.5f

    // Tower shaft
    val towerColor = when (tier) {
        BuildingVisualTier.OUTPOST -> Color(0xFF7D5836)
        BuildingVisualTier.GUILDHALL -> Color(0xFF6B7F8C)
        BuildingVisualTier.CITADEL -> Color(0xFF4A5B6B)
    }
    drawRoundRect(
        color = towerColor,
        topLeft = Offset(left, top),
        size = Size(w, h),
        cornerRadius = CornerRadius(4f * unit, 4f * unit),
    )

    // Upper lookout deck
    drawRoundRect(
        color = if (tier == BuildingVisualTier.OUTPOST) Color(0xFF5D4025) else Color(0xFF394854),
        topLeft = Offset(left - 5f * unit, top - 6f * unit),
        size = Size(w + 10f * unit, 10f * unit),
        cornerRadius = CornerRadius(2.5f * unit, 2.5f * unit),
    )

    val roofPeakY = top - when (tier) {
        BuildingVisualTier.OUTPOST -> 18f * unit
        BuildingVisualTier.GUILDHALL -> 24f * unit
        BuildingVisualTier.CITADEL -> 30f * unit
    }
    val roofColor = when (tier) {
        BuildingVisualTier.OUTPOST -> Color(0xFF8C5332)
        BuildingVisualTier.GUILDHALL -> Color(0xFF365E7D)
        BuildingVisualTier.CITADEL -> Color(0xFF284870)
    }
    val spirePath = Path().apply {
        moveTo(center.x, roofPeakY)
        lineTo(left - 7f * unit, top - 4f * unit)
        lineTo(left + w + 7f * unit, top - 4f * unit)
        close()
    }
    drawPath(spirePath, color = roofColor)

    // Beacon / brazier light
    val wAlpha = windowGlowAlpha(timeOfDay, ambientPhase)
    drawCircle(
        color = KinhearthPalette.HearthAmber.copy(alpha = wAlpha * 0.35f),
        radius = 12f * unit,
        center = Offset(center.x, top + 6f * unit),
    )
    drawRoundRect(
        color = KinhearthPalette.HearthAmber.copy(alpha = wAlpha),
        topLeft = Offset(center.x - 4f * unit, top + 3f * unit),
        size = Size(8f * unit, 9f * unit),
        cornerRadius = CornerRadius(3f * unit, 3f * unit),
    )
    drawRoundRect(
        color = Color(0xFF2B1E12),
        topLeft = Offset(center.x - 5f * unit, baseY - 14f * unit),
        size = Size(10f * unit, 14f * unit),
        cornerRadius = CornerRadius(4f * unit, 4f * unit),
    )

    if (tier == BuildingVisualTier.CITADEL) {
        val beaconPulse = 0.7f + 0.3f * sin(ambientPhase * 2.5f)
        drawSparkle(
            center = Offset(center.x, roofPeakY - 4f * unit),
            radius = 7f * unit,
            color = Color(0xFF9BE7FF).copy(alpha = beaconPulse),
        )
        drawCitadelBanner(Offset(left - 2f * unit, top + 12f * unit), KinhearthPalette.QuarrySlate, ambientPhase, unit)
    }

    return roofPeakY
}

private fun DrawScope.drawStorehouseBuilding(
    center: Offset,
    tier: BuildingVisualTier,
    timeOfDay: VillageTimeOfDay,
    ambientPhase: Float,
    unit: Float,
): Float {
    val w = when (tier) {
        BuildingVisualTier.OUTPOST -> 60f * unit
        BuildingVisualTier.GUILDHALL -> 70f * unit
        BuildingVisualTier.CITADEL -> 80f * unit
    }
    val h = when (tier) {
        BuildingVisualTier.OUTPOST -> 28f * unit
        BuildingVisualTier.GUILDHALL -> 34f * unit
        BuildingVisualTier.CITADEL -> 40f * unit
    }
    val baseY = center.y + 16f * unit
    val top = baseY - h
    val left = center.x - w * 0.5f

    // Main Granary / Guildhall structure
    val wallColor = when (tier) {
        BuildingVisualTier.OUTPOST -> Color(0xFF8A613B)
        BuildingVisualTier.GUILDHALL -> Color(0xFF72685B)
        BuildingVisualTier.CITADEL -> Color(0xFF5D534A)
    }
    drawRoundRect(
        color = wallColor,
        topLeft = Offset(left, top),
        size = Size(w, h),
        cornerRadius = CornerRadius(5f * unit, 5f * unit),
    )

    val roofPeakY = top - when (tier) {
        BuildingVisualTier.OUTPOST -> 19f * unit
        BuildingVisualTier.GUILDHALL -> 24f * unit
        BuildingVisualTier.CITADEL -> 30f * unit
    }
    val roofColor = when (tier) {
        BuildingVisualTier.OUTPOST -> Color(0xFFB5723D)
        BuildingVisualTier.GUILDHALL -> Color(0xFF9C4D30)
        BuildingVisualTier.CITADEL -> Color(0xFF8C3923)
    }
    val roofPath = Path().apply {
        moveTo(center.x, roofPeakY)
        lineTo(left - 7f * unit, top + 3f * unit)
        lineTo(left + w + 7f * unit, top + 3f * unit)
        close()
    }
    drawPath(roofPath, color = roofColor)

    // Wide double doors + supply crates on porch
    drawRoundRect(
        color = Color(0xFF3E2614),
        topLeft = Offset(center.x - 10f * unit, baseY - 17f * unit),
        size = Size(20f * unit, 17f * unit),
        cornerRadius = CornerRadius(3f * unit, 3f * unit),
    )
    drawRoundRect(
        color = Color(0xFFB07B43),
        topLeft = Offset(left + 5f * unit, baseY - 8f * unit),
        size = Size(8f * unit, 8f * unit),
        cornerRadius = CornerRadius(1.5f * unit, 1.5f * unit),
    )
    drawCircle(
        color = Color(0xFF8E5A2B),
        radius = 4.2f * unit,
        center = Offset(left + w - 9f * unit, baseY - 4f * unit),
    )

    val wAlpha = windowGlowAlpha(timeOfDay, ambientPhase)
    drawRoundRect(
        color = KinhearthPalette.HearthAmber.copy(alpha = wAlpha),
        topLeft = Offset(left + 10f * unit, top + 7f * unit),
        size = Size(7f * unit, 7f * unit),
        cornerRadius = CornerRadius(2f * unit, 2f * unit),
    )
    drawRoundRect(
        color = KinhearthPalette.HearthAmber.copy(alpha = wAlpha),
        topLeft = Offset(left + w - 17f * unit, top + 7f * unit),
        size = Size(7f * unit, 7f * unit),
        cornerRadius = CornerRadius(2f * unit, 2f * unit),
    )

    if (tier == BuildingVisualTier.CITADEL) {
        // Golden crest & flanking Tribe banners
        drawSparkle(
            center = Offset(center.x, roofPeakY + 12f * unit),
            radius = 6f * unit,
            color = KinhearthPalette.HearthAmber,
        )
        drawCitadelBanner(Offset(left + 3f * unit, top), KinhearthPalette.HearthAmber, ambientPhase, unit)
        drawCitadelBanner(Offset(left + w - 4f * unit, top), KinhearthPalette.HearthAmber, ambientPhase + 1f, unit)
    }

    return roofPeakY
}

private fun DrawScope.drawCitadelBanner(
    anchor: Offset,
    color: Color,
    ambientPhase: Float,
    unit: Float,
) {
    val sway = sin(ambientPhase * 2.2f) * 2.5f * unit
    drawLine(
        color = Color(0xFFE0D5C1),
        start = anchor,
        end = Offset(anchor.x, anchor.y - 16f * unit),
        strokeWidth = 1.6f * unit,
    )
    val flag = Path().apply {
        moveTo(anchor.x, anchor.y - 16f * unit)
        lineTo(anchor.x + 10f * unit, anchor.y - 13f * unit + sway * 0.4f)
        lineTo(anchor.x, anchor.y - 10f * unit)
        close()
    }
    drawPath(flag, color = color)
}

private fun DrawScope.drawUpgradeReadyBadge(
    center: Offset,
    ambientPhase: Float,
    unit: Float,
) {
    val bobY = sin(ambientPhase * 2f) * 3.5f * unit
    val pos = Offset(center.x, center.y + bobY)
    val radius = 10.5f * unit

    // Warm golden halo
    drawCircle(
        color = KinhearthPalette.HearthAmber.copy(alpha = 0.28f),
        radius = radius * 1.45f,
        center = pos,
    )
    drawCircle(
        color = Color(0xFFFFD166),
        radius = radius,
        center = pos,
    )
    drawCircle(
        color = Color(0xFF4A2E00),
        radius = radius,
        center = pos,
        style = Stroke(width = 1.6f * unit),
    )

    // Vector golden/bronze hammer silhouette
    drawLine(
        color = Color(0xFF3E2606),
        start = Offset(pos.x - 3.5f * unit, pos.y + 4.5f * unit),
        end = Offset(pos.x + 2.5f * unit, pos.y - 2.5f * unit),
        strokeWidth = 2.4f * unit,
        cap = StrokeCap.Round,
    )
    drawRoundRect(
        color = Color(0xFF3E2606),
        topLeft = Offset(pos.x - 1.5f * unit, pos.y - 5.5f * unit),
        size = Size(8f * unit, 4.2f * unit),
        cornerRadius = CornerRadius(1.2f * unit, 1.2f * unit),
    )

    // Orbiting sparkles
    val sparklePulse = 0.55f + 0.45f * sin(ambientPhase * 3f)
    drawSparkle(
        center = Offset(pos.x + radius * 0.95f, pos.y - radius * 0.85f),
        radius = 4.2f * unit * sparklePulse,
        color = Color(0xFFFFF4B8),
    )
    drawSparkle(
        center = Offset(pos.x - radius * 0.95f, pos.y - radius * 0.55f),
        radius = 3.2f * unit * (1.3f - sparklePulse * 0.4f),
        color = Color(0xFFFFE082),
    )
}

private fun DrawScope.drawCampfirePlaza(
    center: Offset,
    timeOfDay: VillageTimeOfDay,
    ambientPhase: Float,
    elapsedSeconds: Float,
    unit: Float,
) {
    val glowRadius = when (timeOfDay) {
        VillageTimeOfDay.DAY -> 50f * unit
        VillageTimeOfDay.SUNSET -> 72f * unit
        VillageTimeOfDay.NIGHT -> 92f * unit
    }
    val glowAlpha = when (timeOfDay) {
        VillageTimeOfDay.DAY -> 0.20f
        VillageTimeOfDay.SUNSET -> 0.36f
        VillageTimeOfDay.NIGHT -> 0.50f
    }
    val pulse = 1f + sin(ambientPhase * 3f) * 0.06f

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFF9E3D).copy(alpha = glowAlpha),
                Color(0xFFFF7029).copy(alpha = glowAlpha * 0.35f),
                Color.Transparent,
            ),
            center = center,
            radius = glowRadius * pulse,
        ),
        radius = glowRadius * pulse,
        center = center,
    )

    // Stone fire ring
    for (i in 0 until 8) {
        val angle = i * (2f * PI / 8f).toFloat()
        val sx = center.x + cos(angle) * 14f * unit
        val sy = center.y + sin(angle) * 9f * unit
        drawCircle(
            color = Color(0xFF7B8B94),
            radius = 3.8f * unit,
            center = Offset(sx, sy),
        )
    }

    // Crossed oak logs
    drawLine(
        color = Color(0xFF4D2E18),
        start = Offset(center.x - 10f * unit, center.y + 3f * unit),
        end = Offset(center.x + 10f * unit, center.y - 3f * unit),
        strokeWidth = 4.5f * unit,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = Color(0xFF5E391F),
        start = Offset(center.x - 10f * unit, center.y - 3f * unit),
        end = Offset(center.x + 10f * unit, center.y + 3f * unit),
        strokeWidth = 4.5f * unit,
        cap = StrokeCap.Round,
    )

    // Animated layered flames
    val sway = sin(ambientPhase * 4f) * 2.5f * unit
    val outerFlame = Path().apply {
        moveTo(center.x + sway, center.y - 22f * unit)
        quadraticTo(center.x + 11f * unit, center.y - 6f * unit, center.x + 7f * unit, center.y + 2f * unit)
        lineTo(center.x - 7f * unit, center.y + 2f * unit)
        quadraticTo(center.x - 11f * unit, center.y - 6f * unit, center.x + sway, center.y - 22f * unit)
        close()
    }
    drawPath(outerFlame, color = Color(0xFFFF7A29))

    val innerFlame = Path().apply {
        moveTo(center.x - sway * 0.5f, center.y - 14f * unit)
        quadraticTo(center.x + 6f * unit, center.y - 4f * unit, center.x + 4f * unit, center.y + 1f * unit)
        lineTo(center.x - 4f * unit, center.y + 1f * unit)
        quadraticTo(center.x - 6f * unit, center.y - 4f * unit, center.x - sway * 0.5f, center.y - 14f * unit)
        close()
    }
    drawPath(innerFlame, color = Color(0xFFFFD859))

    // Rising embers & smoke puffs
    drawRisingSmokePuffs(
        origin = Offset(center.x, center.y - 24f * unit),
        elapsedSeconds = elapsedSeconds,
        smokeColor = Color(0xFFDDE4E8),
        scale = unit * 0.90f,
        puffCount = 4,
    )
    for (i in 0 until 3) {
        val lift = (elapsedSeconds * 0.65f + i * 0.33f) % 1f
        val ex = center.x + sin(elapsedSeconds * 3f + i * 2f) * 7f * unit
        val ey = center.y - 14f * unit - lift * 24f * unit
        drawCircle(
            color = Color(0xFFFFC95C).copy(alpha = (1f - lift) * 0.85f),
            radius = (2.2f - lift * 1.1f) * unit,
            center = Offset(ex, ey),
        )
    }
}

private fun DrawScope.drawClearingLanterns(
    layout: VillageSceneLayout,
    timeOfDay: VillageTimeOfDay,
    ambientPhase: Float,
    unit: Float,
) {
    val lanternSpots = listOf(
        Offset(size.width * 0.34f, size.height * 0.44f),
        Offset(size.width * 0.66f, size.height * 0.44f),
        Offset(size.width * 0.36f, size.height * 0.69f),
        Offset(size.width * 0.65f, size.height * 0.69f),
    )
    val haloAlpha = when (timeOfDay) {
        VillageTimeOfDay.DAY -> 0.14f
        VillageTimeOfDay.SUNSET -> 0.38f
        VillageTimeOfDay.NIGHT -> 0.56f
    }
    val flicker = 0.88f + 0.12f * sin(ambientPhase * 2.5f)

    lanternSpots.forEach { pos ->
        drawLine(
            color = Color(0xFF4F3722),
            start = pos,
            end = Offset(pos.x, pos.y - 14f * unit),
            strokeWidth = 2.4f * unit,
            cap = StrokeCap.Round,
        )
        val lampPos = Offset(pos.x, pos.y - 14f * unit)
        drawCircle(
            color = KinhearthPalette.HearthAmber.copy(alpha = haloAlpha * flicker),
            radius = 13f * unit,
            center = lampPos,
        )
        drawCircle(
            color = Color(0xFFFFE28A),
            radius = 3.2f * unit,
            center = lampPos,
        )
    }
}

private fun DrawScope.drawRisingSmokePuffs(
    origin: Offset,
    elapsedSeconds: Float,
    smokeColor: Color,
    scale: Float,
    puffCount: Int,
) {
    for (i in 0 until puffCount) {
        val lift = (elapsedSeconds * 0.38f + i.toFloat() / puffCount.toFloat()) % 1f
        val driftX = sin(elapsedSeconds * 1.6f + i * 1.9f) * 5.5f * scale + lift * 6f * scale
        val y = origin.y - lift * 28f * scale
        val radius = (3.4f + lift * 5.5f) * scale
        val alpha = (1f - lift) * 0.36f
        drawCircle(
            color = smokeColor.copy(alpha = alpha),
            radius = radius,
            center = Offset(origin.x + driftX, y),
        )
    }
}

private fun DrawScope.drawWanderingSanctuaryPet(
    pet: Pet,
    center: Offset,
    facingRight: Boolean,
    reactionAge: Float,
    ambientPhase: Float,
    elapsedSeconds: Float,
    unit: Float,
    textMeasurer: TextMeasurer,
) {
    val isReacting = reactionAge in 0f..0.95f
    val bounceProgress = if (reactionAge in 0f..0.85f) reactionAge / 0.85f else 0f
    val bounceHop = if (isReacting && reactionAge <= 0.85f) {
        sin(bounceProgress * PI.toFloat()) * 16f * unit * (1f - bounceProgress * 0.35f)
    } else {
        0f
    }

    val walkBob = if (pet.isEgg) 0f else abs(sin(elapsedSeconds * 5.5f + pet.id.hashCode())) * 2.5f * unit
    val spriteCenter = Offset(center.x, center.y - bounceHop - walkBob)

    // Ground shadow
    val shadowShrink = (1f - bounceHop / (45f * unit)).coerceIn(0.55f, 1f)
    drawOval(
        color = Color.Black.copy(alpha = 0.28f * shadowShrink),
        topLeft = Offset(center.x - 11f * unit * shadowShrink, center.y + 6f * unit),
        size = Size(22f * unit * shadowShrink, 7f * unit * shadowShrink),
    )

    val primaryColor = pet.element.badgeColor()
    val secondaryColor = pet.speciesInfo.secondaryElement?.badgeColor() ?: primaryColor

    if (pet.isEgg) {
        // Cozy spotted Sanctuary Egg
        drawOval(
            color = Color(0xFF5A4028),
            topLeft = Offset(spriteCenter.x - 9f * unit, spriteCenter.y + 3f * unit),
            size = Size(18f * unit, 6f * unit),
        )
        drawOval(
            color = primaryColor,
            topLeft = Offset(spriteCenter.x - 7f * unit, spriteCenter.y - 10f * unit),
            size = Size(14f * unit, 17f * unit),
        )
        drawCircle(
            color = Color(0xFFFFE7A3),
            radius = 2f * unit,
            center = Offset(spriteCenter.x - 2f * unit, spriteCenter.y - 3f * unit),
        )
    } else {
        val bodyRadius = when (pet.stage) {
            PetStage.HATCHLING -> 8.2f * unit
            PetStage.JUVENILE -> 9.8f * unit
            PetStage.GUARDIAN -> 11.4f * unit
            PetStage.EGG -> 8f * unit
        }
        val squashX = if (isReacting) 1f - sin(bounceProgress * PI.toFloat()) * 0.10f else 1f
        val squashY = if (isReacting) 1f + sin(bounceProgress * PI.toFloat()) * 0.12f else 1f
        val rx = bodyRadius * squashX
        val ry = bodyRadius * squashY
        val dir = if (facingRight) 1f else -1f

        // Guardian golden aura ring
        if (pet.stage == PetStage.GUARDIAN) {
            drawCircle(
                color = KinhearthPalette.HearthAmber.copy(alpha = 0.35f),
                radius = bodyRadius * 1.38f,
                center = Offset(spriteCenter.x, spriteCenter.y - 2f * unit),
            )
        }

        // Tail
        val tailSwing = sin(elapsedSeconds * 6f + pet.id.hashCode()) * 3f * unit
        drawOval(
            color = secondaryColor,
            topLeft = Offset(
                spriteCenter.x - dir * rx * 1.15f - 4f * unit,
                spriteCenter.y - 2f * unit + tailSwing * 0.4f,
            ),
            size = Size(9f * unit, 6f * unit),
        )

        // Ears / tufts
        val leftEar = Path().apply {
            moveTo(spriteCenter.x - rx * 0.65f, spriteCenter.y - ry * 0.4f)
            lineTo(spriteCenter.x - rx * 0.9f, spriteCenter.y - ry * 1.35f)
            lineTo(spriteCenter.x - rx * 0.15f, spriteCenter.y - ry * 0.8f)
            close()
        }
        val rightEar = Path().apply {
            moveTo(spriteCenter.x + rx * 0.65f, spriteCenter.y - ry * 0.4f)
            lineTo(spriteCenter.x + rx * 0.9f, spriteCenter.y - ry * 1.35f)
            lineTo(spriteCenter.x + rx * 0.15f, spriteCenter.y - ry * 0.8f)
            close()
        }
        drawPath(leftEar, color = secondaryColor)
        drawPath(rightEar, color = secondaryColor)

        // Main body
        drawOval(
            color = primaryColor,
            topLeft = Offset(spriteCenter.x - rx, spriteCenter.y - ry * 0.85f),
            size = Size(rx * 2f, ry * 1.75f),
        )
        // Belly patch
        drawOval(
            color = Color(0xFFF6F4EC).copy(alpha = 0.82f),
            topLeft = Offset(spriteCenter.x - rx * 0.48f, spriteCenter.y - ry * 0.05f),
            size = Size(rx * 0.96f, ry * 0.78f),
        )

        // Eyes (shifted slightly toward walking direction)
        val eyeCenterX = spriteCenter.x + dir * rx * 0.16f
        val eyeY = spriteCenter.y - ry * 0.18f
        drawCircle(Color(0xFF132219), radius = 1.6f * unit, center = Offset(eyeCenterX - 2.6f * unit, eyeY))
        drawCircle(Color(0xFF132219), radius = 1.6f * unit, center = Offset(eyeCenterX + 2.6f * unit, eyeY))
    }

    // Heart & sparkle particle burst + floating pet name on tap!
    if (isReacting) {
        val particleProg = (reactionAge / 0.95f).coerceIn(0f, 1f)
        val alpha = (1f - particleProg).coerceIn(0f, 1f)
        for (i in 0 until 7) {
            val angle = (i / 7f) * (2f * PI.toFloat()) - (PI / 2f).toFloat()
            val dist = 8f * unit + particleProg * 26f * unit
            val px = spriteCenter.x + cos(angle) * dist
            val py = spriteCenter.y - 10f * unit + sin(angle) * dist * 0.7f - particleProg * 16f * unit
            if (i % 2 == 0) {
                drawTinyHeart(
                    center = Offset(px, py),
                    size = 4.2f * unit * (1f - particleProg * 0.25f),
                    color = KinhearthPalette.SunberryCoral.copy(alpha = alpha),
                )
            } else {
                drawSparkle(
                    center = Offset(px, py),
                    radius = 4.0f * unit * (1f - particleProg * 0.25f),
                    color = KinhearthPalette.HearthAmber.copy(alpha = alpha),
                )
            }
        }
        drawCompactPillLabel(
            text = pet.name.take(12),
            centerX = spriteCenter.x,
            topY = spriteCenter.y - 28f * unit - particleProg * 10f * unit,
            textColor = KinhearthPalette.Parchment.copy(alpha = alpha),
            bgColor = Color(0xCC16261E).copy(alpha = alpha),
            borderColor = KinhearthPalette.SunberryCoral.copy(alpha = alpha),
            fontSizeSp = (8.5f * unit).coerceIn(7.5f, 11f),
            unit = unit,
            textMeasurer = textMeasurer,
        )
    }
}

private fun DrawScope.drawTinyHeart(
    center: Offset,
    size: Float,
    color: Color,
) {
    val path = Path().apply {
        moveTo(center.x, center.y + size * 0.7f)
        cubicTo(
            center.x - size * 1.2f,
            center.y - size * 0.1f,
            center.x - size * 0.6f,
            center.y - size * 1.0f,
            center.x,
            center.y - size * 0.35f,
        )
        cubicTo(
            center.x + size * 0.6f,
            center.y - size * 1.0f,
            center.x + size * 1.2f,
            center.y - size * 0.1f,
            center.x,
            center.y + size * 0.7f,
        )
        close()
    }
    drawPath(path, color = color)
}

private fun DrawScope.drawCompactPillLabel(
    text: String,
    centerX: Float,
    topY: Float,
    textColor: Color,
    bgColor: Color,
    borderColor: Color?,
    fontSizeSp: Float,
    unit: Float,
    textMeasurer: TextMeasurer,
) {
    val result = textMeasurer.measure(
        text = text,
        style = TextStyle(
            color = textColor,
            fontSize = fontSizeSp.sp,
            fontWeight = FontWeight.Bold,
        ),
    )
    val padX = 6f * unit
    val padY = 2.5f * unit
    val pillW = result.size.width + padX * 2f
    val pillH = result.size.height + padY * 2f
    val pillX = (centerX - pillW * 0.5f).coerceIn(4f, (size.width - pillW - 4f).coerceAtLeast(4f))
    val pillY = topY.coerceIn(4f, (size.height - pillH - 4f).coerceAtLeast(4f))

    drawRoundRect(
        color = bgColor,
        topLeft = Offset(pillX, pillY),
        size = Size(pillW, pillH),
        cornerRadius = CornerRadius(6f * unit, 6f * unit),
    )
    if (borderColor != null) {
        drawRoundRect(
            color = borderColor,
            topLeft = Offset(pillX, pillY),
            size = Size(pillW, pillH),
            cornerRadius = CornerRadius(6f * unit, 6f * unit),
            style = Stroke(width = 1.1f * unit),
        )
    }
    drawText(
        textLayoutResult = result,
        topLeft = Offset(pillX + padX, pillY + padY),
    )
}
