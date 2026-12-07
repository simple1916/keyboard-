package com.example

import com.example.data.DictionarySeedData
import com.example.engine.AmharicTransliterator
import com.example.engine.ContentSafetyFilter
import com.example.engine.EmojiCatalog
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

        val circled = UnicodeStyleEngine.styleText("selam", UnicodeFontStyle.CIRCLED)
        assertEquals("ⓢⓔⓛⓐⓜ", circled)

        val decorated = UnicodeStyleEngine.styleText(
            "ሰላም",
            UnicodeFontStyle.NORMAL,
            TextDecorationStyle.SPARKLES
        )
        assertEquals("✨ ሰላም ✨", decorated)

        val negSquared = UnicodeStyleEngine.styleText("AB", UnicodeFontStyle.NEGATIVE_SQUARED)
        assertEquals("🅰🅱", negSquared)
    }

    @Test
    fun emojiCatalog_exceedsTenThousandItemsAndSearchesCorrectly() {
        assertTrue(EmojiCatalog.totalCount >= 10_000)
        val normalized = EmojiCatalog.allEntries.map { it.glyph.replace("\uFE0F", "") }
        assertEquals(EmojiCatalog.allEntries.size, normalized.distinct().size)
        assertTrue(EmojiCatalog.search("lion").isNotEmpty())
        assertTrue(EmojiCatalog.search("ethiopia").any { it.glyph == "🇪🇹" })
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
    fun googleTranslateClient_parsesMultiSegmentResponse() {
        val sampleJson = """[[["ሰላም ","hello ",null,null,10],["ዓለም","world",null,null,10]],null,"en"]"""
        assertEquals("ሰላም ዓለም", GoogleTranslateClient.parseTranslateResponse(sampleJson))
    }

    @Test
    fun dictionarySeedData_containsRichTriLingualWordsIncludingLion() {
        val seeds = DictionarySeedData.buildSeedWords()
        assertTrue(seeds.any { it.languageCode == "en" && it.word == "Lion" && it.searchKey.startsWith("li") })
        assertTrue(seeds.any { it.languageCode == "om" && it.word == "nagaa" })
        assertTrue(seeds.any { it.languageCode == "am" && it.word == "ሰላም" && it.searchKey == "selam" })
    }
}
