package com.example.engine

import com.example.model.TextDecorationStyle
import com.example.model.UnicodeFontStyle
import java.text.Normalizer

object UnicodeStyleEngine {

    private val combiningMarksRegex = Regex("\\p{Mn}+")

    /**
     * Converts styled mathematical/fullwidth/circled Unicode characters back to plain text
     * while preserving Ethiopic, Latin, digits, and punctuation.
     */
    fun normalizeToPlain(input: String): String {
        if (input.isEmpty()) return ""
        val withoutBrackets = input
            .removePrefix("✨ ").removeSuffix(" ✨")
            .removePrefix("★ ").removeSuffix(" ★")
            .removePrefix("❦ ").removeSuffix(" ❦")
            .removePrefix("『").removeSuffix("』")
            .removePrefix("【").removeSuffix("】")
            .removePrefix("꧁").removeSuffix("꧂")
        val normalized = Normalizer.normalize(withoutBrackets, Normalizer.Form.NFKC)
        return combiningMarksRegex.replace(normalized, "")
    }

    private val smallCapsMap = mapOf(
        'a' to 'ᴀ', 'b' to 'ʙ', 'c' to 'ᴄ', 'd' to 'ᴅ', 'e' to 'ᴇ',
        'f' to 'ꜰ', 'g' to 'ɢ', 'h' to 'ʜ', 'i' to 'ɪ', 'j' to 'ᴊ',
        'k' to 'ᴋ', 'l' to 'ʟ', 'm' to 'ᴍ', 'n' to 'ɴ', 'o' to 'ᴏ',
        'p' to 'ᴘ', 'q' to 'ǫ', 'r' to 'ʀ', 's' to 'ꜱ', 't' to 'ᴛ',
        'u' to 'ᴜ', 'v' to 'ᴠ', 'w' to 'ᴡ', 'x' to 'x', 'y' to 'ʏ',
        'z' to 'ᴢ'
    )

    private val superscriptMap = mapOf(
        'a' to 'ᵃ', 'b' to 'ᵇ', 'c' to 'ᶜ', 'd' to 'ᵈ', 'e' to 'ᵉ',
        'f' to 'ᶠ', 'g' to 'ᵍ', 'h' to 'ʰ', 'i' to 'ⁱ', 'j' to 'ʲ',
        'k' to 'ᵏ', 'l' to 'ˡ', 'm' to 'ᵐ', 'n' to 'ⁿ', 'o' to 'ᵒ',
        'p' to 'ᵖ', 'q' to 'ᑫ', 'r' to 'ʳ', 's' to 'ˢ', 't' to 'ᵗ',
        'u' to 'ᵘ', 'v' to 'ᵛ', 'w' to 'ʷ', 'x' to 'ˣ', 'y' to 'ʸ',
        'z' to 'ᶻ', '0' to '⁰', '1' to '¹', '2' to '²', '3' to '³',
        '4' to '⁴', '5' to '⁵', '6' to '⁶', '7' to '⁷', '8' to '⁸',
        '9' to '⁹'
    )

    private val invertedMap = mapOf(
        'a' to 'ɐ', 'b' to 'q', 'c' to 'ɔ', 'd' to 'p', 'e' to 'ǝ',
        'f' to 'ɟ', 'g' to 'ƃ', 'h' to 'ɥ', 'i' to 'ᴉ', 'j' to 'ɾ',
        'k' to 'ʞ', 'l' to 'l', 'm' to 'ɯ', 'n' to 'u', 'o' to 'o',
        'p' to 'd', 'q' to 'b', 'r' to 'ɹ', 's' to 's', 't' to 'ʇ',
        'u' to 'n', 'v' to 'ʌ', 'w' to 'ʍ', 'x' to 'x', 'y' to 'ʎ',
        'z' to 'z',
        'A' to '∀', 'B' to 'q', 'C' to 'Ɔ', 'D' to 'p', 'E' to 'Ǝ',
        'F' to 'Ⅎ', 'G' to 'פ', 'H' to 'H', 'I' to 'I', 'J' to 'ſ',
        'K' to 'ʞ', 'L' to '˥', 'M' to 'W', 'N' to 'N', 'O' to 'O',
        'P' to 'Ԁ', 'Q' to 'Q', 'R' to 'ɹ', 'S' to 'S', 'T' to '┴',
        'U' to '∩', 'V' to 'Λ', 'W' to 'M', 'X' to 'X', 'Y' to '⅄',
        'Z' to 'Z'
    )

    private val scriptUpperExceptions = mapOf(
        'B' to "ℬ", 'E' to "ℰ", 'F' to "ℱ", 'H' to "ℋ", 'I' to "ℐ",
        'L' to "ℒ", 'M' to "ℳ", 'R' to "ℛ"
    )

    private val scriptLowerExceptions = mapOf(
        'e' to "ℯ", 'g' to "ℊ", 'o' to "ℴ"
    )

    private val frakturUpperExceptions = mapOf(
        'C' to "ℭ", 'H' to "ℌ", 'I' to "ℑ", 'R' to "ℜ", 'Z' to "ℨ"
    )

    private val doubleStruckUpperExceptions = mapOf(
        'C' to "ℂ", 'H' to "ℍ", 'N' to "ℕ", 'P' to "ℙ",
        'Q' to "ℚ", 'R' to "ℝ", 'Z' to "ℤ"
    )

    private val italicLowerExceptions = mapOf(
        'h' to "ℎ"
    )

    fun styleText(
        input: String,
        fontStyle: UnicodeFontStyle,
        decoration: TextDecorationStyle = TextDecorationStyle.NONE
    ): String {
        val styled = when (fontStyle) {
            UnicodeFontStyle.NORMAL -> input
            UnicodeFontStyle.SPACED_LUXE -> input.toCharArray().joinToString(" ")
            UnicodeFontStyle.INVERTED -> input.reversed().map { invertedMap[it] ?: it }.joinToString("")
            else -> {
                val sb = StringBuilder(input.length * 2)
                for (ch in input) {
                    sb.append(transformChar(ch, fontStyle))
                }
                sb.toString()
            }
        }
        return decorateText(styled, decoration)
    }

    fun decorateText(input: String, decoration: TextDecorationStyle): String {
        if (input.isEmpty() || decoration == TextDecorationStyle.NONE) return input
        val mark = decoration.combiningMark
        val marked = if (mark != null) {
            buildString(input.length * 2) {
                for (ch in input) {
                    append(ch)
                    if (!ch.isWhitespace()) {
                        append(mark)
                    }
                }
            }
        } else {
            input
        }
        return "${decoration.prefix}$marked${decoration.suffix}"
    }

    fun transformChar(ch: Char, style: UnicodeFontStyle): String {
        return when (style) {
            UnicodeFontStyle.NORMAL -> ch.toString()
            UnicodeFontStyle.BOLD_SERIF -> mapAscii(ch, 0x1D400, 0x1D41A, 0x1D7CE)
            UnicodeFontStyle.ITALIC_SERIF -> {
                italicLowerExceptions[ch] ?: mapAscii(ch, 0x1D434, 0x1D44E, null)
            }
            UnicodeFontStyle.BOLD_ITALIC -> mapAscii(ch, 0x1D468, 0x1D482, null)
            UnicodeFontStyle.SANS_REGULAR -> mapAscii(ch, 0x1D5A0, 0x1D5BA, 0x1D7E2)
            UnicodeFontStyle.SANS_BOLD -> mapAscii(ch, 0x1D5D4, 0x1D5EE, 0x1D7EC)
            UnicodeFontStyle.SANS_ITALIC -> mapAscii(ch, 0x1D608, 0x1D622, null)
            UnicodeFontStyle.SANS_BOLD_ITALIC -> mapAscii(ch, 0x1D63C, 0x1D656, null)
            UnicodeFontStyle.SCRIPT -> {
                scriptUpperExceptions[ch]
                    ?: scriptLowerExceptions[ch]
                    ?: mapAscii(ch, 0x1D49C, 0x1D4B6, null)
            }
            UnicodeFontStyle.BOLD_SCRIPT -> mapAscii(ch, 0x1D4D0, 0x1D4EA, null)
            UnicodeFontStyle.FRAKTUR -> {
                frakturUpperExceptions[ch] ?: mapAscii(ch, 0x1D504, 0x1D51E, null)
            }
            UnicodeFontStyle.BOLD_FRAKTUR -> mapAscii(ch, 0x1D56C, 0x1D586, null)
            UnicodeFontStyle.DOUBLE_STRUCK -> {
                doubleStruckUpperExceptions[ch] ?: mapAscii(ch, 0x1D538, 0x1D552, 0x1D7D8)
            }
            UnicodeFontStyle.MONOSPACE -> mapAscii(ch, 0x1D670, 0x1D68A, 0x1D7F6)
            UnicodeFontStyle.SMALL_CAPS -> {
                val lower = ch.lowercaseChar()
                (smallCapsMap[lower] ?: ch).toString()
            }
            UnicodeFontStyle.SUPERSCRIPT -> {
                val lower = ch.lowercaseChar()
                (superscriptMap[lower] ?: ch).toString()
            }
            UnicodeFontStyle.CIRCLED -> {
                when (ch) {
                    in 'A'..'Z' -> String(Character.toChars(0x24B6 + (ch - 'A')))
                    in 'a'..'z' -> String(Character.toChars(0x24D0 + (ch - 'a')))
                    '0' -> "⓪"
                    in '1'..'9' -> String(Character.toChars(0x2460 + (ch - '1')))
                    else -> ch.toString()
                }
            }
            UnicodeFontStyle.NEGATIVE_CIRCLED -> {
                val upper = ch.uppercaseChar()
                if (upper in 'A'..'Z') String(Character.toChars(0x1F150 + (upper - 'A'))) else ch.toString()
            }
            UnicodeFontStyle.SQUARED -> {
                val upper = ch.uppercaseChar()
                if (upper in 'A'..'Z') String(Character.toChars(0x1F130 + (upper - 'A'))) else ch.toString()
            }
            UnicodeFontStyle.NEGATIVE_SQUARED -> {
                val upper = ch.uppercaseChar()
                if (upper in 'A'..'Z') String(Character.toChars(0x1F170 + (upper - 'A'))) else ch.toString()
            }
            UnicodeFontStyle.PARENTHESIZED -> {
                val lower = ch.lowercaseChar()
                when (lower) {
                    in 'a'..'z' -> String(Character.toChars(0x249C + (lower - 'a')))
                    in '1'..'9' -> String(Character.toChars(0x2474 + (lower - '1')))
                    else -> ch.toString()
                }
            }
            UnicodeFontStyle.FULLWIDTH -> {
                when (ch) {
                    in '!'..'~' -> String(Character.toChars(0xFF01 + (ch - '!')))
                    ' ' -> "\u3000"
                    else -> ch.toString()
                }
            }
            UnicodeFontStyle.SPACED_LUXE -> "$ch "
            UnicodeFontStyle.INVERTED -> (invertedMap[ch] ?: ch).toString()
        }
    }

    private fun mapAscii(
        ch: Char,
        upperStart: Int,
        lowerStart: Int,
        digitStart: Int?
    ): String {
        return when (ch) {
            in 'A'..'Z' -> String(Character.toChars(upperStart + (ch - 'A')))
            in 'a'..'z' -> String(Character.toChars(lowerStart + (ch - 'a')))
            in '0'..'9' -> if (digitStart != null) {
                String(Character.toChars(digitStart + (ch - '0')))
            } else {
                ch.toString()
            }
            else -> ch.toString()
        }
    }
}
