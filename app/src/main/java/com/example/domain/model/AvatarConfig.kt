package com.example.domain.model

import com.squareup.moshi.JsonClass
import kotlin.random.Random

enum class SkinTone(val label: String, val hex: Long, val shadeHex: Long) {
    PORCELAIN("Porcelain", 0xFFF7D5C4, 0xFFE2B7A3),
    WARM_IVORY("Warm Ivory", 0xFFEEC1A0, 0xFFD6A07C),
    OLIVE("Olive", 0xFFD7A173, 0xFFBC8254),
    BRONZE("Bronze", 0xFFB07348, 0xFF8F5933),
    UMBER("Umber", 0xFF7D4B2C, 0xFF60371E),
    ESPRESSO("Espresso", 0xFF4F2E1D, 0xFF391F12)
}

enum class FaceShape(val label: String) {
    OVAL("Oval"),
    SQUARE("Square"),
    ROUND("Round"),
    HEART("Heart")
}

enum class HairStyle(val label: String) {
    NONE("Bald"),
    SHORT_CROP("Short Crop"),
    CURLY_TOP("Curly Top"),
    SIDE_PART("Side Part"),
    SLICK_BACK("Slick Back"),
    LONG_WAVES("Long Waves"),
    BOB_CUT("Bob Cut"),
    MOHAWK("Mohawk"),
    BUN("High Bun")
}

enum class HairColor(val label: String, val hex: Long) {
    JET_BLACK("Jet Black", 0xFF1A1C22),
    DARK_BROWN("Dark Brown", 0xFF4A3123),
    CHESTNUT("Chestnut", 0xFF7C4728),
    HONEY_BLONDE("Blonde", 0xFFD9A441),
    COPPER_RED("Copper", 0xFFB84A27),
    SILVER("Silver", 0xFFD1D5DB),
    EMERALD_DYE("Emerald", 0xFF10B981),
    VIOLET_DYE("Violet", 0xFF8B5CF6)
}

enum class EyeStyle(val label: String) {
    CLASSIC("Classic"),
    SHARP("Sharp"),
    RELAXED("Relaxed"),
    WIDE("Wide")
}

enum class EyeColor(val label: String, val hex: Long) {
    ESPRESSO("Dark", 0xFF2E1E16),
    HAZEL("Hazel", 0xFF8B6934),
    BLUE("Ice Blue", 0xFF38BDF8),
    EMERALD("Emerald", 0xFF10B981),
    AMBER("Amber", 0xFFF59E0B)
}

enum class Eyewear(val label: String) {
    NONE("None"),
    ROUND_GLASSES("Round Glasses"),
    RECT_GLASSES("Editorial Frames"),
    SUNGLASSES("Dark Shades"),
    CYBER_VISOR("Tech Visor")
}

enum class FacialHair(val label: String) {
    NONE("Clean"),
    STUBBLE("Stubble"),
    GOATEE("Goatee"),
    FULL_BEARD("Full Beard"),
    MUSTACHE("Mustache")
}

enum class OutfitStyle(val label: String, val primaryHex: Long, val accentHex: Long) {
    CASUAL_TEE("Casual Tee", 0xFF334155, 0xFF34D399),
    HOODIE("Street Hoodie", 0xFF1E293B, 0xFFFBBF24),
    BLAZER("Executive Blazer", 0xFF111827, 0xFF38BDF8),
    SCRUBS("Medical Scrubs", 0xFF0F766E, 0xFF99F6E4),
    LEATHER_JACKET("Rebel Jacket", 0xFF27272A, 0xFFF87171),
    PRISON_JUMPSUIT("Inmate Orange", 0xFFC2410C, 0xFFFDBA74),
    LUXURY_SUIT("Gala Suit", 0xFF312E81, 0xFFFBBF24)
}

enum class AccessoryStyle(val label: String) {
    NONE("None"),
    GOLD_CHAIN("Gold Chain"),
    EAR_STUDS("Studs"),
    HEADBAND("Sport Band"),
    SCARF("Winter Scarf")
}

@JsonClass(generateAdapter = true)
data class AvatarConfig(
    val skinTone: SkinTone = SkinTone.OLIVE,
    val faceShape: FaceShape = FaceShape.OVAL,
    val hairStyle: HairStyle = HairStyle.SIDE_PART,
    val hairColor: HairColor = HairColor.DARK_BROWN,
    val eyeStyle: EyeStyle = EyeStyle.CLASSIC,
    val eyeColor: EyeColor = EyeColor.HAZEL,
    val eyewear: Eyewear = Eyewear.NONE,
    val facialHair: FacialHair = FacialHair.NONE,
    val outfit: OutfitStyle = OutfitStyle.CASUAL_TEE,
    val accessory: AccessoryStyle = AccessoryStyle.NONE,
    val backdropHex: Long = 0xFF16202C
) {
    companion object {
        private val backdrops = listOf(0xFF16202C, 0xFF1A1F2B, 0xFF132620, 0xFF241D2E, 0xFF291F18)

        fun random(seed: Int = Random.nextInt()): AvatarConfig {
            val r = Random(seed)
            return AvatarConfig(
                skinTone = SkinTone.entries.random(r),
                faceShape = FaceShape.entries.random(r),
                hairStyle = HairStyle.entries.filter { it != HairStyle.NONE }.random(r),
                hairColor = HairColor.entries.filter { it != HairColor.SILVER }.random(r),
                eyeStyle = EyeStyle.entries.random(r),
                eyeColor = EyeColor.entries.random(r),
                eyewear = if (r.nextFloat() < 0.25f) Eyewear.entries.random(r) else Eyewear.NONE,
                facialHair = if (r.nextFloat() < 0.2f) FacialHair.entries.random(r) else FacialHair.NONE,
                outfit = listOf(OutfitStyle.CASUAL_TEE, OutfitStyle.HOODIE, OutfitStyle.BLAZER).random(r),
                accessory = if (r.nextFloat() < 0.25f) AccessoryStyle.entries.random(r) else AccessoryStyle.NONE,
                backdropHex = backdrops.random(r)
            )
        }

        fun inheritFrom(parent: AvatarConfig, seed: Int = Random.nextInt()): AvatarConfig {
            val r = Random(seed)
            return AvatarConfig(
                skinTone = if (r.nextFloat() < 0.7f) parent.skinTone else SkinTone.entries.random(r),
                faceShape = if (r.nextFloat() < 0.65f) parent.faceShape else FaceShape.entries.random(r),
                hairStyle = HairStyle.entries.filter { it != HairStyle.NONE }.random(r),
                hairColor = if (r.nextFloat() < 0.7f && parent.hairColor != HairColor.SILVER) parent.hairColor else HairColor.entries.random(r),
                eyeStyle = EyeStyle.entries.random(r),
                eyeColor = if (r.nextFloat() < 0.7f) parent.eyeColor else EyeColor.entries.random(r),
                eyewear = Eyewear.NONE,
                facialHair = FacialHair.NONE,
                outfit = OutfitStyle.CASUAL_TEE,
                accessory = AccessoryStyle.NONE,
                backdropHex = backdrops.random(r)
            )
        }
    }
}
