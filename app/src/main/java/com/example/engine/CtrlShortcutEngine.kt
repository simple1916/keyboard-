package com.example.engine

/**
 * Full PC-style Ctrl + A..Z shortcut catalog.
 * Maps every letter A..Z to its standard computer action + Amharic/English description.
 */
data class CtrlShortcutSpec(
    val letter: Char,
    val englishTitle: String,
    val amharicTitle: String,
    val badge: String
)

object CtrlShortcutEngine {

    val allShortcuts: List<CtrlShortcutSpec> = listOf(
        CtrlShortcutSpec('A', "Select All", "ሁሉንም ምረጥ", "Ctrl+A"),
        CtrlShortcutSpec('B', "Bold", "ወፍራም ጽሑፍ", "Ctrl+B"),
        CtrlShortcutSpec('C', "Copy", "ቅዳ", "Ctrl+C"),
        CtrlShortcutSpec('D', "Duplicate", "ድገም / Bookmark", "Ctrl+D"),
        CtrlShortcutSpec('E', "Center", "መሃል አሰልፍ", "Ctrl+E"),
        CtrlShortcutSpec('F', "Find", "ፈልግ", "Ctrl+F"),
        CtrlShortcutSpec('G', "Find Next", "ቀጣይ ፈልግ", "Ctrl+G"),
        CtrlShortcutSpec('H', "Replace / History", "ተካ / ታሪክ", "Ctrl+H"),
        CtrlShortcutSpec('I', "Italic", "ዘንበል ጽሑፍ", "Ctrl+I"),
        CtrlShortcutSpec('J', "Justify / Downloads", "አስተካክል", "Ctrl+J"),
        CtrlShortcutSpec('K', "Link / Clear", "ሊንክ / አጽዳ", "Ctrl+K"),
        CtrlShortcutSpec('L', "Align Left / URL", "ግራ / አድራሻ", "Ctrl+L"),
        CtrlShortcutSpec('M', "Indent", "አስገባ / Mute", "Ctrl+M"),
        CtrlShortcutSpec('N', "New", "አዲስ", "Ctrl+N"),
        CtrlShortcutSpec('O', "Open", "ክፈት", "Ctrl+O"),
        CtrlShortcutSpec('P', "Print", "አትም", "Ctrl+P"),
        CtrlShortcutSpec('Q', "Quit / Close", "ውጣ", "Ctrl+Q"),
        CtrlShortcutSpec('R', "Refresh / Right", "አድስ / ቀኝ", "Ctrl+R"),
        CtrlShortcutSpec('S', "Save", "አስቀምጥ", "Ctrl+S"),
        CtrlShortcutSpec('T', "New Tab", "አዲስ ታብ", "Ctrl+T"),
        CtrlShortcutSpec('U', "Underline", "ስር አስምር", "Ctrl+U"),
        CtrlShortcutSpec('V', "Paste", "ለጥፍ", "Ctrl+V"),
        CtrlShortcutSpec('W', "Close Tab", "ታብ ዝጋ", "Ctrl+W"),
        CtrlShortcutSpec('X', "Cut", "ቁረጥ", "Ctrl+X"),
        CtrlShortcutSpec('Y', "Redo", "መልሰህ አድርግ", "Ctrl+Y"),
        CtrlShortcutSpec('Z', "Undo", "ቀልብስ", "Ctrl+Z")
    )

    val byLetter: Map<Char, CtrlShortcutSpec> = allShortcuts.associateBy { it.letter }

    val quickRowShortcuts: List<CtrlShortcutSpec> = listOf('A', 'C', 'X', 'V', 'Z', 'Y', 'S', 'F', 'B', 'I', 'U', 'N', 'P', 'R')
        .mapNotNull { byLetter[it] }

    fun describe(letter: Char): CtrlShortcutSpec? = byLetter[letter.uppercaseChar()]

    fun isSupportedLetter(letter: Char): Boolean = letter.uppercaseChar() in 'A'..'Z'
}
