package com.example.engine

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

enum class TranslateLang(
    val code: String,
    val amharicLabel: String,
    val shortLabel: String
) {
    AUTO("auto", "ራስ-ሰር (Auto)", "ራስ-ሰር"),
    AMHARIC("am", "አማርኛ", "አማርኛ"),
    ENGLISH("en", "English", "ENG"),
    AFAN_OROMO("om", "Afaan Oromoo", "ORO"),
    TIGRINYA("ti", "ትግርኛ", "ትግ"),
    ARABIC("ar", "ዐረብኛ (العربية)", "AR"),
    FRENCH("fr", "ፈረንሳይኛ (Français)", "FR"),
    SWAHILI("sw", "ስዋሂሊ (Kiswahili)", "SW")
}

object GoogleTranslateClient {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    suspend fun translate(
        text: String,
        sourceLang: TranslateLang = TranslateLang.AUTO,
        targetLang: TranslateLang = TranslateLang.AMHARIC
    ): Result<String> = withContext(Dispatchers.IO) {
        val clean = text.trim()
        if (clean.isEmpty()) {
            return@withContext Result.success("")
        }
        runCatching {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val url = "https://translate.googleapis.com/translate_a/single" +
                "?client=gtx&sl=${sourceLang.code}&tl=${targetLang.code}&dt=t&q=$encoded"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("HTTP ${response.code}")
                }
                val body = response.body?.string().orEmpty()
                parseTranslateResponse(body)
            }
        }
    }

    /**
     * Parses Google Translate `[[["piece","orig",...],...],...]` JSON array
     * purely in Kotlin so it requires zero Android stub dependencies.
     */
    internal fun parseTranslateResponse(jsonText: String): String {
        val root = JsonMiniParser(jsonText).parseValue() as? List<*> ?: return ""
        val sentences = root.firstOrNull() as? List<*> ?: return ""
        val sb = StringBuilder()
        for (item in sentences) {
            val segment = item as? List<*> ?: continue
            val translatedPiece = segment.firstOrNull() as? String ?: continue
            sb.append(translatedPiece)
        }
        return sb.toString().trim()
    }

    private class JsonMiniParser(private val src: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= src.length) return null
            return when (src[pos]) {
                '[' -> parseArray()
                '{' -> skipObject()
                '"' -> parseString()
                't' -> { pos += 4; true }
                'f' -> { pos += 5; false }
                'n' -> { pos += 4; null }
                else -> parseNumberOrLiteral()
            }
        }

        private fun parseArray(): List<Any?> {
            pos++ // '['
            val list = ArrayList<Any?>()
            while (pos < src.length) {
                skipWhitespace()
                if (pos < src.length && src[pos] == ']') {
                    pos++
                    break
                }
                list.add(parseValue())
                skipWhitespace()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                }
            }
            return list
        }

        private fun skipObject(): Any? {
            pos++ // '{'
            var depth = 1
            while (pos < src.length && depth > 0) {
                when (src[pos]) {
                    '"' -> parseString()
                    '{' -> { depth++; pos++ }
                    '}' -> { depth--; pos++ }
                    else -> pos++
                }
            }
            return null
        }

        private fun parseString(): String {
            pos++ // opening '"'
            val sb = StringBuilder()
            while (pos < src.length) {
                val c = src[pos++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) break
                        when (val esc = src[pos++]) {
                            '"', '\\', '/' -> sb.append(esc)
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 <= src.length) {
                                    val hex = src.substring(pos, pos + 4)
                                    pos += 4
                                    hex.toIntOrNull(16)?.let { sb.append(it.toChar()) }
                                }
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(c)
                }
            }
            return sb.toString()
        }

        private fun parseNumberOrLiteral(): Any? {
            val start = pos
            while (pos < src.length && src[pos] !in charArrayOf(',', ']', '}', ' ', '\n', '\r', '\t')) {
                pos++
            }
            return src.substring(start, pos)
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) {
                pos++
            }
        }
    }
}
