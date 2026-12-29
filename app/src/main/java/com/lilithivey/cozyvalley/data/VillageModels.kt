package com.lilithivey.cozyvalley.data

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class DayPhase(val label: String) {
    DAWN("Dawn"),
    DAY("Day"),
    GOLDEN_HOUR("Golden Hour"),
    DUSK("Dusk"),
    NIGHT("Night");

    companion object {
        fun fromName(raw: String?): DayPhase =
            entries.firstOrNull { it.name == raw } ?: DAY

        fun fromHour(hour: Float): DayPhase {
            val h = ((hour % 24f) + 24f) % 24f
            return when {
                h >= 5.0f && h < 7.5f -> DAWN
                h >= 7.5f && h < 16.5f -> DAY
                h >= 16.5f && h < 18.7f -> GOLDEN_HOUR
                h >= 18.7f && h < 20.5f -> DUSK
                else -> NIGHT
            }
        }
    }
}

enum class Facing {
    NORTH, SOUTH, EAST, WEST;
    companion object {
        fun fromName(raw: String?): Facing =
            entries.firstOrNull { it.name == raw } ?: SOUTH
    }
}

enum class PlotStage {
    EMPTY, PLANTED, WATERED, READY;
    companion object {
        fun fromName(raw: String?): PlotStage =
            entries.firstOrNull { it.name == raw } ?: EMPTY
    }
}

enum class CropType(
    val displayName: String,
    val seedCost: Int,
    val sellValue: Int,
    val growthSeconds: Float,
    val color: Color,
    val bloomColor: Color
) {
    NONE("Empty", 0, 0, 1f, Color(0xFF7B5E42), Color(0xFF7B5E42)),
    TURNIP("Turnip", 10, 24, 18f, Color(0xFF7FB069), Color(0xFFF3E8EE)),
    STRAWBERRY("Strawberry", 18, 42, 26f, Color(0xFF5D9E5C), Color(0xFFE05263)),
    SUNFLOWER("Sunflower", 24, 58, 32f, Color(0xFF4F8A4B), Color(0xFFF5B82E)),
    PUMPKIN("Pumpkin", 32, 76, 40f, Color(0xFF4D7F43), Color(0xFFE07A2F)),
    LAVENDER("Lavender", 28, 66, 30f, Color(0xFF6B8F71), Color(0xFF9F86C0));

    companion object {
        fun fromName(raw: String?): CropType =
            entries.firstOrNull { it.name == raw } ?: NONE

        val plantable: List<CropType> = listOf(TURNIP, STRAWBERRY, SUNFLOWER, PUMPKIN, LAVENDER)
    }
}

enum class SkinTone(val label: String, val color: Color) {
    FAIR("Porcelain", Color(0xFFF7D7C4)),
    WARM("Peach", Color(0xFFEBB89A)),
    GOLDEN("Honey", Color(0xFFD69B72)),
    CARAMEL("Amber", Color(0xFFB3764D)),
    DEEP("Cocoa", Color(0xFF784B32));

    companion object {
        fun fromName(raw: String?): SkinTone = entries.firstOrNull { it.name == raw } ?: WARM
    }
}

enum class HairStyle(val label: String) {
    BOB("Bob"),
    CURLS("Curls"),
    BUN("Bun"),
    SHORT("Crop"),
    PONYTAIL("Ponytail");

    companion object {
        fun fromName(raw: String?): HairStyle = entries.firstOrNull { it.name == raw } ?: BOB
    }
}

enum class HairColor(val label: String, val color: Color) {
    CHESTNUT("Chestnut", Color(0xFF5C3A21)),
    HONEY("Honey", Color(0xFFC9974C)),
    EBONY("Espresso", Color(0xFF28201E)),
    AUBURN("Auburn", Color(0xFF8C3B26)),
    SILVER("Silver", Color(0xFFBFC4CC)),
    BERRY("Plum", Color(0xFF6E3552));

    companion object {
        fun fromName(raw: String?): HairColor = entries.firstOrNull { it.name == raw } ?: CHESTNUT
    }
}

enum class OutfitStyle(val label: String) {
    OVERALLS("Overalls"),
    CARDIGAN("Cardigan"),
    APRON("Apron"),
    VEST("Vest"),
    SWEATER("Sweater");

    companion object {
        fun fromName(raw: String?): OutfitStyle = entries.firstOrNull { it.name == raw } ?: OVERALLS
    }
}

enum class OutfitColor(val label: String, val color: Color) {
    SAGE("Sage", Color(0xFF5C8266)),
    TERRACOTTA("Clay", Color(0xFFC26D52)),
    INDIGO("Denim", Color(0xFF476082)),
    OCHRE("Ochre", Color(0xFFD19E43)),
    PLUM("Heather", Color(0xFF7B5773)),
    CREAM("Linen", Color(0xFFE5DAC4));

    companion object {
        fun fromName(raw: String?): OutfitColor = entries.firstOrNull { it.name == raw } ?: SAGE
    }
}

enum class HatStyle(val label: String) {
    NONE("None"),
    SUNHAT("Sunhat"),
    BEANIE("Beanie"),
    FLOWER_CROWN("Flowers"),
    BERET("Beret");

    companion object {
        fun fromName(raw: String?): HatStyle = entries.firstOrNull { it.name == raw } ?: SUNHAT
    }
}

enum class AccessoryStyle(val label: String) {
    NONE("None"),
    GLASSES("Glasses"),
    SCARF("Scarf"),
    BACKPACK("Pack");

    companion object {
        fun fromName(raw: String?): AccessoryStyle = entries.firstOrNull { it.name == raw } ?: BACKPACK
    }
}

data class FishSpecies(
    val id: String,
    val name: String,
    val rarity: String,
    val value: Int,
    val minLengthCm: Float,
    val maxLengthCm: Float,
    val activePhases: Set<DayPhase>,
    val primaryColor: Color,
    val accentColor: Color,
    val note: String
)

object FishCatalog {
    val all: List<FishSpecies> = listOf(
        FishSpecies(
            id = "sunfish",
            name = "Meadow Sunfish",
            rarity = "Common",
            value = 22,
            minLengthCm = 14f,
            maxLengthCm = 28f,
            activePhases = setOf(DayPhase.DAWN, DayPhase.DAY),
            primaryColor = Color(0xFFE8A43C),
            accentColor = Color(0xFF5D9E8E),
            note = "Loves warm sunlit shallows by the dock."
        ),
        FishSpecies(
            id = "bluegill",
            name = "Creek Bluegill",
            rarity = "Common",
            value = 18,
            minLengthCm = 12f,
            maxLengthCm = 24f,
            activePhases = setOf(DayPhase.DAY, DayPhase.GOLDEN_HOUR),
            primaryColor = Color(0xFF5889A8),
            accentColor = Color(0xFF8CC4A1),
            note = "Darts beneath lily pads all afternoon."
        ),
        FishSpecies(
            id = "carp",
            name = "Willow Carp",
            rarity = "Uncommon",
            value = 34,
            minLengthCm = 26f,
            maxLengthCm = 52f,
            activePhases = setOf(DayPhase.DAWN, DayPhase.DAY, DayPhase.GOLDEN_HOUR),
            primaryColor = Color(0xFFB78A5B),
            accentColor = Color(0xFFE7C8A0),
            note = "Gentle swimmer near overhanging roots."
        ),
        FishSpecies(
            id = "koi",
            name = "Sunset Koi",
            rarity = "Rare",
            value = 62,
            minLengthCm = 34f,
            maxLengthCm = 68f,
            activePhases = setOf(DayPhase.GOLDEN_HOUR, DayPhase.DUSK),
            primaryColor = Color(0xFFE26D4C),
            accentColor = Color(0xFFFFF0D4),
            note = "Surfaces when the pond turns amber."
        ),
        FishSpecies(
            id = "firefly_trout",
            name = "Firefly Trout",
            rarity = "Rare",
            value = 74,
            minLengthCm = 28f,
            maxLengthCm = 58f,
            activePhases = setOf(DayPhase.DUSK, DayPhase.NIGHT),
            primaryColor = Color(0xFF456D8C),
            accentColor = Color(0xFFFFDF73),
            note = "Speckled with tiny golden lantern spots."
        ),
        FishSpecies(
            id = "moon_eel",
            name = "Moon Eel",
            rarity = "Mythic",
            value = 110,
            minLengthCm = 48f,
            maxLengthCm = 96f,
            activePhases = setOf(DayPhase.NIGHT),
            primaryColor = Color(0xFF3E4A7A),
            accentColor = Color(0xFFC8E3FF),
            note = "Appears only when village windows glow."
        )
    )

    fun byId(id: String): FishSpecies? = all.firstOrNull { it.id == id }

    fun availableForPhase(phase: DayPhase): List<FishSpecies> =
        all.filter { phase in it.activePhases }.ifEmpty { all }
}

data class FurnitureCatalogItem(
    val id: String,
    val name: String,
    val cost: Int,
    val category: String,
    val primaryColor: Color,
    val accentColor: Color,
    val emitsWarmLight: Boolean = false
)

object FurnitureCatalog {
    val all: List<FurnitureCatalogItem> = listOf(
        FurnitureCatalogItem("hearth_fireplace", "Stone Hearth", 0, "Warmth", Color(0xFF7D746D), Color(0xFFFFA94D), emitsWarmLight = true),
        FurnitureCatalogItem("table_lamp", "Amber Lamp", 0, "Warmth", Color(0xFFD99A4E), Color(0xFFFFE596), emitsWarmLight = true),
        FurnitureCatalogItem("woven_rug", "Woven Rug", 0, "Cozy", Color(0xFFC26D52), Color(0xFFF2E2C4)),
        FurnitureCatalogItem("oak_table", "Oak Table", 0, "Living", Color(0xFF9C6D46), Color(0xFFC99D72)),
        FurnitureCatalogItem("monstera_plant", "Potted Fern", 0, "Nature", Color(0xFF4F7A5A), Color(0xFFC97B55)),
        FurnitureCatalogItem("quilt_bed", "Quilt Bed", 0, "Bedroom", Color(0xFF6B8499), Color(0xFFEBD9B9)),
        FurnitureCatalogItem("armchair", "Reading Chair", 45, "Living", Color(0xFF8C5346), Color(0xFFE8C8A0)),
        FurnitureCatalogItem("bookshelf", "Oak Bookshelf", 55, "Living", Color(0xFF7E5739), Color(0xFF608A68)),
        FurnitureCatalogItem("floor_lantern", "Floor Lantern", 40, "Warmth", Color(0xFF5D4B3B), Color(0xFFFFD87A), emitsWarmLight = true),
        FurnitureCatalogItem("tea_set", "Tea Hutch", 65, "Kitchen", Color(0xFF66826E), Color(0xFFF7EFE0)),
        FurnitureCatalogItem("record_player", "Vinyl Player", 75, "Cozy", Color(0xFF8D6748), Color(0xFF2B2D35)),
        FurnitureCatalogItem("star_banner", "Garland Lights", 50, "Warmth", Color(0xFFD4A24C), Color(0xFFFFE89C), emitsWarmLight = true)
    )

    val defaultOwnedIds: List<String> = all.filter { it.cost == 0 }.map { it.id }

    fun byId(id: String): FurnitureCatalogItem? = all.firstOrNull { it.id == id }
}

@Keep
@IgnoreExtraProperties
data class VillageProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val villageName: String = "Cozy Valley",
    val coins: Long = 140L,
    val dayCount: Long = 1L,
    val timeOfDayHours: Double = 16.9,
    val timeSpeedMultiplier: Long = 1L,
    val timePaused: Boolean = false,
    val playerX: Double = 5.5,
    val playerY: Double = 5.8,
    val playerFacing: String = Facing.SOUTH.name,
    val avatarSkin: String = SkinTone.WARM.name,
    val avatarHairStyle: String = HairStyle.BOB.name,
    val avatarHairColor: String = HairColor.CHESTNUT.name,
    val avatarOutfit: String = OutfitStyle.OVERALLS.name,
    val avatarOutfitColor: String = OutfitColor.SAGE.name,
    val avatarHat: String = HatStyle.SUNHAT.name,
    val avatarAccessory: String = AccessoryStyle.BACKPACK.name,
    val seedsTurnip: Long = 4L,
    val seedsStrawberry: Long = 2L,
    val seedsSunflower: Long = 2L,
    val seedsPumpkin: Long = 1L,
    val seedsLavender: Long = 1L,
    val harvestCount: Long = 0L,
    val totalFishCaught: Long = 0L,
    val ownedFurniture: List<String> = FurnitureCatalog.defaultOwnedIds,
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val musicVolume: Double = 0.45,
    val sfxVolume: Double = 0.65,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun seedCount(crop: CropType): Int = when (crop) {
        CropType.TURNIP -> seedsTurnip.toInt()
        CropType.STRAWBERRY -> seedsStrawberry.toInt()
        CropType.SUNFLOWER -> seedsSunflower.toInt()
        CropType.PUMPKIN -> seedsPumpkin.toInt()
        CropType.LAVENDER -> seedsLavender.toInt()
        CropType.NONE -> 0
    }

    fun seedFieldName(crop: CropType): String = when (crop) {
        CropType.TURNIP -> "seedsTurnip"
        CropType.STRAWBERRY -> "seedsStrawberry"
        CropType.SUNFLOWER -> "seedsSunflower"
        CropType.PUMPKIN -> "seedsPumpkin"
        CropType.LAVENDER -> "seedsLavender"
        CropType.NONE -> "seedsTurnip"
    }
}

@Keep
@IgnoreExtraProperties
data class FarmPlot(
    @DocumentId val id: String = "",
    val userId: String = "",
    val gridX: Long = 0L,
    val gridY: Long = 0L,
    val stage: String = PlotStage.EMPTY.name,
    val cropType: String = CropType.NONE.name,
    val growthProgress: Double = 0.0,
    val watered: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlacedFurniture(
    @DocumentId val id: String = "",
    val userId: String = "",
    val catalogId: String = "",
    val roomX: Long = 0L,
    val roomY: Long = 0L,
    val rotation: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FishRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val speciesId: String = "",
    val caughtCount: Long = 0L,
    val bestLengthCm: Double = 0.0,
    val firstTimePhase: String = DayPhase.DAY.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
