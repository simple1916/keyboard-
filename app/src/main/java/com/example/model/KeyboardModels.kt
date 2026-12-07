package com.example.model

enum class KeyboardLanguage(
    val code: String,
    val displayName: String,
    val shortBadge: String,
    val nativeDescription: String
) {
    AMHARIC_PHONETIC(
        code = "am_phonetic",
        displayName = "አማርኛ (ላቲን → ግዕዝ)",
        shortBadge = "አማ•A",
        nativeDescription = "በላቲን ሲጽፉ በራሱ ወደ ግዕዝ ይቀይራል"
    ),
    AMHARIC_FIDEL(
        code = "am_fidel",
        displayName = "አማርኛ (ቀጥተኛ ግዕዝ)",
        shortBadge = "ግዕዝ",
        nativeDescription = "ቀጥተኛ የግዕዝ ፊደል ገበታ ከ፯ ዝርያ ጋር"
    ),
    AFAN_OROMO(
        code = "om",
        displayName = "Afaan Oromoo",
        shortBadge = "ORO",
        nativeDescription = "Qubee Afaan Oromoo & Galmee Jechootaa"
    ),
    ENGLISH(
        code = "en",
        displayName = "English",
        shortBadge = "ENG",
        nativeDescription = "Full QWERTY & Smart Dictionary"
    );

    fun next(): KeyboardLanguage {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

enum class UnicodeFontStyle(
    val id: String,
    val amharicLabel: String,
    val samplePreview: String
) {
    NORMAL("normal", "መደበኛ", "Selam"),
    BOLD_SERIF("bold_serif", "ወፍራም (Bold Serif)", "𝐒𝐞𝐥𝐚𝐦"),
    ITALIC_SERIF("italic_serif", "ዘመም (Italic)", "𝑆𝑒𝐥𝑎𝑚"),
    BOLD_ITALIC("bold_italic", "ወፍራም ዘመም", "𝑺𝒆𝒍𝒂𝒎"),
    SANS_REGULAR("sans_regular", "ንጹሕ ሳንስ", "𝖲𝖾𝗅𝖺𝗆"),
    SANS_BOLD("sans_bold", "ዘመናዊ ወፍራም", "𝗦𝗲𝗹𝗮𝗺"),
    SANS_ITALIC("sans_italic", "ዘመናዊ ዘመም", "𝘚𝘦𝘭𝘢𝘮"),
    SANS_BOLD_ITALIC("sans_bold_italic", "ሳንስ ወፍራም ዘመም", "𝙎𝙚𝙡𝙖𝙢"),
    SCRIPT("script", "የእጅ ጽሑፍ (Script)", "𝒮ℯ𝓁𝒶𝓂"),
    BOLD_SCRIPT("bold_script", "ውብ የእጅ ጽሑፍ", "𝓢𝓮𝓵𝓪𝓶"),
    FRAKTUR("fraktur", "ጎቲክ (Gothic)", "𝔖𝔢𝔩𝔞𝔪"),
    BOLD_FRAKTUR("bold_fraktur", "ደማቅ ጎቲክ", "𝕾𝖊𝖑𝖆𝖒"),
    DOUBLE_STRUCK("double_struck", "ድርብ መሥመር", "𝕊𝕖𝕝𝕒𝕞"),
    MONOSPACE("monospace", "ሞኖስፔስ", "𝚂𝚎𝚕𝚊𝚖"),
    SMALL_CAPS("small_caps", "ትንሽ ካፒታል", "Sᴇʟᴀᴍ"),
    SUPERSCRIPT("superscript", "ከፍ ያለ ፊደል", "ˢᵉˡᵃᵐ"),
    CIRCLED("circled", "ክብ ፊደል", "Ⓢⓔⓛⓐⓜ"),
    NEGATIVE_CIRCLED("neg_circled", "ጥቁር ክብ", "🅢🅔🅛🅐🅜"),
    SQUARED("squared", "አራት ማዕዘን", "🅂🄴🄻🄰🄼"),
    NEGATIVE_SQUARED("neg_squared", "ጥቁር አራት ማዕዘን", "🆂🅴🅻🅰🅼"),
    PARENTHESIZED("parenthesized", "ቅንፍ ፊደል", "⒮⒠⒧⒜⒨"),
    FULLWIDTH("fullwidth", "ሰፊ ፊደል", "Ｓｅｌａｍ"),
    SPACED_LUXE("spaced_luxe", "ክፍት ውብ", "S e l a m"),
    INVERTED("inverted", "የተገለበጠ", "ɯɐlǝS");

    companion object {
        fun fromId(id: String): UnicodeFontStyle =
            entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

enum class TextDecorationStyle(
    val id: String,
    val amharicLabel: String,
    val prefix: String,
    val suffix: String,
    val combiningMark: Char? = null
) {
    NONE("none", "ያለ ጌጥ", "", "", null),
    UNDERLINE("underline", "ሥር መሥመር", "", "", '\u0332'),
    DOUBLE_UNDERLINE("double_underline", "ድርብ ሥር መሥመር", "", "", '\u0333'),
    STRIKETHROUGH("strikethrough", "መሃል ሰረዝ", "", "", '\u0336'),
    OVERLINE("overline", "ላይኛው መሥመር", "", "", '\u0305'),
    WAVE_DOTS("wave_dots", "ነጠብጣብ ጌጥ", "", "", '\u0307'),
    SPARKLES("sparkles", "ብልጭታ", "✨ ", " ✨", null),
    ROYAL_CROWN("royal", "ዘውድና ክፈፍ", "👑 ༺ ", " ༻", null),
    TILET_DIAMOND("tilet", "የጥለት ጌጥ", "❖ ", " ❖", null),
    ETHIO_CROSS("ethio_cross", "ባህላዊ ጌጥ", "❈ ══ ", " ══ ❈", null),
    FLORAL_BRACKET("floral", "አበባ ክፈፍ", "✿ 『 ", " 』", null),
    BOLD_BRACKET("bracket", "ልዩ ቅንፍ", "【 ", " 】", null),
    DOUBLE_ANGLE("angle", "ድርብ ቀስት", "《 ", " 》", null),
    ARROW_FLIGHT("arrow", "ቀስት", "➳ ", " ➶", null),
    HEART_FRAME("heart", "ልብ", "❥ ", " ღ", null),
    STAR_FRAME("star", "ኮከብ", "★ ", " ☆", null),
    WINGS_FRAME("wings", "ክንፍ ክፈፍ", "꧁ ", " ꧂", null),
    FIRE_FRAME("fire", "ነበልባል", "🔥 ", " 🔥", null),
    LEAF_FRAME("leaf", "ቅጠል ክፈፍ", "🌿 ", " 🌿", null),
    DIAMOND_LINE("diamond_line", "አልማዝ ክፈፍ", "◈◈ ", " ◈◈", null);

    companion object {
        fun fromId(id: String): TextDecorationStyle =
            entries.firstOrNull { it.id == id } ?: NONE
    }
}

enum class KeyboardThemePreset(
    val id: String,
    val amharicName: String,
    val backgroundHex: Long,
    val secondaryBgHex: Long,
    val keyBgHex: Long,
    val specialKeyBgHex: Long,
    val accentHex: Long,
    val keyTextHex: Long,
    val subtleTextHex: Long,
    val isDark: Boolean
) {
    CLEAN_CLASSIC(
        id = "clean_classic",
        amharicName = "ንጹሕ ክላሲክ (ነጭና ሰማያዊ)",
        backgroundHex = 0xFFECEFF4,
        secondaryBgHex = 0xFFECEFF4,
        keyBgHex = 0xFFFFFFFF,
        specialKeyBgHex = 0xFFD4DBE5,
        accentHex = 0xFF1A73E8,
        keyTextHex = 0xFF141820,
        subtleTextHex = 0xFF565E6B,
        isDark = false
    ),
    OBSIDIAN_GOLD(
        id = "obsidian_gold",
        amharicName = "ጥቁርና ወርቃማ",
        backgroundHex = 0xFF0E1017,
        secondaryBgHex = 0xFF171A24,
        keyBgHex = 0xFF222634,
        specialKeyBgHex = 0xFF1A1E2B,
        accentHex = 0xFFE5B95C,
        keyTextHex = 0xFFF7F4EB,
        subtleTextHex = 0xFF9BA1B4,
        isDark = true
    ),
    ETHIOPIAN_EMERALD(
        id = "ethiopian_emerald",
        amharicName = "አረንጓዴና ወርቅ",
        backgroundHex = 0xFF0B1C16,
        secondaryBgHex = 0xFF122921,
        keyBgHex = 0xFF1A3A2F,
        specialKeyBgHex = 0xFF142E25,
        accentHex = 0xFFF2C94C,
        keyTextHex = 0xFFF3FAF6,
        subtleTextHex = 0xFF92B5A7,
        isDark = true
    ),
    GLASS_FROST(
        id = "glass_frost",
        amharicName = "መስታወት ብርሃናማ",
        backgroundHex = 0xFFEEF2F8,
        secondaryBgHex = 0xFFE2E8F2,
        keyBgHex = 0xFFFFFFFF,
        specialKeyBgHex = 0xFFD6DFED,
        accentHex = 0xFF2E5BFF,
        keyTextHex = 0xFF141824,
        subtleTextHex = 0xFF5D667B,
        isDark = false
    ),
    NEON_CYBER(
        id = "neon_cyber",
        amharicName = "ኒዮን ሰማያዊ",
        backgroundHex = 0xFF0A0A14,
        secondaryBgHex = 0xFF131326,
        keyBgHex = 0xFF1C1C38,
        specialKeyBgHex = 0xFF28193D,
        accentHex = 0xFF00F5D4,
        keyTextHex = 0xFFEAFDFB,
        subtleTextHex = 0xFF8B8DB8,
        isDark = true
    ),
    ROYAL_RUBY(
        id = "royal_ruby",
        amharicName = "ንጉሣዊ ቀይ",
        backgroundHex = 0xFF1A0D13,
        secondaryBgHex = 0xFF26141C,
        keyBgHex = 0xFF381D29,
        specialKeyBgHex = 0xFF2C1620,
        accentHex = 0xFFFF758F,
        keyTextHex = 0xFFFFF2F4,
        subtleTextHex = 0xFFB88D9A,
        isDark = true
    ),
    DESERT_SAND(
        id = "desert_sand",
        amharicName = "ሞቃት አሸዋማ",
        backgroundHex = 0xFFF6EFE4,
        secondaryBgHex = 0xFFECE0CE,
        keyBgHex = 0xFFFFFBF4,
        specialKeyBgHex = 0xFFE0CEB5,
        accentHex = 0xFFB85D19,
        keyTextHex = 0xFF2B1E12,
        subtleTextHex = 0xFF7B6552,
        isDark = false
    );

    companion object {
        fun fromId(id: String): KeyboardThemePreset =
            entries.firstOrNull { it.id == id } ?: CLEAN_CLASSIC
    }
}

enum class KeyShapeStyle(
    val id: String,
    val amharicLabel: String,
    val cornerRadiusDp: Int
) {
    ROUNDED("rounded", "ለስላሳ ማዕዘን", 8),
    PILL("pill", "ክብ ቅርጽ", 22),
    SHARP("sharp", "አራት ማዕዘን", 4),
    SOFT_GLASS("soft_glass", "ክፍት መስታወት", 14);

    companion object {
        fun fromId(id: String): KeyShapeStyle =
            entries.firstOrNull { it.id == id } ?: ROUNDED
    }
}

enum class KeyboardFontFace(
    val id: String,
    val displayName: String
) {
    NOTO_SANS_ETHIOPIC("noto_sans_ethiopic", "ግዕዝ ዘመናዊ (Noto Sans)"),
    NOTO_SERIF_ETHIOPIC("noto_serif_ethiopic", "ግዕዝ ባህላዊ (Noto Serif)"),
    OUTFIT("outfit", "Outfit ዘመናዊ"),
    SPACE_GROTESK("space_grotesk", "Space Grotesk"),
    PLAYFAIR_DISPLAY("playfair_display", "Playfair የቅኔ ቅርጽ"),
    JETBRAINS_MONO("jetbrains_mono", "JetBrains ሞኖ");

    companion object {
        fun fromId(id: String): KeyboardFontFace =
            entries.firstOrNull { it.id == id } ?: NOTO_SANS_ETHIOPIC
    }
}

enum class OneHandedMode {
    NONE,
    LEFT,
    RIGHT
}

data class KeyboardSettings(
    val activeLanguage: KeyboardLanguage = KeyboardLanguage.AMHARIC_PHONETIC,
    val activeFontStyle: UnicodeFontStyle = UnicodeFontStyle.NORMAL,
    val activeDecoration: TextDecorationStyle = TextDecorationStyle.NONE,
    val themePreset: KeyboardThemePreset = KeyboardThemePreset.CLEAN_CLASSIC,
    val keyShapeStyle: KeyShapeStyle = KeyShapeStyle.ROUNDED,
    val keyboardFontFace: KeyboardFontFace = KeyboardFontFace.NOTO_SANS_ETHIOPIC,
    val keyboardHeightPercent: Int = 100, // 85..125
    val showNumberRow: Boolean = false,
    val showKeyBorders: Boolean = false,
    val hapticFeedback: Boolean = false,
    val soundFeedback: Boolean = false,
    val autoCapitalize: Boolean = true,
    val doubleSpacePeriod: Boolean = true,
    val useDefaultWallpaper: Boolean = true,
    val customBackgroundUri: String? = null,
    val backgroundDimAlpha: Float = 0.34f,
    val oneHandedMode: OneHandedMode = OneHandedMode.NONE
)
