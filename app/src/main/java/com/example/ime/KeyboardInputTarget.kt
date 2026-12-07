package com.example.ime

/**
 * Abstracts text editing and clipboard operations so QineKeyboardController works
 * identically against Android's InputConnection (system-wide IME) and the in-app Playground.
 */
interface KeyboardInputTarget {
    fun setComposingText(text: String)
    fun commitText(text: String)
    fun finishComposingText()
    fun deleteSurroundingText(beforeLength: Int)
    fun sendEnterOrAction()
    fun moveCursor(delta: Int)
    fun getTextBeforeCursor(maxChars: Int): String
    fun copySelectionOrAll(): String?
    fun cutSelectionOrAll(): String?
    fun selectAll()
    fun getPrimaryClipText(): String?
    fun setPrimaryClipText(text: String)
    fun sendCtrlShortcut(letter: Char): Boolean
}
