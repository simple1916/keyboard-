package com.example.engine

/**
 * Filters out explicit/adult site names, profanity, and inappropriate words
 * so they are never saved to the user dictionary or offered in suggestions.
 */
object ContentSafetyFilter {

    private val blockedSubstrings = setOf(
        "xnxx", "xvideo", "xvideos", "pornhub", "xhamster", "redtube", "youporn",
        "spankbang", "brazzers", "chaturbate", "onlyfans", "tube8", "xnxxcom",
        "xvideoscom", "hentai", "nsfw", "porn", "sexvideo", "sexchat", "camgirl",
        "blowjob", "handjob", "masturbat", "motherfuck", "bullshit", "fuck",
        "shermuta", "sharmuta", "ሸርሙጣ", "ሻርሙጣ", "መብዳት"
    )

    private val blockedExactWords = setOf(
        "xxx", "xxxx", "xxxxx", "sex", "sexy", "nude", "nudes", "naked",
        "milf", "dildo", "vibrator", "erotic", "fetish", "escort", "stripper",
        "playboy", "boobs", "tits", "pussy", "cock", "dick", "penis", "vagina",
        "anal", "orgasm", "cum", "shit", "bitch", "bitches", "asshole",
        "bastard", "cunt", "whore", "slut", "dickhead", "dumbass", "jackass",
        "faggot", "retard", "ብድ", "ተበዳ", "ቡሽቲ", "bushti", "ቁላ", "እምስ",
        "qula", "ems", "yebeda", "bedat"
    )

    private val stripPunctuationRegex = Regex("[^\\p{L}\\p{N}]+")
    private val splitTokenRegex = Regex("[\\s/\\\\.,;:!?@#\$%^&*()\\-_+=\\[\\]{}|\"'<>~`]+")

    fun isBlocked(text: String?): Boolean {
        if (text.isNullOrBlank()) return false
        val lowered = text.trim().lowercase()
        if (lowered.isEmpty()) return false

        val compact = stripPunctuationRegex.replace(lowered, "")
        if (compact.isEmpty()) return false

        if (compact in blockedExactWords) return true
        if (blockedSubstrings.any { compact.contains(it) }) return true

        // Check xxx patterns (e.g. xxx, xxx123, bestxxx)
        if (compact.startsWith("xxx") || compact.endsWith("xxx") || compact.contains("xxx")) {
            return true
        }

        // Token-by-token check for multi-word phrases or URLs
        val tokens = lowered.split(splitTokenRegex).filter { it.isNotBlank() }
        for (token in tokens) {
            if (token in blockedExactWords) return true
            if (blockedSubstrings.any { token.contains(it) }) return true
            if (token.contains("xxx")) return true
        }
        return false
    }
}
