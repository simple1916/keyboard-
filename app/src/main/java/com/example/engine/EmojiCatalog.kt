package com.example.engine

enum class EmojiCategory(
    val id: String,
    val amharicTitle: String,
    val englishTitle: String
) {
    RECENT("recent", "የቅርብ ጊዜ", "Recent Emoji"),
    SMILEYS("smileys", "ፊቶችና ስሜቶች", "Smileys & Emotions"),
    PEOPLE("people", "ሰዎችና ምልክቶች", "People & Gestures"),
    CELEBRATION("celebration", "በዓላትና ስፖርት", "Activities & Celebrations"),
    FOOD("food", "ምግብና መጠጥ", "Food & Drink"),
    TRAVEL("travel", "ጉዞና ቦታዎች", "Travel & Places"),
    ANIMALS("animals", "እንስሳትና ተፈጥሮ", "Animals & Nature"),
    OBJECTS("objects", "ዕቃዎችና ምልክቶች", "Objects & Symbols"),
    FLAGS("flags", "ባንዲራዎች", "Flags"),
    COMBOS("combos", "ልዩ ጥምረቶች", "Expressive Combos")
}

data class EmojiEntry(
    val glyph: String,
    val category: EmojiCategory,
    val keywords: String
)

object EmojiCatalog {

    private val skinTones = listOf("", "\uD83C\uDFFB", "\uD83C\uDFFC", "\uD83C\uDFFD", "\uD83C\uDFFE", "\uD83C\uDFFF")

    private fun cp(codePoint: Int): String = String(Character.toChars(codePoint))

    private fun normalizeKey(glyph: String): String = glyph.replace("\uFE0F", "")

    private fun MutableList<EmojiEntry>.addUnique(
        seen: MutableSet<String>,
        glyph: String,
        category: EmojiCategory,
        keywords: String
    ) {
        if (seen.add(normalizeKey(glyph))) {
            add(EmojiEntry(glyph, category, keywords))
        }
    }

    private fun MutableList<EmojiEntry>.addRangeUnique(
        seen: MutableSet<String>,
        start: Int,
        end: Int,
        category: EmojiCategory,
        keywords: String
    ) {
        for (code in start..end) {
            if (Character.isDefined(code)) {
                addUnique(seen, cp(code), category, keywords)
            }
        }
    }

    private fun buildSmileys(seen: MutableSet<String>): List<EmojiEntry> {
        val list = ArrayList<EmojiEntry>(300)
        list.addRangeUnique(seen, 0x1F600, 0x1F64F, EmojiCategory.SMILEYS, "smile happy face laugh love cry sad ሳቅ ደስታ ፍቅር")
        list.addRangeUnique(seen, 0x1F910, 0x1F92F, EmojiCategory.SMILEYS, "face think surprise sick cool ፊት ሐሳብ")
        list.addRangeUnique(seen, 0x1F970, 0x1F97A, EmojiCategory.SMILEYS, "love party plea hot cold ፍቅር")
        list.addRangeUnique(seen, 0x1FAE0, 0x1FAE8, EmojiCategory.SMILEYS, "face melt salute peek ፊት")
        val hearts = listOf(
            "❤️" to "heart love red ልብ ፍቅር",
            "🧡" to "heart orange ልብ",
            "💛" to "heart yellow gold ልብ ወርቅ",
            "💚" to "heart green ልብ አረንጓዴ",
            "💙" to "heart blue ልብ ሰማያዊ",
            "💜" to "heart purple ልብ",
            "🖤" to "heart black ልብ",
            "🤍" to "heart white ልብ",
            "🤎" to "heart brown ልብ",
            "💔" to "broken heart ልብ",
            "❣️" to "heart exclamation ልብ",
            "💕" to "two hearts love ልብ ፍቅር",
            "💞" to "revolving hearts ልብ",
            "💓" to "beating heart ልብ",
            "💗" to "growing heart ልብ",
            "💖" to "sparkling heart ልብ",
            "💘" to "heart arrow ልብ",
            "💝" to "heart ribbon gift ልብ ስጦታ",
            "💋" to "kiss lips",
            "💯" to "100 perfect",
            "🔥" to "fire hot lit እሳት",
            "✨" to "sparkle star ብልጭታ",
            "💥" to "boom",
            "💫" to "dizzy star",
            "💤" to "sleep zzz እንቅልፍ",
            "💬" to "speech bubble"
        )
        hearts.forEach { (g, k) -> list.addUnique(seen, g, EmojiCategory.SMILEYS, k) }
        return list
    }

    private fun buildPeople(seen: MutableSet<String>): List<EmojiEntry> {
        val list = ArrayList<EmojiEntry>(1600)
        val gesturePoints = listOf(
            0x1F44B, 0x1F91A, 0x1F590, 0x270B, 0x1F596, 0x1F44C, 0x1F90C, 0x1F90F,
            0x270C, 0x1F91E, 0x1FAF0, 0x1F91F, 0x1F918, 0x1F919, 0x1F448, 0x1F449,
            0x1F446, 0x1F595, 0x1F447, 0x261D, 0x1FAF5, 0x1F44D, 0x1F44E, 0x270A,
            0x1F44A, 0x1F91B, 0x1F91C, 0x1F44F, 0x1F64C, 0x1FAF6, 0x1F450, 0x1F932,
            0x1F91D, 0x1F64F, 0x270D, 0x1F485, 0x1F933, 0x1F4AA, 0x1F9B5, 0x1F9B6,
            0x1F442, 0x1F9BB, 0x1F443
        )
        val personPoints = listOf(
            0x1F476, 0x1F9D2, 0x1F466, 0x1F467, 0x1F9D1, 0x1F471, 0x1F468, 0x1F9D4,
            0x1F469, 0x1F9D3, 0x1F474, 0x1F475, 0x1F64D, 0x1F64E, 0x1F645, 0x1F646,
            0x1F481, 0x1F64B, 0x1F9CF, 0x1F647, 0x1F926, 0x1F937, 0x1F46E, 0x1F575,
            0x1F482, 0x1F977, 0x1F477, 0x1FAC5, 0x1F934, 0x1F478, 0x1F473, 0x1F472,
            0x1F9D5, 0x1F935, 0x1F470, 0x1F930, 0x1FAC3, 0x1FAC4, 0x1F931, 0x1F47C,
            0x1F385, 0x1F936, 0x1F9B8, 0x1F9B9, 0x1F9D9, 0x1F9DA, 0x1F9DB, 0x1F9DC,
            0x1F9DD, 0x1F486, 0x1F487, 0x1F6B6, 0x1F9CD, 0x1F9CE, 0x1F3C3, 0x1F483,
            0x1F57A, 0x1F9D6, 0x1F9D7, 0x1F3C7, 0x1F3C2, 0x1F3CC, 0x1F3C4, 0x1F6A3,
            0x1F3CA, 0x1F3CB, 0x1F6B4, 0x1F6B5, 0x1F938, 0x1F93D, 0x1F93E, 0x1F939,
            0x1F9D8, 0x1F6C0, 0x1F6CC
        )

        val professions = listOf(
            0x2695, 0x1F393, 0x1F3EB, 0x2696, 0x1F33E, 0x1F373, 0x1F527, 0x1F3ED,
            0x1F4BC, 0x1F52C, 0x1F4BB, 0x1F3A4, 0x1F3A8, 0x2708, 0x1F680, 0x1F692
        )
        val adults = listOf(0x1F468, 0x1F469, 0x1F9D1)
        val roles = listOf("\uD83D\uDC69", "\uD83E\uDDD1", "\uD83D\uDC68")

        // Group by skin tone so adjacent emojis are always completely distinct (never 6 identical hands in a row)
        for (tone in skinTones) {
            for (code in gesturePoints + personPoints) {
                list.addUnique(
                    seen,
                    "${cp(code)}$tone",
                    EmojiCategory.PEOPLE,
                    "hand person people gesture pray wave እጅ ሰው ጸሎት"
                )
            }
            for (adult in adults) {
                for (prof in professions) {
                    val seq = "${cp(adult)}$tone\u200D${cp(prof)}\uFE0F"
                    list.addUnique(seen, seq, EmojiCategory.PEOPLE, "job work profession person ሥራ ሰው")
                }
            }
        }

        // Couples & handholding grouped cleanly by tone pair
        for (t1 in skinTones) {
            for (t2 in skinTones) {
                for (r1 in roles) {
                    for (r2 in roles) {
                        list.addUnique(
                            seen,
                            "$r1$t1\u200D\uD83E\uDD1D\u200D$r2$t2",
                            EmojiCategory.PEOPLE,
                            "couple hands friend ጓደኛ"
                        )
                        list.addUnique(
                            seen,
                            "$r1$t1\u200D\u2764\uFE0F\u200D$r2$t2",
                            EmojiCategory.PEOPLE,
                            "couple love heart ፍቅር"
                        )
                    }
                }
            }
        }
        return list
    }

    private fun buildCelebration(seen: MutableSet<String>): List<EmojiEntry> {
        val list = ArrayList<EmojiEntry>(250)
        list.addRangeUnique(seen, 0x1F380, 0x1F3CF, EmojiCategory.CELEBRATION, "party gift celebration sport holiday በዓል ስጦታ")
        list.addRangeUnique(seen, 0x1F940, 0x1F94F, EmojiCategory.CELEBRATION, "award medal sport trophy ዋንጫ")
        list.addRangeUnique(seen, 0x1F3A0, 0x1F3BF, EmojiCategory.CELEBRATION, "music art game movie ሙዚቃ ጨዋታ")
        return list
    }

    private fun buildFood(seen: MutableSet<String>): List<EmojiEntry> {
        val list = ArrayList<EmojiEntry>(250)
        list.addRangeUnique(seen, 0x1F32D, 0x1F37F, EmojiCategory.FOOD, "food drink coffee fruit cake meal ምግብ ቡና ፍራፍሬ")
        list.addRangeUnique(seen, 0x1F950, 0x1F96F, EmojiCategory.FOOD, "food bread salad cup meal ምግብ")
        list.addRangeUnique(seen, 0x1FAD0, 0x1FAD9, EmojiCategory.FOOD, "food drink tea olive ሻይ")
        return list
    }

    private fun buildTravel(seen: MutableSet<String>): List<EmojiEntry> {
        val list = ArrayList<EmojiEntry>(250)
        list.addRangeUnique(seen, 0x1F3D4, 0x1F3F0, EmojiCategory.TRAVEL, "house city mountain beach building ከተማ ቤት")
        list.addRangeUnique(seen, 0x1F680, 0x1F6C5, EmojiCategory.TRAVEL, "car plane train rocket travel መኪና አውሮፕላን")
        list.addRangeUnique(seen, 0x1F30D, 0x1F320, EmojiCategory.TRAVEL, "earth moon sun star weather ዓለም ጸሐይ ኮከብ")
        return list
    }

    private fun buildAnimals(seen: MutableSet<String>): List<EmojiEntry> {
        val list = ArrayList<EmojiEntry>(300)
        list.addRangeUnique(seen, 0x1F400, 0x1F43E, EmojiCategory.ANIMALS, "animal lion dog cat bird fish አንበሳ እንስሳ")
        list.addRangeUnique(seen, 0x1F980, 0x1F9AE, EmojiCategory.ANIMALS, "lion eagle animal nature አንበሳ ንስር")
        list.addRangeUnique(seen, 0x1FAB0, 0x1FABD, EmojiCategory.ANIMALS, "nature flower bird leaf አበባ")
        list.addRangeUnique(seen, 0x1F330, 0x1F343, EmojiCategory.ANIMALS, "tree flower plant rose አበባ ዛፍ")
        return list
    }

    private fun buildObjects(seen: MutableSet<String>): List<EmojiEntry> {
        val list = ArrayList<EmojiEntry>(1200)
        list.addRangeUnique(seen, 0x1F4BB, 0x1F567, EmojiCategory.OBJECTS, "phone book money pen clock tech symbol ስልክ መጽሐፍ ገንዘብ ሰዓት")
        list.addRangeUnique(seen, 0x1F9E0, 0x1F9FF, EmojiCategory.OBJECTS, "gift magnet heart puzzle")
        list.addRangeUnique(seen, 0x1FA70, 0x1FAAC, EmojiCategory.OBJECTS, "tool art heart mirror")
        list.addRangeUnique(seen, 0x1F7E0, 0x1F7EB, EmojiCategory.OBJECTS, "circle square color shape ክብ ቀለም")
        list.addRangeUnique(seen, 0x2600, 0x26FF, EmojiCategory.OBJECTS, "symbol sun star heart music chess ምልክት")
        list.addRangeUnique(seen, 0x2700, 0x27BF, EmojiCategory.OBJECTS, "dingbat star check cross sparkle ምልክት")
        list.addRangeUnique(seen, 0x2B00, 0x2B59, EmojiCategory.OBJECTS, "arrow star circle square ቀስት ኮከብ")
        listOf("0️⃣", "1️⃣", "2️⃣", "3️⃣", "4️⃣", "5️⃣", "6️⃣", "7️⃣", "8️⃣", "9️⃣", "#️⃣", "*️⃣").forEach {
            list.addUnique(seen, it, EmojiCategory.OBJECTS, "number keycap digit ቁጥር")
        }
        val ethiopic = listOf(
            "።", "፣", "፤", "፥", "፦", "፧", "፨",
            "፩", "፪", "፫", "፬", "፭", "፮", "፯", "፰", "፱", "፲",
            "፳", "፴", "፵", "፶", "፷", "፸", "፹", "፺", "፻", "፼",
            "❖", "༺", "༻", "✿", "【", "】", "《", "》", "❥", "ღ", "◈"
        )
        ethiopic.forEach { list.addUnique(seen, it, EmojiCategory.OBJECTS, "geez ethiopic symbol ግዕዝ ምልክት") }
        return list
    }

    private fun buildFlags(seen: MutableSet<String>): List<EmojiEntry> {
        val list = ArrayList<EmojiEntry>(300)

        fun codeToFlag(countryCode: String): String {
            val a = countryCode[0] - 'A'
            val b = countryCode[1] - 'A'
            return "${cp(0x1F1E6 + a)}${cp(0x1F1E6 + b)}"
        }

        val amharicCountryKeywords = mapOf(
            "ET" to "ethiopia ኢትዮጵያ",
            "ER" to "eritrea ኤርትራ",
            "KE" to "kenya ኬንያ",
            "DJ" to "djibouti ጅቡቲ",
            "SO" to "somalia ሶማሊያ",
            "SD" to "sudan ሱዳን",
            "SS" to "south sudan ደቡብ ሱዳን",
            "UG" to "uganda ኡጋንዳ",
            "TZ" to "tanzania ታንዛኒያ",
            "RW" to "rwanda ሩዋንዳ",
            "EG" to "egypt ግብጽ",
            "ZA" to "south africa ደቡብ አፍሪካ",
            "NG" to "nigeria ናይጄሪያ",
            "GH" to "ghana ጋና",
            "MA" to "morocco ሞሮኮ",
            "US" to "usa united states america አሜሪካ",
            "GB" to "uk united kingdom britain england እንግሊዝ",
            "CA" to "canada ካናዳ",
            "DE" to "germany ጀርመን",
            "FR" to "france ፈረንሳይ",
            "IT" to "italy ጣሊያን",
            "ES" to "spain ስፔን",
            "PT" to "portugal ፖርቱጋል",
            "NL" to "netherlands holland ሆላንድ",
            "BE" to "belgium ቤልጂየም",
            "CH" to "switzerland ስዊዘርላንድ",
            "SE" to "sweden ስዊድን",
            "NO" to "norway ኖርዌይ",
            "DK" to "denmark ዴንማርክ",
            "SA" to "saudi arabia ሳውዲ",
            "AE" to "uae dubai emirates ዱባይ ኢሚሬትስ",
            "QA" to "qatar ኳታር",
            "KW" to "kuwait ኩዌት",
            "IL" to "israel እስራኤል",
            "PS" to "palestine ፍልስጤም",
            "TR" to "turkey turkiye ቱርክ",
            "RU" to "russia ሩሲያ",
            "UA" to "ukraine ዩክሬን",
            "CN" to "china ቻይና",
            "JP" to "japan ጃፓን",
            "KR" to "south korea ኮሪያ",
            "IN" to "india ህንድ",
            "PK" to "pakistan ፓኪስታን",
            "BR" to "brazil ብራዚል",
            "AR" to "argentina አርጀንቲና",
            "MX" to "mexico ሜክሲኮ",
            "AU" to "australia አውስትራሊያ",
            "NZ" to "new zealand ኒውዚላንድ",
            "EU" to "european union europe አውሮፓ",
            "UN" to "united nations un ተመድ",
            "XK" to "kosovo ኮሶቮ"
        )

        val priorityCodes = listOf(
            "ET", "ER", "KE", "DJ", "SO", "SD", "SS", "UG", "TZ", "RW",
            "EG", "ZA", "NG", "GH", "MA", "US", "GB", "CA", "DE", "FR",
            "IT", "ES", "SE", "NO", "SA", "AE", "QA", "TR", "IL", "CN",
            "JP", "KR", "IN", "BR", "AR", "AU", "RU", "UA"
        )

        priorityCodes.forEach { code ->
            val displayName = runCatching {
                java.util.Locale("", code).getDisplayCountry(java.util.Locale.ENGLISH)
            }.getOrDefault(code)
            val extra = amharicCountryKeywords[code].orEmpty()
            list.addUnique(
                seen,
                codeToFlag(code),
                EmojiCategory.FLAGS,
                "flag country world $code ${displayName.lowercase()} $extra ባንዲራ ሀገር"
            )
        }

        val allIsoCodes = (java.util.Locale.getISOCountries().toList() +
            listOf("EU", "UN", "XK", "TW", "HK", "MO", "PS", "AQ", "EH"))
            .map { it.uppercase(java.util.Locale.US) }
            .filter { it.length == 2 && it[0] in 'A'..'Z' && it[1] in 'A'..'Z' }
            .distinct()
            .sortedBy { code ->
                runCatching {
                    java.util.Locale("", code).getDisplayCountry(java.util.Locale.ENGLISH)
                }.getOrDefault(code)
            }

        allIsoCodes.forEach { code ->
            val displayName = when (code) {
                "EU" -> "European Union"
                "UN" -> "United Nations"
                "XK" -> "Kosovo"
                else -> runCatching {
                    java.util.Locale("", code).getDisplayCountry(java.util.Locale.ENGLISH)
                }.getOrDefault(code)
            }
            val extra = amharicCountryKeywords[code].orEmpty()
            list.addUnique(
                seen,
                codeToFlag(code),
                EmojiCategory.FLAGS,
                "flag country world $code ${displayName.lowercase()} $extra ባንዲራ ሀገር"
            )
        }

        val subdivisionAndSpecialFlags = listOf(
            "🏴󠁧󠁢󠁥󠁮󠁧󠁿" to "england uk britain",
            "🏴󠁧󠁢󠁳󠁣󠁴󠁿" to "scotland uk britain",
            "🏴󠁧󠁢󠁷󠁬󠁳󠁿" to "wales uk britain",
            "🏁" to "checkered finish racing",
            "🚩" to "triangular red flag",
            "🎌" to "crossed flags",
            "🏴" to "black flag",
            "🏳️" to "white flag",
            "🏳️‍🌈" to "rainbow pride flag",
            "🏴‍☠️" to "pirate flag"
        )
        subdivisionAndSpecialFlags.forEach { (flag, kw) ->
            list.addUnique(seen, flag, EmojiCategory.FLAGS, "flag world $kw ባንዲራ")
        }

        return list
    }

    private fun buildCombos(seen: MutableSet<String>): List<EmojiEntry> {
        val palette = listOf(
            "😀", "😂", "🤣", "🥹", "😍", "🤩", "😘", "😊", "😇", "🥳",
            "😎", "🤔", "🤯", "🥺", "🙏", "❤️", "💛", "💚", "💙", "💜",
            "💖", "💕", "🔥", "✨", "🌟", "💫", "⚡", "👑", "🦁", "🇪🇹",
            "☕", "🌹", "🌺", "🎉", "🎊", "🏆", "💎", "🕊️", "☀️", "🌙",
            "👍", "👏", "🙌", "🤝", "💪", "🫶", "💯", "🎵", "🎶", "📚",
            "🖋️", "✈️", "🌍", "🌈", "🍀", "🎂", "🍰", "🥂", "🎯", "🚀",
            "🦋", "🌻", "🍓", "🍯", "🔮", "🥇", "🎖️", "❤️‍🔥", "💐", "🧸",
            "🎀", "🎈", "🎇", "🎆", "🤍", "🖤", "🧡", "💞", "💓", "💗",
            "💘", "💝", "💋", "🌸", "🌼", "🌷", "🌿", "🤗", "😜", "🫡",
            "🌊", "🎁", "💎", "🍀"
        ).distinct()
        val n = palette.size
        val list = ArrayList<EmojiEntry>(n * (n - 1))
        // Rotate by offset so every combo has two DIFFERENT emojis and adjacent cells never repeat
        for (offset in 1 until n) {
            for (i in 0 until n) {
                val first = palette[i]
                val second = palette[(i + offset) % n]
                list.addUnique(
                    seen,
                    "$first$second",
                    EmojiCategory.COMBOS,
                    "combo reaction duo love fire ethiopia lion ጥምረት"
                )
            }
        }
        return list
    }

    val kaomojiList: List<String> = listOf(
        ":-)", ":-D", ";-)", ":-(", ":-P", ":-O", ":-/", ":-*", "XD", "<3",
        "¯\\_(ツ)_/¯", "(^_^)", "(^‿^)", "(✿◠‿◠)", "(◕‿◕)", "(≧▽≦)", "(☆▽☆)",
        "(✧ω✧)", "(❤️ ω ❤️)", "(♡˙︶˙♡)", "(っ◔◡◔)っ ♥", "⊂((・▽・))⊃", "(づ￣ ³￣)づ",
        "(☞ﾟヮﾟ)☞", "☜(ﾟヮﾟ☜)", "(ง •̀_•́)ง", "(╯°□°）╯︵ ┻━┻", "┬─┬ノ( º _ ºノ)",
        "(•_•)", "( •_•)>⌐■-■", "(⌐■_■)", "(ಥ﹏ಥ)", "(T_T)", "(；一_一)", "(¬_¬)",
        "(￣▽￣)ノ", "ヾ(＾-＾)ノ", "(ﾉ◕ヮ◕)ﾉ*:･ﾟ✧", "☆*:.｡.o(≧▽≦)o.｡.:*☆",
        "ʕ•ᴥ•ʔ", "(=^･ω･^=)", "ฅ^•ﻌ•^ฅ", "(ᵔᴥᵔ)", "(❁´◡`❁)", "(｡◕‿◕｡)",
        "(◠‿◠✿)", "(●'◡'●)", "(*^▽^*)", "(o^▽^o)", "(^人^)", "(￣^￣)ゞ", "(>_<)"
    ).distinct()

    val byCategory: Map<EmojiCategory, List<EmojiEntry>> by lazy {
        val seen = HashSet<String>(14000)
        mapOf(
            EmojiCategory.SMILEYS to buildSmileys(seen),
            EmojiCategory.PEOPLE to buildPeople(seen),
            EmojiCategory.CELEBRATION to buildCelebration(seen),
            EmojiCategory.FOOD to buildFood(seen),
            EmojiCategory.TRAVEL to buildTravel(seen),
            EmojiCategory.ANIMALS to buildAnimals(seen),
            EmojiCategory.OBJECTS to buildObjects(seen),
            EmojiCategory.FLAGS to buildFlags(seen),
            EmojiCategory.COMBOS to buildCombos(seen)
        )
    }

    val allEntries: List<EmojiEntry> by lazy {
        byCategory.values.flatten()
    }

    val totalCount: Int by lazy {
        allEntries.size + kaomojiList.size
    }

    fun search(query: String, limit: Int = 240): List<EmojiEntry> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        return allEntries.asSequence()
            .filter { it.keywords.contains(q) || it.glyph.contains(q) }
            .take(limit)
            .toList()
    }
}
