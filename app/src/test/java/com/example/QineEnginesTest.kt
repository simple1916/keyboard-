package com.example

import com.example.data.DictionarySeedData
import com.example.engine.AmharicTransliterator
import com.example.engine.ContentSafetyFilter
import com.example.engine.CtrlShortcutEngine
import com.example.engine.EmojiCatalog
import com.example.engine.EmojiCategory
import com.example.engine.GoogleTranslateClient
import com.example.engine.UnicodeStyleEngine
import com.example.model.TextDecorationStyle
import com.example.model.UnicodeFontStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QineEnginesTest {

    @Test
    fun amharicTransliterator_convertsLatinToGeezAccurately() {
        assertEquals("ሰላም", AmharicTransliterator.transliterate("selam"))
        assertEquals("ሰላም", AmharicTransliterator.transliterate("Selam"))
        assertEquals("ስ", AmharicTransliterator.transliterate("S"))
        assertEquals("ጸሀይ", AmharicTransliterator.transliterate("tsehey"))
        assertEquals("ጸሃይ", AmharicTransliterator.transliterate("tsehay"))
        assertEquals("ጸሐይ", AmharicTransliterator.transliterate("tsehhey"))
        assertEquals("ጥያቄ", AmharicTransliterator.transliterate("xyaqie"))
        assertEquals("መልስ", AmharicTransliterator.transliterate("mels"))
        assertEquals("ቡና", AmharicTransliterator.transliterate("buna"))
        assertEquals("ቅኔ", AmharicTransliterator.transliterate("qnie"))
    }

    @Test
    fun amharicTransliterator_generatesAllSevenOrdersAndWaForm() {
        val orders = AmharicTransliterator.getFidelOrders('ለ')
        assertEquals(listOf("ለ", "ሉ", "ሊ", "ላ", "ሌ", "ል", "ሎ", "ሏ"), orders)
    }

    @Test
    fun unicodeStyleEngine_stylesLatinAndDecoratesAmharic() {
        val boldLion = UnicodeStyleEngine.styleText("Lion", UnicodeFontStyle.BOLD_SERIF)
        assertEquals("𝐋𝐢𝐨𝐧", boldLion)
        assertEquals("Lion", UnicodeStyleEngine.normalizeToPlain(boldLion))

        val boldItalicWow = UnicodeStyleEngine.styleText("wow", UnicodeFontStyle.BOLD_ITALIC)
        assertEquals("wow", UnicodeStyleEngine.normalizeToPlain(boldItalicWow))

        val circled = UnicodeStyleEngine.styleText("selam", UnicodeFontStyle.CIRCLED)
        assertEquals("ⓢⓔⓛⓐⓜ", circled)

        val decorated = UnicodeStyleEngine.styleText(
            "ሰላም",
            UnicodeFontStyle.NORMAL,
            TextDecorationStyle.SPARKLES
        )
        assertEquals("✨ ሰላም ✨", decorated)
        assertEquals("ሰላም", UnicodeStyleEngine.normalizeToPlain(decorated))

        val negSquared = UnicodeStyleEngine.styleText("AB", UnicodeFontStyle.NEGATIVE_SQUARED)
        assertEquals("🅰🅱", negSquared)
    }

    @Test
    fun emojiCatalog_exceedsTenThousandItemsAndIncludesAllWorldFlags() {
        assertTrue(EmojiCatalog.totalCount >= 10_000)
        val normalized = EmojiCatalog.allEntries.map { it.glyph.replace("\uFE0F", "") }
        assertEquals(EmojiCatalog.allEntries.size, normalized.distinct().size)
        assertTrue(EmojiCatalog.search("lion").isNotEmpty())
        assertTrue(EmojiCatalog.search("ethiopia").any { it.glyph == "🇪🇹" })
        assertTrue(EmojiCatalog.search("brazil").any { it.glyph == "🇧🇷" })
        assertTrue(EmojiCatalog.search("japan").any { it.glyph == "🇯🇵" })

        val flags = EmojiCatalog.byCategory[EmojiCategory.FLAGS].orEmpty()
        assertTrue(flags.size >= 245)
        assertTrue(flags.any { it.glyph == "🇪🇹" })
        assertTrue(flags.any { it.glyph == "🇿🇦" })
        assertTrue(flags.any { it.glyph == "🇦🇺" })
        assertFalse(flags.any { it.glyph == "🇦🇦" })
        assertFalse(flags.any { it.glyph == "🇿🇿" })
    }

    @Test
    fun ctrlShortcutEngine_coversAllLettersAToZ() {
        assertEquals(26, CtrlShortcutEngine.allShortcuts.size)
        assertEquals(('A'..'Z').toSet(), CtrlShortcutEngine.allShortcuts.map { it.letter }.toSet())
        val saveSpec = CtrlShortcutEngine.describe('s')
        assertEquals("Ctrl+S", saveSpec?.badge)
        assertEquals("Save", saveSpec?.englishTitle)
    }

    @Test
    fun contentSafetyFilter_blocksExplicitTermsAndAllowsNormalWords() {
        assertTrue(ContentSafetyFilter.isBlocked("xnxx"))
        assertTrue(ContentSafetyFilter.isBlocked("xvideo"))
        assertTrue(ContentSafetyFilter.isBlocked("xvideos.com"))
        assertTrue(ContentSafetyFilter.isBlocked("xxx"))
        assertTrue(ContentSafetyFilter.isBlocked("PORNHUB"))
        assertFalse(ContentSafetyFilter.isBlocked("Lion"))
        assertFalse(ContentSafetyFilter.isBlocked("selam"))
        assertFalse(ContentSafetyFilter.isBlocked("nagaa"))
        assertFalse(ContentSafetyFilter.isBlocked("ሰላም"))
    }

    @Test
    fun googleTranslateClient_parsesMultiEndpointResponses() {
        val sampleJson = """[[["ሰላም ","hello ",null,null,10],["ዓለም","world",null,null,10]],null,"en"]"""
        assertEquals("ሰላም ዓለም", GoogleTranslateClient.parseTranslateResponse(sampleJson))

        val clients5Json = """[["ሰላም ዓለም","en"]]"""
        assertEquals("ሰላም ዓለም", GoogleTranslateClient.parseTranslateResponse(clients5Json))

        val myMemoryJson = """{"responseData":{"translatedText":"ሰላም"},"responseStatus":200}"""
        assertEquals("ሰላም", GoogleTranslateClient.parseMyMemoryResponse(myMemoryJson))
    }

    @Test
    fun dictionarySeedData_containsRichTriLingualWordsIncludingLion() {
        val seeds = DictionarySeedData.buildSeedWords()
        assertTrue(seeds.size >= DictionarySeedData.EXPECTED_MIN_SEED_WORDS)
        assertTrue(seeds.any { it.languageCode == "en" && it.word == "Lion" && it.searchKey.startsWith("li") })
        assertTrue(seeds.any { it.languageCode == "om" && it.word == "nagaa" })
        assertTrue(seeds.any { it.languageCode == "am" && it.word == "ሰላም" && it.searchKey == "selam" })
    }
}
