package com.kinhearth.domain.catalog

import com.kinhearth.ui.sprites.SpriteSpec
import kotlin.math.roundToInt
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class EquipmentSlot(
    val dbKey: String,
    val displayName: String,
    val icon: String,
) {
    @SerialName("weapon")
    WEAPON(dbKey = "weapon", displayName = "Weapon", icon = "🗡️"),

    @SerialName("armor")
    ARMOR(dbKey = "armor", displayName = "Armor", icon = "🛡️"),

    @SerialName("boots")
    BOOTS(dbKey = "boots", displayName = "Boots", icon = "🥾"),

    @SerialName("relic")
    RELIC(dbKey = "relic", displayName = "Relic", icon = "🔮");

    companion object {
        fun fromDbKey(raw: String): EquipmentSlot? = entries.firstOrNull { it.dbKey == raw }
    }
}

data class EquipmentStats(
    val attack: Int = 0,
    val defense: Int = 0,
    val maxHpBonus: Int = 0,
    val stepsPerActionReduction: Int = 0,
    val critRareDropChanceBonus: Double = 0.0,
    val beastDamageBonusPct: Double = 0.0,
    val monsterZoneDefenseBonusPct: Double = 0.0,
    val foragingYieldBonusPct: Double = 0.0,
    val miningYieldBonusPct: Double = 0.0,
    val woodcuttingYieldBonusPct: Double = 0.0,
    val lootCapacityBonusPct: Double = 0.0,
    val petXpBonusPct: Double = 0.0,
) {
    operator fun plus(other: EquipmentStats): EquipmentStats = EquipmentStats(
        attack = attack + other.attack,
        defense = defense + other.defense,
        maxHpBonus = maxHpBonus + other.maxHpBonus,
        stepsPerActionReduction = stepsPerActionReduction + other.stepsPerActionReduction,
        critRareDropChanceBonus = critRareDropChanceBonus + other.critRareDropChanceBonus,
        beastDamageBonusPct = beastDamageBonusPct + other.beastDamageBonusPct,
        monsterZoneDefenseBonusPct = monsterZoneDefenseBonusPct + other.monsterZoneDefenseBonusPct,
        foragingYieldBonusPct = foragingYieldBonusPct + other.foragingYieldBonusPct,
        miningYieldBonusPct = miningYieldBonusPct + other.miningYieldBonusPct,
        woodcuttingYieldBonusPct = woodcuttingYieldBonusPct + other.woodcuttingYieldBonusPct,
        lootCapacityBonusPct = lootCapacityBonusPct + other.lootCapacityBonusPct,
        petXpBonusPct = petXpBonusPct + other.petXpBonusPct,
    )
}

sealed class EquipmentItem(
    override val id: String,
    override val displayName: String,
    val slot: EquipmentSlot,
    val tier: Int,
    override val description: String,
    val tradeoffSummary: String,
    val stats: EquipmentStats,
) : ItemDefinition {
    val runeSocketCount: Int
        get() = when {
            tier >= 5 -> 2
            tier >= 3 -> 1
            else -> 0
        }

    override val sprite: SpriteSpec
        get() = SpriteSpec(
            resourceKey = "item_$id",
            frameCount = 2,
            frameWidthPx = 24,
            frameHeightPx = 24,
            fps = 2,
        )
    // Weapons
    data object OakClub : EquipmentItem(
        id = "oak_club",
        displayName = "Oak Club",
        slot = EquipmentSlot.WEAPON,
        tier = 1,
        description = "Balanced hardwood cudgel carved for steady trail skirmishes and timber clearing.",
        tradeoffSummary = "Balanced ATK/DEF + slight Woodcutting boost",
        stats = EquipmentStats(
            attack = 8,
            defense = 2,
            woodcuttingYieldBonusPct = 0.05,
        ),
    )

    data object FlintDagger : EquipmentItem(
        id = "flint_dagger",
        displayName = "Flint Dagger",
        slot = EquipmentSlot.WEAPON,
        tier = 1,
        description = "Razor-knapped flint blade tuned for surgical strikes and extra rare harvests.",
        tradeoffSummary = "Lower base ATK, high +20% Crit/Rare Drop",
        stats = EquipmentStats(
            attack = 6,
            critRareDropChanceBonus = 0.20,
        ),
    )

    data object SunfireBlade : EquipmentItem(
        id = "sunfire_blade",
        displayName = "Sunfire Blade",
        slot = EquipmentSlot.WEAPON,
        tier = 2,
        description = "Amber-forged edge that blazes against woodland wolves and swamp beasts.",
        tradeoffSummary = "High ATK +40% dmg vs Forest/Swamp beasts",
        stats = EquipmentStats(
            attack = 14,
            beastDamageBonusPct = 0.40,
        ),
    )

    data object StarfrostBlade : EquipmentItem(
        id = "starfrost_blade",
        displayName = "Starfrost Blade",
        slot = EquipmentSlot.WEAPON,
        tier = 3,
        description = "Glacial star-iron greatsword tempered with Tier 3 Essence and trophy steel.",
        tradeoffSummary = "Apex ATK (+24), +12% Crit/Rare, +25% Beast Dmg",
        stats = EquipmentStats(
            attack = 24,
            critRareDropChanceBonus = 0.12,
            beastDamageBonusPct = 0.25,
        ),
    )

    data object CalderaGreatsword : EquipmentItem(
        id = "caldera_greatsword",
        displayName = "Caldera Greatsword",
        slot = EquipmentSlot.WEAPON,
        tier = 4,
        description = "Volcanic obsidian-steel greatsword forged with Tier 4 Essence (1 Rune Socket).",
        tradeoffSummary = "T4 ATK (+34), +15% Crit/Rare, +30% Beast Dmg • 1 Socket",
        stats = EquipmentStats(
            attack = 34,
            critRareDropChanceBonus = 0.15,
            beastDamageBonusPct = 0.30,
        ),
    )

    data object AstralSovereignBlade : EquipmentItem(
        id = "astral_sovereign_blade",
        displayName = "Astral Sovereign Blade",
        slot = EquipmentSlot.WEAPON,
        tier = 5,
        description = "Celestial starforged edge tempered with Tier 5 Essence (2 Rune Sockets).",
        tradeoffSummary = "T5 Apex ATK (+46), +20% Crit/Rare, +35% Beast Dmg • 2 Sockets",
        stats = EquipmentStats(
            attack = 46,
            critRareDropChanceBonus = 0.20,
            beastDamageBonusPct = 0.35,
        ),
    )

    // Boots
    data object SwiftleafBoots : EquipmentItem(
        id = "swiftleaf_boots",
        displayName = "Swiftleaf Boots",
        slot = EquipmentSlot.BOOTS,
        tier = 1,
        description = "Supple leaf-stitched soles that hasten every stride along berry trails.",
        tradeoffSummary = "-4 steps/action +10% Foraging, no Defense",
        stats = EquipmentStats(
            stepsPerActionReduction = 4,
            foragingYieldBonusPct = 0.10,
        ),
    )

    data object IronshodGreaves : EquipmentItem(
        id = "ironshod_greaves",
        displayName = "Ironshod Greaves",
        slot = EquipmentSlot.BOOTS,
        tier = 2,
        description = "Stone-plated sabatons built to brace against cavern golems.",
        tradeoffSummary = "+25% Monster Zone DEF +10% Mining, no pace gain",
        stats = EquipmentStats(
            defense = 6,
            monsterZoneDefenseBonusPct = 0.25,
            miningYieldBonusPct = 0.10,
        ),
    )

    data object WindstriderSandals : EquipmentItem(
        id = "windstrider_sandals",
        displayName = "Windstrider Sandals",
        slot = EquipmentSlot.BOOTS,
        tier = 3,
        description = "Featherlight enchanted strides woven for marathon expeditions.",
        tradeoffSummary = "-8 steps/action +15% Foraging +5% Crit",
        stats = EquipmentStats(
            stepsPerActionReduction = 8,
            foragingYieldBonusPct = 0.15,
            critRareDropChanceBonus = 0.05,
        ),
    )

    data object CinderstepSabatons : EquipmentItem(
        id = "cinderstep_sabatons",
        displayName = "Cinderstep Sabatons",
        slot = EquipmentSlot.BOOTS,
        tier = 4,
        description = "Volcanic ash-forged greaves balancing swift stride with heavy protection (1 Rune Socket).",
        tradeoffSummary = "-10 steps/action +12 DEF +18% Foraging • 1 Socket",
        stats = EquipmentStats(
            defense = 12,
            stepsPerActionReduction = 10,
            foragingYieldBonusPct = 0.18,
            miningYieldBonusPct = 0.15,
        ),
    )

    data object CelestialStrideGreaves : EquipmentItem(
        id = "celestial_stride_greaves",
        displayName = "Celestial Stride Greaves",
        slot = EquipmentSlot.BOOTS,
        tier = 5,
        description = "Star-woven expedition sabatons gliding across Astral Sanctum trails (2 Rune Sockets).",
        tradeoffSummary = "-13 steps/action +16 DEF +25% Foraging +10% Crit • 2 Sockets",
        stats = EquipmentStats(
            defense = 16,
            stepsPerActionReduction = 13,
            foragingYieldBonusPct = 0.25,
            critRareDropChanceBonus = 0.10,
        ),
    )

    // Armor
    data object BarkskinVest : EquipmentItem(
        id = "barkskin_vest",
        displayName = "Barkskin Vest",
        slot = EquipmentSlot.ARMOR,
        tier = 1,
        description = "Layered heartwood brigandine that keeps trailblazers standing in long fights.",
        tradeoffSummary = "High Survival (+8 DEF, +30 Max HP)",
        stats = EquipmentStats(
            defense = 8,
            maxHpBonus = 30,
        ),
    )

    data object PackweaverCloak : EquipmentItem(
        id = "packweaver_cloak",
        displayName = "Packweaver Cloak",
        slot = EquipmentSlot.ARMOR,
        tier = 1,
        description = "Multi-satchel ranger mantle built to haul oversized resource hauls.",
        tradeoffSummary = "Light DEF (+3), +20% Loot Capacity",
        stats = EquipmentStats(
            defense = 3,
            lootCapacityBonusPct = 0.20,
        ),
    )

    data object StoneguardPlate : EquipmentItem(
        id = "stoneguard_plate",
        displayName = "Stoneguard Plate",
        slot = EquipmentSlot.ARMOR,
        tier = 2,
        description = "Quarried slab mail that shrugs off heavy blows while aiding ore extraction.",
        tradeoffSummary = "Heavy Tank (+16 DEF, +60 Max HP, +10% Mining)",
        stats = EquipmentStats(
            defense = 16,
            maxHpBonus = 60,
            miningYieldBonusPct = 0.10,
        ),
    )

    data object GlacierforgedMail : EquipmentItem(
        id = "glacierforged_mail",
        displayName = "Glacierforged Mail",
        slot = EquipmentSlot.ARMOR,
        tier = 3,
        description = "Runed frost-iron breastplate built to endure Apex Warden assaults.",
        tradeoffSummary = "Apex Armor (+26 DEF, +110 Max HP, +20% Monster DEF)",
        stats = EquipmentStats(
            defense = 26,
            maxHpBonus = 110,
            monsterZoneDefenseBonusPct = 0.20,
        ),
    )

    data object ObsidianAegisPlate : EquipmentItem(
        id = "obsidian_aegis_plate",
        displayName = "Obsidian Aegis Plate",
        slot = EquipmentSlot.ARMOR,
        tier = 4,
        description = "Tempered caldera-basalt plate forged to withstand Tier 4 Wardens (1 Rune Socket).",
        tradeoffSummary = "T4 Armor (+36 DEF, +160 Max HP, +25% Monster DEF) • 1 Socket",
        stats = EquipmentStats(
            defense = 36,
            maxHpBonus = 160,
            monsterZoneDefenseBonusPct = 0.25,
            lootCapacityBonusPct = 0.15,
        ),
    )

    data object StarweaverRegalia : EquipmentItem(
        id = "starweaver_regalia",
        displayName = "Starweaver Regalia",
        slot = EquipmentSlot.ARMOR,
        tier = 5,
        description = "Radiant astral-plated war-mantle crowned with twin rune sockets (2 Rune Sockets).",
        tradeoffSummary = "T5 Apex Armor (+48 DEF, +220 Max HP, +30% Monster DEF) • 2 Sockets",
        stats = EquipmentStats(
            defense = 48,
            maxHpBonus = 220,
            monsterZoneDefenseBonusPct = 0.30,
            lootCapacityBonusPct = 0.25,
        ),
    )

    // Relics
    data object BeastcallerBell : EquipmentItem(
        id = "beastcaller_bell",
        displayName = "Beastcaller Bell",
        slot = EquipmentSlot.RELIC,
        tier = 1,
        description = "Warm bronze chime whose cadence soothes eggs and deepens companion bonds.",
        tradeoffSummary = "+25% Pet Bond XP & Hatch Speed",
        stats = EquipmentStats(
            petXpBonusPct = 0.25,
        ),
    )

    data object WayfinderLantern : EquipmentItem(
        id = "wayfinder_lantern",
        displayName = "Wayfinder Lantern",
        slot = EquipmentSlot.RELIC,
        tier = 1,
        description = "Glowmoss beacon revealing hidden Sunberry thickets and rare caches.",
        tradeoffSummary = "+12% Crit/Rare Drop +10% Foraging",
        stats = EquipmentStats(
            critRareDropChanceBonus = 0.12,
            foragingYieldBonusPct = 0.10,
        ),
    )

    data object HearthstoneCharm : EquipmentItem(
        id = "hearthstone_charm",
        displayName = "Hearthstone Charm",
        slot = EquipmentSlot.RELIC,
        tier = 2,
        description = "Carved ember talisman balancing resilience, haul capacity, and companion spirit.",
        tradeoffSummary = "+25 Max HP +15% Loot Cap +15% Pet XP",
        stats = EquipmentStats(
            maxHpBonus = 25,
            lootCapacityBonusPct = 0.15,
            petXpBonusPct = 0.15,
        ),
    )

    data object StarlightAegisRune : EquipmentItem(
        id = "starlight_aegis_rune",
        displayName = "Starlight Aegis Rune",
        slot = EquipmentSlot.RELIC,
        tier = 3,
        description = "Celestial rune-seal forged from Starlight Shards and Tier 3 Essence.",
        tradeoffSummary = "+8 DEF, +50 Max HP, +25% Pet XP, +15% Crit/Rare",
        stats = EquipmentStats(
            defense = 8,
            maxHpBonus = 50,
            petXpBonusPct = 0.25,
            critRareDropChanceBonus = 0.15,
        ),
    )

    data object CalderaEmberSigil : EquipmentItem(
        id = "caldera_ember_sigil",
        displayName = "Caldera Ember Sigil",
        slot = EquipmentSlot.RELIC,
        tier = 4,
        description = "Molten volcanic talisman empowering strikes and companion Spirit (1 Rune Socket).",
        tradeoffSummary = "+12 ATK, +12 DEF, +80 Max HP, +30% Pet XP • 1 Socket",
        stats = EquipmentStats(
            attack = 12,
            defense = 12,
            maxHpBonus = 80,
            petXpBonusPct = 0.30,
            critRareDropChanceBonus = 0.18,
        ),
    )

    data object AstralCrownRelic : EquipmentItem(
        id = "astral_crown_relic",
        displayName = "Astral Crown Relic",
        slot = EquipmentSlot.RELIC,
        tier = 5,
        description = "Sanctum-forged starlight diadem uniting hero might and companion mastery (2 Rune Sockets).",
        tradeoffSummary = "+18 ATK, +16 DEF, +120 Max HP, +40% Pet XP, +22% Crit • 2 Sockets",
        stats = EquipmentStats(
            attack = 18,
            defense = 16,
            maxHpBonus = 120,
            petXpBonusPct = 0.40,
            critRareDropChanceBonus = 0.22,
        ),
    )
}

object EquipmentCatalog {
    val all: List<EquipmentItem> = listOf(
        EquipmentItem.OakClub,
        EquipmentItem.FlintDagger,
        EquipmentItem.SunfireBlade,
        EquipmentItem.StarfrostBlade,
        EquipmentItem.CalderaGreatsword,
        EquipmentItem.AstralSovereignBlade,
        EquipmentItem.SwiftleafBoots,
        EquipmentItem.IronshodGreaves,
        EquipmentItem.WindstriderSandals,
        EquipmentItem.CinderstepSabatons,
        EquipmentItem.CelestialStrideGreaves,
        EquipmentItem.BarkskinVest,
        EquipmentItem.PackweaverCloak,
        EquipmentItem.StoneguardPlate,
        EquipmentItem.GlacierforgedMail,
        EquipmentItem.ObsidianAegisPlate,
        EquipmentItem.StarweaverRegalia,
        EquipmentItem.BeastcallerBell,
        EquipmentItem.WayfinderLantern,
        EquipmentItem.HearthstoneCharm,
        EquipmentItem.StarlightAegisRune,
        EquipmentItem.CalderaEmberSigil,
        EquipmentItem.AstralCrownRelic,
    )

    private val byIdMap: Map<String, EquipmentItem> = all.associateBy { it.id }

    fun byId(id: String): EquipmentItem? = byIdMap[id]

    fun bySlot(slot: EquipmentSlot): List<EquipmentItem> = all.filter { it.slot == slot }

    fun statHighlights(item: EquipmentItem): List<String> = statHighlights(item.stats)

    fun statHighlights(stats: EquipmentStats): List<String> = buildList {
        if (stats.attack != 0) add("${signed(stats.attack)} ATK")
        if (stats.defense != 0) add("${signed(stats.defense)} DEF")
        if (stats.maxHpBonus != 0) add("${signed(stats.maxHpBonus)} Max HP")
        if (stats.stepsPerActionReduction != 0) add("-${stats.stepsPerActionReduction} Steps/Act")
        if (stats.critRareDropChanceBonus != 0.0) add("${signedPct(stats.critRareDropChanceBonus)} Crit/Rare")
        if (stats.beastDamageBonusPct != 0.0) add("${signedPct(stats.beastDamageBonusPct)} Beast Dmg")
        if (stats.monsterZoneDefenseBonusPct != 0.0) add("${signedPct(stats.monsterZoneDefenseBonusPct)} Monster DEF")
        if (stats.foragingYieldBonusPct != 0.0) add("${signedPct(stats.foragingYieldBonusPct)} Foraging")
        if (stats.miningYieldBonusPct != 0.0) add("${signedPct(stats.miningYieldBonusPct)} Mining")
        if (stats.woodcuttingYieldBonusPct != 0.0) add("${signedPct(stats.woodcuttingYieldBonusPct)} Woodcutting")
        if (stats.lootCapacityBonusPct != 0.0) add("${signedPct(stats.lootCapacityBonusPct)} Loot Cap")
        if (stats.petXpBonusPct != 0.0) add("${signedPct(stats.petXpBonusPct)} Pet XP/Hatch")
    }

    private fun signed(value: Int): String = if (value > 0) "+$value" else "$value"

    private fun signedPct(value: Double): String {
        val pct = (value * 100.0).roundToInt()
        return if (pct > 0) "+$pct%" else "$pct%"
    }
}
