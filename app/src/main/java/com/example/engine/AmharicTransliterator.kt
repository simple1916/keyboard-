package com.example.engine

/**
 * High-accuracy Amharic Ge'ez phonetic transliterator and 7-order Fidel builder.
 * Supports real-time conversion of Latin input (e.g. "selam", "xiyake", "kemeseatachiin",
 * "endemin", "ethiopia") into clean Ethiopic Fidel, plus candidate variants for dictionary matching.
 */
object AmharicTransliterator {

    // Base Ge'ez codepoints (order 0 = ግዕዝ, +1 ካዕብ, +2 ሣልስ, +3 ራብዕ, +4 ኃምስ, +5 ሳድስ, +6 ሳብዕ)
    private val consonantBase = linkedMapOf(
        "sh" to 0x1238, // ሸ
        "ch" to 0x1278, // ቸ
        "gn" to 0x1298, // ኘ
        "ny" to 0x1298, // ኘ
        "zh" to 0x12E0, // ዠ
        "ts" to 0x1338, // ጸ
        "tz" to 0x1340, // ፀ
        "ph" to 0x1330, // ጰ
        "hh" to 0x1210, // ሐ
        "kh" to 0x1280, // ኀ
        "h" to 0x1200,  // ሀ
        "l" to 0x1208,  // ለ
        "H" to 0x1210,  // ሐ
        "m" to 0x1218,  // መ
        "s" to 0x1230,  // ሰ
        "r" to 0x1228,  // ረ
        "q" to 0x1240,  // ቀ
        "b" to 0x1260,  // በ
        "v" to 0x1268,  // ቨ
        "t" to 0x1270,  // ተ
        "c" to 0x1278,  // ቸ
        "C" to 0x1328,  // ጨ
        "n" to 0x1290,  // ነ
        "k" to 0x12A8,  // ከ
        "w" to 0x12C8,  // ወ
        "z" to 0x12D8,  // ዘ
        "y" to 0x12E8,  // የ
        "d" to 0x12F0,  // ደ
        "j" to 0x1300,  // ጀ
        "g" to 0x1308,  // ገ
        "T" to 0x1320,  // ጠ
        "x" to 0x1320,  // ጠ (popular Ethio-Latin convention e.g. xiyake -> ጥያቄ)
        "X" to 0x1320,  // ጠ
        "P" to 0x1330,  // ጰ
        "S" to 0x1338,  // ጸ
        "f" to 0x1348,  // ፈ
        "p" to 0x1350   // ፐ
    )

    // Labialized (-wa / -ua) common forms
    private val waForms = mapOf(
        0x1208 to "ሏ", 0x1210 to "ሗ", 0x1218 to "ሟ", 0x1228 to "ሯ",
        0x1230 to "ሷ", 0x1238 to "ሿ", 0x1240 to "ቋ", 0x1260 to "ቧ",
        0x1268 to "ቯ", 0x1270 to "ቷ", 0x1278 to "ቿ", 0x1290 to "ኗ",
        0x1298 to "ኟ", 0x12A8 to "ኳ", 0x12D8 to "ዟ", 0x12E0 to "ዧ",
        0x12F0 to "ዷ", 0x1300 to "ጇ", 0x1308 to "ጓ", 0x1320 to "ጧ",
        0x1328 to "ጯ", 0x1338 to "ጿ", 0x1348 to "ፏ"
    )

    // Independent vowel series (አ ኡ ኢ ኣ ኤ እ ኦ)
    private fun independentVowel(vowel: String): String {
        return when (vowel) {
            "a" -> "አ"
            "u", "uu" -> "ኡ"
            "i", "ii" -> "ኢ"
            "aa" -> "ኣ"
            "E", "ee", "ie" -> "ኤ"
            "e" -> "እ"
            "o", "oo" -> "ኦ"
            else -> "እ"
        }
    }

    /**
     * Converts a Latin phonetic buffer into high-quality Amharic Ge'ez text.
     */
    fun transliterate(rawLatin: String): String {
        if (rawLatin.isEmpty()) return ""
        val sb = StringBuilder()
        var i = 0
        val n = rawLatin.length

        while (i < n) {
            val ch = rawLatin[i]
            if (!ch.isLetter()) {
                sb.append(ch)
                i++
                continue
            }

            // Check two-char consonant digraphs first
            val two = if (i + 1 < n) rawLatin.substring(i, i + 2).lowercase() else ""
            val one = rawLatin.substring(i, i + 1)

            val matchedConsonant: Pair<String, Int>? = when {
                two in consonantBase -> two to consonantBase[two]!!
                one in consonantBase -> one to consonantBase[one]!!
                one.lowercase() in consonantBase -> one.lowercase() to consonantBase[one.lowercase()]!!
                else -> null
            }

            if (matchedConsonant != null) {
                val (cKey, baseCode) = matchedConsonant
                i += cKey.length

                // Check for labialized 'wa' / 'ua'
                if (i + 1 < n && (rawLatin.substring(i, i + 2).equals("wa", ignoreCase = true) ||
                            rawLatin.substring(i, i + 2).equals("ua", ignoreCase = true)) &&
                    baseCode in waForms
                ) {
                    sb.append(waForms[baseCode])
                    i += 2
                    continue
                }

                // Check following vowel(s)
                if (i < n && isVowel(rawLatin[i])) {
                    val vTwo = if (i + 1 < n) rawLatin.substring(i, i + 2) else ""
                    val (order, consumed) = when {
                        vTwo.equals("ie", ignoreCase = true) -> 4 to 2
                        vTwo.equals("ee", ignoreCase = true) -> 4 to 2
                        vTwo.equals("aa", ignoreCase = true) -> 3 to 2
                        vTwo.equals("ii", ignoreCase = true) -> 2 to 2
                        vTwo.equals("uu", ignoreCase = true) -> 1 to 2
                        vTwo.equals("oo", ignoreCase = true) -> 6 to 2
                        rawLatin[i] == 'E' -> 4 to 1
                        rawLatin[i].lowercaseChar() == 'e' -> 0 to 1
                        rawLatin[i].lowercaseChar() == 'u' -> 1 to 1
                        rawLatin[i].lowercaseChar() == 'i' -> 2 to 1
                        rawLatin[i].lowercaseChar() == 'a' -> 3 to 1
                        rawLatin[i].lowercaseChar() == 'o' -> 6 to 1
                        else -> 5 to 0
                    }
                    sb.append((baseCode + order).toChar())
                    i += consumed
                } else {
                    // Consonant without vowel -> 6th order (ሳድስ)
                    // Handle gemination (doubled consonant like "ll", "mm", "tt") cleanly
                    if (i < n && rawLatin.substring(i).startsWith(cKey, ignoreCase = true) &&
                        cKey.length == 1
                    ) {
                        // Skip duplicate consonant sound unless vowel follows, let next iteration emit once
                        val afterDup = i + 1
                        if (afterDup < n && isVowel(rawLatin[afterDup])) {
                            // Geminated consonant before vowel: emit sadis only if distinct, otherwise single syllable
                            continue
                        }
                    }
                    sb.append((baseCode + 5).toChar())
                }
            } else if (isVowel(ch)) {
                val vTwo = if (i + 1 < n) rawLatin.substring(i, i + 2) else ""
                when {
                    vTwo.equals("ie", ignoreCase = true) || vTwo.equals("ee", ignoreCase = true) -> {
                        sb.append("ኤ")
                        i += 2
                    }
                    vTwo.equals("aa", ignoreCase = true) -> {
                        sb.append("ኣ")
                        i += 2
                    }
                    vTwo.equals("ii", ignoreCase = true) -> {
                        sb.append("ኢ")
                        i += 2
                    }
                    vTwo.equals("uu", ignoreCase = true) -> {
                        sb.append("ኡ")
                        i += 2
                    }
                    vTwo.equals("oo", ignoreCase = true) -> {
                        sb.append("ኦ")
                        i += 2
                    }
                    else -> {
                        sb.append(independentVowel(rawLatin.substring(i, i + 1)))
                        i += 1
                    }
                }
            } else {
                sb.append(ch)
                i++
            }
        }
        return sb.toString()
    }

    /**
     * Generates all 7 Ge'ez orders + optional labialized 'wa' form for a base consonant character.
     */
    fun getFidelOrders(baseChar: Char): List<String> {
        val code = baseChar.code
        val list = mutableListOf<String>()
        for (order in 0..6) {
            list.add((code + order).toChar().toString())
        }
        waForms[code]?.let { list.add(it) }
        return list
    }

    /**
     * Direct Fidel base characters arranged ergonomically for fast typing.
     */
    val directFidelRows: List<List<Char>> = listOf(
        listOf('ሀ', 'ለ', 'ሐ', 'መ', 'ሠ', 'ረ', 'ሰ', 'ሸ', 'ቀ', 'በ'),
        listOf('ተ', 'ቸ', 'ኀ', 'ነ', 'ኘ', 'አ', 'ከ', 'ኸ', 'ወ', 'ዐ'),
        listOf('ዘ', 'ዠ', 'የ', 'ደ', 'ጀ', 'ገ', 'ጠ', 'ጨ', 'ጰ', 'ጸ', 'ፈ', 'ፐ')
    )

    private fun isVowel(c: Char): Boolean =
        c.lowercaseChar() in charArrayOf('a', 'e', 'i', 'o', 'u')
}
