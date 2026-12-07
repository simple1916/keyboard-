package com.example.ime

import com.example.data.QineRepository
import com.example.data.SettingsRepository
import com.example.engine.AmharicTransliterator
import com.example.engine.ContentSafetyFilter
import com.example.engine.CtrlShortcutEngine
import com.example.engine.GoogleTranslateClient
import com.example.engine.TranslateLang
import com.example.engine.UnicodeStyleEngine
import com.example.model.KeyboardLanguage
import com.example.model.KeyboardSettings
import com.example.model.OneHandedMode
import com.example.model.TextDecorationStyle
import com.example.model.UnicodeFontStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class KeyboardDrawerTab {
    NONE,
    FONT_STYLES,
    DECORATIONS,
    EMOJI,
    CLIPBOARD,
    QUICK_PHRASES,
    CTRL_SHORTCUTS
}

enum class ShiftMode {
    OFF,
    ONCE,
    CAPS_LOCK
}

enum class CtrlMode {
    OFF,
    ONCE,
    LOCKED
}

enum class KeyboardLayer {
    LETTERS,
    SYMBOLS_1,
    SYMBOLS_2
}

data class KeyboardRuntimeState(
    val composingRaw: String = "",
    val composingDisplay: String = "",
    val suggestions: List<String> = emptyList(),
    val activeFidelBase: Char? = null,
    val fidelOrders: List<String> = emptyList(),
    val shiftMode: ShiftMode = ShiftMode.OFF,
    val layer: KeyboardLayer = KeyboardLayer.LETTERS,
    val drawerTab: KeyboardDrawerTab = KeyboardDrawerTab.NONE,
    // Google Translate inline bar state
    val isTranslateBarOpen: Boolean = false,
    val translateSourceLang: TranslateLang = TranslateLang.AUTO,
    val translateTargetLang: TranslateLang = TranslateLang.AMHARIC,
    val translateSourceCommitted: String = "",
    val translateResultText: String = "",
    val isTranslating: Boolean = false,
    val translateError: String? = null,
    // Clipboard status feedback banner inside drawer
    val clipboardStatusNotice: String? = null,
    // Voice-to-text inline bar state
    val isVoiceBarOpen: Boolean = false,
    val voiceLang: VoiceRecognitionLang = VoiceRecognitionLang.AMHARIC,
    val isVoiceListening: Boolean = false,
    val voicePartialText: String = "",
    val voiceError: String? = null,
    val voiceRmsLevel: Float = 0f,
    // Computer Ctrl + A..Z shortcut state
    val ctrlMode: CtrlMode = CtrlMode.OFF,
    val ctrlStatusNotice: String? = null
) {
    val fullTranslateInput: String
        get() = translateSourceCommitted + composingDisplay
}

class QineKeyboardController(
    private val scope: CoroutineScope,
    private val repository: QineRepository,
    private val settingsRepository: SettingsRepository,
    private var inputTarget: KeyboardInputTarget
) {
    private val _state = MutableStateFlow(KeyboardRuntimeState())
    val state: StateFlow<KeyboardRuntimeState> = _state.asStateFlow()

    private var suggestionJob: Job? = null
    private var translateJob: Job? = null
    private var ctrlNoticeJob: Job? = null
    private var lastSpaceTapTimeMs: Long = 0L

    fun attachInputTarget(target: KeyboardInputTarget) {
        inputTarget = target
    }

    fun resetComposingState(autoCapitalize: Boolean, language: KeyboardLanguage = KeyboardLanguage.AMHARIC_PHONETIC) {
        suggestionJob?.cancel()
        val isLatinLang = language == KeyboardLanguage.ENGLISH || language == KeyboardLanguage.AFAN_OROMO
        val shouldCap = autoCapitalize && isLatinLang && shouldCapitalizeNext()
        _state.update {
            it.copy(
                composingRaw = "",
                composingDisplay = "",
                suggestions = emptyList(),
                activeFidelBase = null,
                fidelOrders = emptyList(),
                shiftMode = if (shouldCap) ShiftMode.ONCE else ShiftMode.OFF,
                ctrlMode = if (it.ctrlMode == CtrlMode.ONCE) CtrlMode.OFF else it.ctrlMode
            )
        }
    }

    // --- Active Input Target Abstraction (routed to Google Translate bar OR real editor) ---

    private fun setActiveComposing(text: String) {
        if (!_state.value.isTranslateBarOpen) {
            inputTarget.setComposingText(text)
        }
    }

    private fun commitActiveText(text: String) {
        if (_state.value.isTranslateBarOpen) {
            _state.update {
                it.copy(translateSourceCommitted = it.translateSourceCommitted + text)
            }
            scheduleGoogleTranslate()
        } else {
            inputTarget.commitText(text)
        }
    }

    private fun finishActiveComposing() {
        val current = _state.value
        if (current.isTranslateBarOpen) {
            if (current.composingDisplay.isNotEmpty()) {
                _state.update {
                    it.copy(translateSourceCommitted = it.translateSourceCommitted + current.composingDisplay)
                }
                scheduleGoogleTranslate()
            }
        } else {
            inputTarget.finishComposingText()
        }
    }

    private fun deleteActiveSurrounding(beforeLength: Int) {
        if (_state.value.isTranslateBarOpen) {
            _state.update { state ->
                val updated = state.translateSourceCommitted.dropLast(beforeLength.coerceAtLeast(1))
                state.copy(translateSourceCommitted = updated)
            }
            scheduleGoogleTranslate()
        } else {
            inputTarget.deleteSurroundingText(beforeLength)
        }
    }

    fun onKeyCharacter(charStr: String, settings: KeyboardSettings) {
        val lang = settings.activeLanguage
        val currentState = _state.value

        if (currentState.ctrlMode != CtrlMode.OFF &&
            currentState.layer == KeyboardLayer.LETTERS &&
            charStr.length == 1 &&
            CtrlShortcutEngine.isSupportedLetter(charStr[0])
        ) {
            onExecuteCtrlShortcut(charStr[0], settings)
            return
        }

        if (currentState.layer != KeyboardLayer.LETTERS) {
            commitStyledOrPlain(charStr, settings)
            return
        }

        when (lang) {
            KeyboardLanguage.AMHARIC_FIDEL -> {
                val ch = charStr.firstOrNull() ?: return
                val orders = AmharicTransliterator.getFidelOrders(ch)
                val styled = applyStyleOnly(ch.toString(), settings)
                val newComposing = currentState.composingDisplay + styled
                setActiveComposing(newComposing)
                _state.update {
                    it.copy(
                        composingRaw = it.composingRaw + ch,
                        composingDisplay = newComposing,
                        activeFidelBase = ch,
                        fidelOrders = orders
                    )
                }
                if (currentState.isTranslateBarOpen) scheduleGoogleTranslate()
                fetchSuggestions(lang, newComposing)
            }

            KeyboardLanguage.AMHARIC_PHONETIC -> {
                val effective = applyShiftIfNeeded(charStr, currentState.shiftMode)
                val newRaw = currentState.composingRaw + effective
                val transliterated = AmharicTransliterator.transliterate(newRaw)
                val styled = applyStyleOnly(transliterated, settings)
                setActiveComposing(styled)
                val nextShift = if (currentState.shiftMode == ShiftMode.ONCE) ShiftMode.OFF else currentState.shiftMode
                _state.update {
                    it.copy(
                        composingRaw = newRaw,
                        composingDisplay = styled,
                        shiftMode = nextShift,
                        activeFidelBase = null,
                        fidelOrders = emptyList()
                    )
                }
                if (currentState.isTranslateBarOpen) scheduleGoogleTranslate()
                fetchSuggestions(lang, newRaw)
            }

            KeyboardLanguage.AFAN_OROMO, KeyboardLanguage.ENGLISH -> {
                val effective = applyShiftIfNeeded(charStr, currentState.shiftMode)
                val newRaw = currentState.composingRaw + effective
                val styled = applyStyleOnly(newRaw, settings)
                setActiveComposing(styled)
                val nextShift = if (currentState.shiftMode == ShiftMode.ONCE) ShiftMode.OFF else currentState.shiftMode
                _state.update {
                    it.copy(
                        composingRaw = newRaw,
                        composingDisplay = styled,
                        shiftMode = nextShift,
                        activeFidelBase = null,
                        fidelOrders = emptyList()
                    )
                }
                if (currentState.isTranslateBarOpen) scheduleGoogleTranslate()
                fetchSuggestions(lang, newRaw)
            }
        }
    }

    fun onSelectFidelOrder(orderText: String, settings: KeyboardSettings) {
        val current = _state.value
        val display = current.composingDisplay
        val prefix = if (display.isNotEmpty()) display.dropLast(1) else ""
        val styledOrder = applyStyleOnly(orderText, settings)
        val updated = prefix + styledOrder
        setActiveComposing(updated)
        _state.update {
            it.copy(
                composingDisplay = updated,
                composingRaw = updated
            )
        }
        if (current.isTranslateBarOpen) scheduleGoogleTranslate()
        fetchSuggestions(settings.activeLanguage, updated)
    }

    fun onSuggestionSelected(suggestion: String, settings: KeyboardSettings) {
        val rawHint = _state.value.composingRaw
        val finalWord = UnicodeStyleEngine.styleText(
            suggestion,
            settings.activeFontStyle,
            settings.activeDecoration
        )
        commitActiveText("$finalWord ")
        if (!ContentSafetyFilter.isBlocked(suggestion) && !ContentSafetyFilter.isBlocked(rawHint)) {
            repository.learnWordAsync(settings.activeLanguage, suggestion, rawHint)
        }
        val nextCap = settings.autoCapitalize && shouldCapitalizeNext(settings.activeLanguage)
        _state.update {
            it.copy(
                composingRaw = "",
                composingDisplay = "",
                suggestions = emptyList(),
                activeFidelBase = null,
                fidelOrders = emptyList(),
                shiftMode = if (nextCap) ShiftMode.ONCE else ShiftMode.OFF
            )
        }
    }

    fun onSpacePressed(settings: KeyboardSettings) {
        val current = _state.value
        val now = System.currentTimeMillis()
        if (current.composingRaw.isNotEmpty() || current.composingDisplay.isNotEmpty()) {
            val baseText = current.composingDisplay
            val finalOutput = UnicodeStyleEngine.decorateText(baseText, settings.activeDecoration)
            if (settings.activeDecoration != TextDecorationStyle.NONE) {
                commitActiveText("$finalOutput ")
            } else {
                finishActiveComposing()
                commitActiveText(" ")
            }
            if (current.composingRaw.length >= 2 &&
                !ContentSafetyFilter.isBlocked(baseText) &&
                !ContentSafetyFilter.isBlocked(current.composingRaw)
            ) {
                repository.learnWordAsync(settings.activeLanguage, baseText, current.composingRaw)
            }
            _state.update {
                it.copy(
                    composingRaw = "",
                    composingDisplay = "",
                    suggestions = emptyList(),
                    activeFidelBase = null,
                    fidelOrders = emptyList(),
                    shiftMode = if (settings.autoCapitalize && shouldCapitalizeNext(settings.activeLanguage)) ShiftMode.ONCE else ShiftMode.OFF
                )
            }
            lastSpaceTapTimeMs = now
            return
        }

        // Double space period shortcut (only in normal editor)
        if (!current.isTranslateBarOpen && settings.doubleSpacePeriod && (now - lastSpaceTapTimeMs) < 350L) {
            val before = inputTarget.getTextBeforeCursor(2)
            if (before.endsWith(" ") && before.length >= 2 && !before[0].isWhitespace()) {
                inputTarget.deleteSurroundingText(1)
                val period = if (settings.activeLanguage == KeyboardLanguage.AMHARIC_FIDEL ||
                    settings.activeLanguage == KeyboardLanguage.AMHARIC_PHONETIC
                ) {
                    "። "
                } else {
                    ". "
                }
                inputTarget.commitText(period)
                lastSpaceTapTimeMs = 0L
                _state.update {
                    it.copy(
                        shiftMode = if (settings.autoCapitalize && isLatinAutoCapsLanguage(settings.activeLanguage)) ShiftMode.ONCE else ShiftMode.OFF
                    )
                }
                return
            }
        }
        commitActiveText(" ")
        lastSpaceTapTimeMs = now
    }

    fun onBackspacePressed(settings: KeyboardSettings) {
        val current = _state.value
        if (current.composingRaw.isNotEmpty() || current.composingDisplay.isNotEmpty()) {
            if (settings.activeLanguage == KeyboardLanguage.AMHARIC_PHONETIC) {
                val newRaw = current.composingRaw.dropLast(1)
                if (newRaw.isEmpty()) {
                    setActiveComposing("")
                    finishActiveComposing()
                    _state.update {
                        it.copy(composingRaw = "", composingDisplay = "", suggestions = emptyList())
                    }
                    if (current.isTranslateBarOpen) scheduleGoogleTranslate()
                } else {
                    val geez = AmharicTransliterator.transliterate(newRaw)
                    val styled = applyStyleOnly(geez, settings)
                    setActiveComposing(styled)
                    _state.update {
                        it.copy(composingRaw = newRaw, composingDisplay = styled)
                    }
                    if (current.isTranslateBarOpen) scheduleGoogleTranslate()
                    fetchSuggestions(settings.activeLanguage, newRaw)
                }
            } else {
                val newDisplay = current.composingDisplay.dropLast(1)
                val newRaw = current.composingRaw.dropLast(1)
                if (newDisplay.isEmpty()) {
                    setActiveComposing("")
                    finishActiveComposing()
                    _state.update {
                        it.copy(
                            composingRaw = "",
                            composingDisplay = "",
                            suggestions = emptyList(),
                            activeFidelBase = null,
                            fidelOrders = emptyList()
                        )
                    }
                    if (current.isTranslateBarOpen) scheduleGoogleTranslate()
                } else {
                    setActiveComposing(newDisplay)
                    _state.update {
                        it.copy(
                            composingRaw = newRaw,
                            composingDisplay = newDisplay,
                            activeFidelBase = null,
                            fidelOrders = emptyList()
                        )
                    }
                    if (current.isTranslateBarOpen) scheduleGoogleTranslate()
                    fetchSuggestions(settings.activeLanguage, newRaw)
                }
            }
        } else {
            deleteActiveSurrounding(1)
            val shouldCap = settings.autoCapitalize && shouldCapitalizeNext(settings.activeLanguage)
            _state.update {
                it.copy(shiftMode = if (shouldCap) ShiftMode.ONCE else it.shiftMode)
            }
        }
    }

    fun onEnterPressed(settings: KeyboardSettings) {
        if (_state.value.isTranslateBarOpen) {
            commitTranslatedResult(settings)
            return
        }
        commitPendingComposing(settings)
        inputTarget.sendEnterOrAction()
        _state.update {
            it.copy(shiftMode = if (settings.autoCapitalize && isLatinAutoCapsLanguage(settings.activeLanguage)) ShiftMode.ONCE else ShiftMode.OFF)
        }
    }

    fun onPunctuationOrSymbol(symbol: String, settings: KeyboardSettings) {
        commitPendingComposing(settings)
        commitActiveText(symbol)
        if (symbol in listOf(".", "!", "?", "።")) {
            _state.update {
                it.copy(shiftMode = if (settings.autoCapitalize && isLatinAutoCapsLanguage(settings.activeLanguage)) ShiftMode.ONCE else ShiftMode.OFF)
            }
        }
    }

    fun onInsertDirectSnippet(text: String, settings: KeyboardSettings, applyActiveDecoration: Boolean = false) {
        commitPendingComposing(settings)
        val out = if (applyActiveDecoration) {
            UnicodeStyleEngine.styleText(text, settings.activeFontStyle, settings.activeDecoration)
        } else {
            text
        }
        commitActiveText(out)
    }

    fun onShiftPressed() {
        _state.update { current ->
            val next = when (current.shiftMode) {
                ShiftMode.OFF -> ShiftMode.ONCE
                ShiftMode.ONCE -> ShiftMode.CAPS_LOCK
                ShiftMode.CAPS_LOCK -> ShiftMode.OFF
            }
            current.copy(shiftMode = next)
        }
    }

    fun onToggleSymbolsLayer() {
        _state.update { current ->
            val next = when (current.layer) {
                KeyboardLayer.LETTERS -> KeyboardLayer.SYMBOLS_1
                KeyboardLayer.SYMBOLS_1 -> KeyboardLayer.LETTERS
                KeyboardLayer.SYMBOLS_2 -> KeyboardLayer.LETTERS
            }
            current.copy(layer = next, drawerTab = KeyboardDrawerTab.NONE)
        }
    }

    fun onToggleSecondarySymbols() {
        _state.update { current ->
            val next = if (current.layer == KeyboardLayer.SYMBOLS_1) {
                KeyboardLayer.SYMBOLS_2
            } else {
                KeyboardLayer.SYMBOLS_1
            }
            current.copy(layer = next)
        }
    }

    fun onSelectDrawerTab(tab: KeyboardDrawerTab) {
        if (tab == KeyboardDrawerTab.CLIPBOARD) {
            onSyncSystemClipboard()
        }
        _state.update { current ->
            val next = if (current.drawerTab == tab) KeyboardDrawerTab.NONE else tab
            current.copy(drawerTab = next, clipboardStatusNotice = null)
        }
    }

    // --- Computer Ctrl + A..Z Shortcuts ---

    fun onToggleCtrlMode(longPressLock: Boolean = false) {
        _state.update { current ->
            val next = when {
                longPressLock -> if (current.ctrlMode == CtrlMode.LOCKED) CtrlMode.OFF else CtrlMode.LOCKED
                current.ctrlMode == CtrlMode.OFF -> CtrlMode.ONCE
                current.ctrlMode == CtrlMode.ONCE -> CtrlMode.LOCKED
                else -> CtrlMode.OFF
            }
            val notice = when (next) {
                CtrlMode.ONCE -> "Ctrl ነቅቷል — A–Z ይጫኑ"
                CtrlMode.LOCKED -> "Ctrl ቆልፏል (Lock) — ብዙ shortcut ይጫኑ"
                CtrlMode.OFF -> null
            }
            current.copy(
                ctrlMode = next,
                ctrlStatusNotice = notice,
                layer = if (next != CtrlMode.OFF) KeyboardLayer.LETTERS else current.layer,
                drawerTab = KeyboardDrawerTab.NONE
            )
        }
    }

    fun onDisableCtrlMode() {
        ctrlNoticeJob?.cancel()
        _state.update { it.copy(ctrlMode = CtrlMode.OFF, ctrlStatusNotice = null) }
    }

    fun onExecuteCtrlShortcut(
        letter: Char,
        settings: KeyboardSettings
    ) {
        val upper = letter.uppercaseChar()
        val spec = CtrlShortcutEngine.describe(upper) ?: return
        commitPendingComposing(settings)

        val ok = if (upper == 'V' && _state.value.isTranslateBarOpen) {
            onPasteIntoTranslate()
            true
        } else {
            inputTarget.sendCtrlShortcut(upper)
        }

        val status = if (ok) {
            "${spec.badge} • ${spec.amharicTitle} ✓"
        } else {
            "${spec.badge} • ${spec.amharicTitle}"
        }

        _state.update { current ->
            val nextMode = if (current.ctrlMode == CtrlMode.ONCE) CtrlMode.OFF else current.ctrlMode
            current.copy(
                ctrlMode = nextMode,
                ctrlStatusNotice = status
            )
        }

        ctrlNoticeJob?.cancel()
        ctrlNoticeJob = scope.launch {
            delay(2200L)
            _state.update { it.copy(ctrlStatusNotice = null) }
        }
    }

    // --- Google Translate Controls ---

    fun onToggleTranslateBar(settings: KeyboardSettings) {
        val currentlyOpen = _state.value.isTranslateBarOpen
        if (currentlyOpen) {
            commitPendingComposing(settings)
            translateJob?.cancel()
            _state.update {
                it.copy(
                    isTranslateBarOpen = false,
                    translateSourceCommitted = "",
                    translateResultText = "",
                    isTranslating = false,
                    translateError = null
                )
            }
        } else {
            commitPendingComposing(settings)
            val defaultTarget = when (settings.activeLanguage) {
                KeyboardLanguage.ENGLISH -> TranslateLang.AMHARIC
                KeyboardLanguage.AFAN_OROMO -> TranslateLang.AMHARIC
                KeyboardLanguage.AMHARIC_FIDEL, KeyboardLanguage.AMHARIC_PHONETIC -> TranslateLang.ENGLISH
            }
            _state.update {
                it.copy(
                    isTranslateBarOpen = true,
                    isVoiceBarOpen = false,
                    drawerTab = KeyboardDrawerTab.NONE,
                    translateTargetLang = defaultTarget,
                    translateError = null
                )
            }
        }
    }

    fun onChangeTranslateLanguages(source: TranslateLang, target: TranslateLang) {
        _state.update {
            it.copy(translateSourceLang = source, translateTargetLang = target, translateError = null)
        }
        triggerGoogleTranslateNow()
    }

    fun onSwapTranslateLanguages() {
        val current = _state.value
        val newSource = if (current.translateTargetLang == TranslateLang.AUTO) TranslateLang.ENGLISH else current.translateTargetLang
        val newTarget = if (current.translateSourceLang == TranslateLang.AUTO) TranslateLang.ENGLISH else current.translateSourceLang
        _state.update {
            it.copy(
                translateSourceLang = newSource,
                translateTargetLang = newTarget,
                translateSourceCommitted = current.translateResultText.ifBlank { current.translateSourceCommitted },
                composingRaw = "",
                composingDisplay = "",
                translateError = null
            )
        }
        triggerGoogleTranslateNow()
    }

    fun onPasteIntoTranslate() {
        scope.launch {
            val sysClip = inputTarget.getPrimaryClipText()?.trim().orEmpty()
            val clip = sysClip.ifBlank { repository.getLatestClipboardText().orEmpty() }.trim()
            if (clip.isNotEmpty()) {
                _state.update {
                    it.copy(
                        translateSourceCommitted = clip,
                        composingRaw = "",
                        composingDisplay = "",
                        translateError = null
                    )
                }
                triggerGoogleTranslateNow()
            } else {
                _state.update {
                    it.copy(translateError = "ክሊፕቦርዱ ባዶ ነው")
                }
            }
        }
    }

    fun onClearTranslateInput() {
        translateJob?.cancel()
        _state.update {
            it.copy(
                translateSourceCommitted = "",
                composingRaw = "",
                composingDisplay = "",
                translateResultText = "",
                isTranslating = false,
                translateError = null
            )
        }
    }

    fun triggerGoogleTranslateNow() {
        translateJob?.cancel()
        val s = _state.value
        val text = UnicodeStyleEngine.normalizeToPlain(s.fullTranslateInput).trim()
        if (text.isEmpty()) {
            _state.update { it.copy(translateResultText = "", isTranslating = false, translateError = null) }
            return
        }
        _state.update { it.copy(isTranslating = true, translateError = null) }
        translateJob = scope.launch {
            val res = GoogleTranslateClient.translate(
                text = text,
                sourceLang = s.translateSourceLang,
                targetLang = s.translateTargetLang
            )
            res.onSuccess { translated ->
                _state.update {
                    it.copy(
                        translateResultText = translated,
                        isTranslating = false,
                        translateError = null
                    )
                }
            }.onFailure { err ->
                val detail = err.message?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                _state.update {
                    it.copy(
                        isTranslating = false,
                        translateError = "ትርጉም አልተሳካም$detail — ኢንተርኔት ያረጋግጡ"
                    )
                }
            }
        }
    }

    private fun scheduleGoogleTranslate() {
        translateJob?.cancel()
        val text = UnicodeStyleEngine.normalizeToPlain(_state.value.fullTranslateInput).trim()
        if (text.isEmpty()) {
            _state.update { it.copy(translateResultText = "", isTranslating = false, translateError = null) }
            return
        }
        translateJob = scope.launch {
            delay(380L)
            triggerGoogleTranslateNow()
        }
    }

    // --- Voice-to-Text Controls ---

    fun openVoiceBar(defaultLanguage: KeyboardLanguage) {
        _state.update {
            it.copy(
                isVoiceBarOpen = true,
                isTranslateBarOpen = false,
                drawerTab = KeyboardDrawerTab.NONE,
                voiceLang = VoiceRecognitionLang.fromKeyboardLanguage(defaultLanguage),
                voiceError = null
            )
        }
    }

    fun closeVoiceBar() {
        _state.update {
            it.copy(
                isVoiceBarOpen = false,
                isVoiceListening = false,
                voicePartialText = "",
                voiceError = null,
                voiceRmsLevel = 0f
            )
        }
    }

    fun setVoiceLanguage(lang: VoiceRecognitionLang) {
        _state.update { it.copy(voiceLang = lang, voiceError = null) }
    }

    fun updateVoiceStatus(isListening: Boolean, partialText: String, error: String?, rmsLevel: Float) {
        _state.update {
            it.copy(
                isVoiceListening = isListening,
                voicePartialText = partialText,
                voiceError = error,
                voiceRmsLevel = rmsLevel
            )
        }
    }

    fun commitVoiceTranscript(transcript: String, settings: KeyboardSettings) {
        val clean = transcript.trim()
        if (clean.isEmpty() || ContentSafetyFilter.isBlocked(clean)) return
        commitPendingComposing(settings)
        val styled = UnicodeStyleEngine.styleText(
            clean,
            settings.activeFontStyle,
            settings.activeDecoration
        )
        commitActiveText("$styled ")
        _state.update {
            it.copy(
                isVoiceListening = false,
                voicePartialText = "",
                voiceError = null,
                voiceRmsLevel = 0f
            )
        }
    }

    fun commitTranslatedResult(settings: KeyboardSettings) {
        val s = _state.value
        val toCommit = s.translateResultText.ifBlank { s.fullTranslateInput }.trim()
        if (toCommit.isEmpty()) return
        val styled = UnicodeStyleEngine.styleText(
            toCommit,
            settings.activeFontStyle,
            settings.activeDecoration
        )
        inputTarget.commitText("$styled ")
        translateJob?.cancel()
        _state.update {
            it.copy(
                translateSourceCommitted = "",
                composingRaw = "",
                composingDisplay = "",
                translateResultText = "",
                isTranslating = false,
                translateError = null,
                isTranslateBarOpen = false
            )
        }
    }

    // --- System-Wide Copy / Cut / Paste / Select All ---

    fun onSyncSystemClipboard() {
        val clip = inputTarget.getPrimaryClipText()?.trim()
        if (!clip.isNullOrEmpty() && !ContentSafetyFilter.isBlocked(clip)) {
            scope.launch(Dispatchers.IO) {
                repository.saveClipboardEntry(clip)
            }
        }
    }

    fun onCopyFromField() {
        val copied = inputTarget.copySelectionOrAll()?.trim()
        if (!copied.isNullOrEmpty()) {
            inputTarget.setPrimaryClipText(copied)
            if (!ContentSafetyFilter.isBlocked(copied)) {
                scope.launch(Dispatchers.IO) {
                    repository.saveClipboardEntry(copied)
                }
            }
            _state.update { it.copy(clipboardStatusNotice = "ተቀድቷል ✓") }
        } else {
            _state.update { it.copy(clipboardStatusNotice = "የሚቀዳ ጽሑፍ አልተገኘም") }
        }
    }

    fun onCutFromField() {
        val cutText = inputTarget.cutSelectionOrAll()?.trim()
        if (!cutText.isNullOrEmpty()) {
            inputTarget.setPrimaryClipText(cutText)
            if (!ContentSafetyFilter.isBlocked(cutText)) {
                scope.launch(Dispatchers.IO) {
                    repository.saveClipboardEntry(cutText)
                }
            }
            _state.update {
                it.copy(
                    composingRaw = "",
                    composingDisplay = "",
                    suggestions = emptyList(),
                    clipboardStatusNotice = "ተቆርጦ ተቀድቷል ✂"
                )
            }
        } else {
            _state.update { it.copy(clipboardStatusNotice = "የሚቆረጥ ጽሑፍ አልተገኘም") }
        }
    }

    fun onPasteLatestClipboard(settings: KeyboardSettings, fallbackSavedText: String? = null) {
        val sysClip = inputTarget.getPrimaryClipText()?.takeIf { it.isNotBlank() }
        val textToPaste = sysClip ?: fallbackSavedText
        if (!textToPaste.isNullOrBlank()) {
            onInsertDirectSnippet(textToPaste, settings, applyActiveDecoration = false)
            _state.update { it.copy(clipboardStatusNotice = "ተለጥፏል ✓") }
        } else {
            _state.update { it.copy(clipboardStatusNotice = "ክሊፕቦርድ ባዶ ነው") }
        }
    }

    fun onSelectAllInField() {
        commitPendingComposingUnsafe()
        inputTarget.selectAll()
        _state.update { it.copy(clipboardStatusNotice = "ሁሉም ተመርጧል") }
    }

    fun onClearUnpinnedClipboard() {
        scope.launch(Dispatchers.IO) {
            repository.clearUnpinnedClipboard()
        }
    }

    fun onCycleLanguage(currentSettings: KeyboardSettings) {
        commitPendingComposing(currentSettings)
        val nextLang = currentSettings.activeLanguage.next()
        scope.launch {
            settingsRepository.updateLanguage(nextLang)
        }
        val shouldCap = currentSettings.autoCapitalize && shouldCapitalizeNext(nextLang)
        _state.update {
            it.copy(
                layer = KeyboardLayer.LETTERS,
                activeFidelBase = null,
                fidelOrders = emptyList(),
                shiftMode = if (shouldCap) ShiftMode.ONCE else ShiftMode.OFF
            )
        }
    }

    fun onSelectLanguage(language: KeyboardLanguage, currentSettings: KeyboardSettings) {
        commitPendingComposing(currentSettings)
        scope.launch {
            settingsRepository.updateLanguage(language)
        }
        val shouldCap = currentSettings.autoCapitalize && shouldCapitalizeNext(language)
        _state.update {
            it.copy(
                layer = KeyboardLayer.LETTERS,
                activeFidelBase = null,
                fidelOrders = emptyList(),
                shiftMode = if (shouldCap) ShiftMode.ONCE else ShiftMode.OFF
            )
        }
    }

    fun onSelectFontStyle(style: UnicodeFontStyle) {
        scope.launch {
            settingsRepository.updateFontStyle(style)
        }
    }

    fun onSelectDecoration(decoration: TextDecorationStyle) {
        scope.launch {
            settingsRepository.updateDecoration(decoration)
        }
    }

    fun onToggleOneHandedMode(current: OneHandedMode) {
        val next = when (current) {
            OneHandedMode.NONE -> OneHandedMode.RIGHT
            OneHandedMode.RIGHT -> OneHandedMode.LEFT
            OneHandedMode.LEFT -> OneHandedMode.NONE
        }
        scope.launch {
            settingsRepository.updateOneHandedMode(next)
        }
    }

    fun onCursorSwipe(deltaSteps: Int) {
        if (deltaSteps != 0) {
            inputTarget.moveCursor(deltaSteps)
        }
    }

    private fun commitPendingComposingUnsafe() {
        val current = _state.value
        if (current.composingDisplay.isNotEmpty()) {
            finishActiveComposing()
            _state.update {
                it.copy(
                    composingRaw = "",
                    composingDisplay = "",
                    suggestions = emptyList(),
                    activeFidelBase = null,
                    fidelOrders = emptyList()
                )
            }
        }
    }

    private fun commitPendingComposing(settings: KeyboardSettings) {
        val current = _state.value
        if (current.composingDisplay.isNotEmpty()) {
            if (settings.activeDecoration != TextDecorationStyle.NONE) {
                val decorated = UnicodeStyleEngine.decorateText(
                    current.composingDisplay,
                    settings.activeDecoration
                )
                commitActiveText(decorated)
            } else {
                finishActiveComposing()
            }
            if (current.composingRaw.length >= 2 &&
                !ContentSafetyFilter.isBlocked(current.composingDisplay) &&
                !ContentSafetyFilter.isBlocked(current.composingRaw)
            ) {
                repository.learnWordAsync(settings.activeLanguage, current.composingDisplay, current.composingRaw)
            }
            _state.update {
                it.copy(
                    composingRaw = "",
                    composingDisplay = "",
                    suggestions = emptyList(),
                    activeFidelBase = null,
                    fidelOrders = emptyList()
                )
            }
        }
    }

    private fun commitStyledOrPlain(text: String, settings: KeyboardSettings) {
        val out = UnicodeStyleEngine.styleText(text, settings.activeFontStyle, TextDecorationStyle.NONE)
        commitActiveText(out)
    }

    private fun applyStyleOnly(text: String, settings: KeyboardSettings): String {
        return UnicodeStyleEngine.styleText(text, settings.activeFontStyle, TextDecorationStyle.NONE)
    }

    private fun applyShiftIfNeeded(charStr: String, shiftMode: ShiftMode): String {
        return if (shiftMode != ShiftMode.OFF) charStr.uppercase() else charStr.lowercase()
    }

    private fun isLatinAutoCapsLanguage(language: KeyboardLanguage): Boolean {
        return language == KeyboardLanguage.ENGLISH || language == KeyboardLanguage.AFAN_OROMO
    }

    private fun shouldCapitalizeNext(language: KeyboardLanguage = KeyboardLanguage.ENGLISH): Boolean {
        if (!isLatinAutoCapsLanguage(language)) return false
        if (_state.value.isTranslateBarOpen) return false
        val before = inputTarget.getTextBeforeCursor(4)
        if (before.isEmpty()) return true
        val trimmed = before.trimEnd()
        if (trimmed.isEmpty()) return true
        return trimmed.last() in charArrayOf('.', '!', '?', '\n', '።')
    }

    private fun fetchSuggestions(language: KeyboardLanguage, query: String) {
        suggestionJob?.cancel()
        if (query.isBlank() || ContentSafetyFilter.isBlocked(query)) {
            _state.update { it.copy(suggestions = emptyList()) }
            return
        }
        suggestionJob = scope.launch {
            val suggestions = repository.getSuggestions(language, query, limit = 14)
            _state.update { it.copy(suggestions = suggestions) }
        }
    }
}
