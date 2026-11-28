package com.aimfirststudios.walkrpg.domain.model

enum class StarterZone(
    val id: String,
    val displayName: String,
    val tierLabel: String,
    val subtitle: String,
    val encounterSummary: String,
    val woodWeight: Int,
    val stoneWeight: Int,
    val berryWeight: Int,
) {
    WHISPERING_WOODS(
        id = "whispering_woods",
        displayName = "Whispering Woods",
        tierLabel = "Tier I Forest",
        subtitle = "Sun-dappled timberland rich in Oak Wood and wild Sunberries.",
        encounterSummary = "Timber Wolves & Bramble Sprites",
        woodWeight = 55,
        stoneWeight = 15,
        berryWeight = 30,
    ),
    MOSSY_QUARRY(
        id = "mossy_quarry",
        displayName = "Mossy Quarry",
        tierLabel = "Tier I Cavern",
        subtitle = "Ancient terraced stoneworks rich in dense River Stone.",
        encounterSummary = "Pebble Golems & Quarry Beetles",
        woodWeight = 20,
        stoneWeight = 60,
        berryWeight = 20,
    );
}
