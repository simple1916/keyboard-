package com.example.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ClipboardEntryEntity
import com.example.data.DictionaryWordEntity
import com.example.data.QineDatabase
import com.example.data.QineRepository
import com.example.data.QuickPhraseEntity
import com.example.data.SettingsRepository
import com.example.engine.ContentSafetyFilter
import com.example.ime.KeyboardInputTarget
import com.example.ime.KeyboardRuntimeState
import com.example.ime.QineInputMethodService
import com.example.ime.QineKeyboardController
import com.example.model.KeyShapeStyle
import com.example.model.KeyboardFontFace
import com.example.model.KeyboardSettings
import com.example.model.KeyboardThemePreset
import com.example.model.TextDecorationStyle
import com.example.model.UnicodeFontStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class PlaygroundTextState(
    val committedBefore: String = "",
    val composing: String = "",
    val committedAfter: String = "",
    val isAllSelected: Boolean = false
) {
    val fullText: String get() = committedBefore + composing + committedAfter
    val cursorIndex: Int get() = (committedBefore + composing).length
}

data class ImeStatus(
    val isEnabled: Boolean = false,
    val isDefault: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val db = QineDatabase.getInstance(application)
    val repository = QineRepository(db)
    val settingsRepository = SettingsRepository(application)
    private val clipboardManager =
        application.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager

    private val clipboardListener = ClipboardManager.OnPrimaryClipChangedListener {
        syncSystemClipboard()
    }

    val settings: StateFlow<KeyboardSettings> = settingsRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = KeyboardSettings()
    )

    private val _playground = MutableStateFlow(PlaygroundTextState())
    val playground: StateFlow<PlaygroundTextState> = _playground.asStateFlow()

    private val _imeStatus = MutableStateFlow(ImeStatus())
    val imeStatus: StateFlow<ImeStatus> = _imeStatus.asStateFlow()

    private val _selectedDictLang = MutableStateFlow("am")
    val selectedDictLang: StateFlow<String> = _selectedDictLang.asStateFlow()

    private val _dictSearchQuery = MutableStateFlow("")
    val dictSearchQuery: StateFlow<String> = _dictSearchQuery.asStateFlow()

    val dictionaryWords: StateFlow<List<DictionaryWordEntity>> =
        combine(_selectedDictLang, _dictSearchQuery) { lang, query -> lang to query }
            .flatMapLatest { (lang, query) -> repository.observeWords(lang, query) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val languageCounts: StateFlow<Map<String, Int>> =
        repository.observeLanguageCounts()
            .let { flow ->
                kotlinx.coroutines.flow.flow {
                    flow.collect { counts ->
                        emit(counts.associate { it.languageCode to it.count })
                    }
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val clipboardEntries: StateFlow<List<ClipboardEntryEntity>> =
        repository.observeClipboard().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val quickPhrases: StateFlow<List<QuickPhraseEntity>> =
        repository.observeQuickPhrases().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentEmojis: StateFlow<List<String>> =
        settingsRepository.recentEmojisFlow.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    fun recordRecentEmoji(emoji: String) {
        viewModelScope.launch { settingsRepository.recordRecentEmoji(emoji) }
    }

    private val undoStack = ArrayDeque<PlaygroundTextState>()
    private val redoStack = ArrayDeque<PlaygroundTextState>()

    private fun pushUndoSnapshot(snapshot: PlaygroundTextState) {
        if (undoStack.lastOrNull()?.fullText != snapshot.fullText) {
            undoStack.addLast(snapshot)
            if (undoStack.size > 40) undoStack.removeFirst()
            redoStack.clear()
        }
    }

    private val playgroundInputTarget = object : KeyboardInputTarget {
        override fun setComposingText(text: String) {
            _playground.update { state ->
                if (state.isAllSelected) {
                    pushUndoSnapshot(state)
                    PlaygroundTextState(committedBefore = "", composing = text, committedAfter = "")
                } else {
                    state.copy(composing = text, isAllSelected = false)
                }
            }
        }

        override fun commitText(text: String) {
            _playground.update { state ->
                pushUndoSnapshot(state)
                if (state.isAllSelected) {
                    PlaygroundTextState(committedBefore = text)
                } else {
                    state.copy(
                        committedBefore = state.committedBefore + text,
                        composing = "",
                        isAllSelected = false
                    )
                }
            }
        }

        override fun finishComposingText() {
            _playground.update {
                if (it.composing.isNotEmpty()) pushUndoSnapshot(it)
                it.copy(
                    committedBefore = it.committedBefore + it.composing,
                    composing = "",
                    isAllSelected = false
                )
            }
        }

        override fun deleteSurroundingText(beforeLength: Int) {
            _playground.update { state ->
                if (state.isAllSelected) {
                    pushUndoSnapshot(state)
                    PlaygroundTextState()
                } else if (state.composing.isNotEmpty()) {
                    state.copy(composing = state.composing.dropLast(beforeLength.coerceAtLeast(1)))
                } else if (state.committedBefore.isNotEmpty()) {
                    pushUndoSnapshot(state)
                    state.copy(committedBefore = state.committedBefore.dropLast(beforeLength.coerceAtLeast(1)))
                } else {
                    state
                }
            }
        }

        override fun sendEnterOrAction() {
            _playground.update {
                pushUndoSnapshot(it)
                it.copy(
                    committedBefore = it.committedBefore + it.composing + "\n",
                    composing = "",
                    isAllSelected = false
                )
            }
        }

        override fun moveCursor(delta: Int) {
            _playground.update { state ->
                val full = state.fullText
                val currentPos = state.cursorIndex
                val targetPos = (currentPos + delta).coerceIn(0, full.length)
                state.copy(
                    committedBefore = full.substring(0, targetPos),
                    composing = "",
                    committedAfter = full.substring(targetPos),
                    isAllSelected = false
                )
            }
        }

        override fun getTextBeforeCursor(maxChars: Int): String {
            val s = _playground.value
            val combined = s.committedBefore + s.composing
            return if (combined.length <= maxChars) combined else combined.takeLast(maxChars)
        }

        override fun copySelectionOrAll(): String? {
            val full = _playground.value.fullText.trim()
            if (full.isEmpty()) return null
            _playground.update { it.copy(isAllSelected = false) }
            return full
        }

        override fun cutSelectionOrAll(): String? {
            val current = _playground.value
            val full = current.fullText.trim()
            if (full.isEmpty()) return null
            pushUndoSnapshot(current)
            _playground.value = PlaygroundTextState()
            return full
        }

        override fun selectAll() {
            _playground.update { state ->
                if (state.fullText.isEmpty()) state
                else PlaygroundTextState(
                    committedBefore = state.fullText,
                    composing = "",
                    committedAfter = "",
                    isAllSelected = true
                )
            }
        }

        override fun getPrimaryClipText(): String? {
            return clipboardManager?.primaryClip
                ?.takeIf { it.itemCount > 0 }
                ?.getItemAt(0)
                ?.coerceToText(getApplication())
                ?.toString()
        }

        override fun setPrimaryClipText(text: String) {
            if (text.isBlank()) return
            clipboardManager?.setPrimaryClip(ClipData.newPlainText("Taklish keyboard", text))
        }

        override fun sendCtrlShortcut(letter: Char): Boolean {
            val upper = letter.uppercaseChar()
            if (upper !in 'A'..'Z') return false
            when (upper) {
                'A' -> selectAll()
                'B' -> {
                    val next = if (settings.value.activeFontStyle == UnicodeFontStyle.SANS_BOLD) {
                        UnicodeFontStyle.NORMAL
                    } else {
                        UnicodeFontStyle.SANS_BOLD
                    }
                    viewModelScope.launch { settingsRepository.updateFontStyle(next) }
                }
                'C' -> {
                    val copied = copySelectionOrAll()
                    if (!copied.isNullOrEmpty()) {
                        copyTextToClipboard(copied)
                    }
                }
                'D' -> {
                    val current = _playground.value
                    val full = current.fullText
                    if (full.isNotEmpty()) {
                        pushUndoSnapshot(current)
                        _playground.value = PlaygroundTextState(committedBefore = "$full\n$full")
                    }
                }
                'I' -> {
                    val next = if (settings.value.activeFontStyle == UnicodeFontStyle.SANS_ITALIC) {
                        UnicodeFontStyle.NORMAL
                    } else {
                        UnicodeFontStyle.SANS_ITALIC
                    }
                    viewModelScope.launch { settingsRepository.updateFontStyle(next) }
                }
                'K' -> {
                    val current = _playground.value
                    if (current.fullText.isNotEmpty()) {
                        pushUndoSnapshot(current)
                        _playground.value = PlaygroundTextState()
                    }
                }
                'S' -> {
                    val full = _playground.value.fullText.trim()
                    if (full.isNotEmpty()) {
                        copyTextToClipboard(full)
                    }
                }
                'U' -> {
                    val next = if (settings.value.activeDecoration == TextDecorationStyle.UNDERLINE) {
                        TextDecorationStyle.NONE
                    } else {
                        TextDecorationStyle.UNDERLINE
                    }
                    viewModelScope.launch { settingsRepository.updateDecoration(next) }
                }
                'V' -> {
                    val clip = getPrimaryClipText() ?: clipboardEntries.value.firstOrNull()?.content
                    if (!clip.isNullOrBlank()) {
                        commitText(clip)
                    }
                }
                'X' -> {
                    val cut = cutSelectionOrAll()
                    if (!cut.isNullOrEmpty()) {
                        copyTextToClipboard(cut)
                    }
                }
                'Z' -> {
                    val prev = undoStack.removeLastOrNull() ?: return false
                    redoStack.addLast(_playground.value)
                    _playground.value = prev
                }
                'Y' -> {
                    val next = redoStack.removeLastOrNull() ?: return false
                    undoStack.addLast(_playground.value)
                    _playground.value = next
                }
                else -> Unit
            }
            return true
        }
    }

    val keyboardController = QineKeyboardController(
        scope = viewModelScope,
        repository = repository,
        settingsRepository = settingsRepository,
        inputTarget = playgroundInputTarget
    )

    val keyboardRuntimeState: StateFlow<KeyboardRuntimeState> = keyboardController.state

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureSeeded()
        }
        clipboardManager?.addPrimaryClipChangedListener(clipboardListener)
        syncSystemClipboard()
        refreshImeStatus()
    }

    override fun onCleared() {
        clipboardManager?.removePrimaryClipChangedListener(clipboardListener)
        super.onCleared()
    }

    fun syncSystemClipboard() {
        val text = clipboardManager?.primaryClip
            ?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)
            ?.coerceToText(getApplication())
            ?.toString()
            ?.trim()
        if (!text.isNullOrEmpty() && !ContentSafetyFilter.isBlocked(text)) {
            viewModelScope.launch(Dispatchers.IO) {
                repository.saveClipboardEntry(text)
            }
        }
    }

    fun refreshImeStatus() {
        val context = getApplication<Application>()
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val expectedComponent = ComponentName(context, QineInputMethodService::class.java)
        val enabled = imm?.enabledInputMethodList?.any {
            it.component == expectedComponent || it.packageName == context.packageName
        } == true

        val defaultId = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.DEFAULT_INPUT_METHOD
        )
        val isDefault = defaultId == expectedComponent.flattenToShortString() ||
            defaultId == expectedComponent.flattenToString()

        _imeStatus.value = ImeStatus(isEnabled = enabled, isDefault = isDefault)
    }

    fun clearPlayground() {
        _playground.value = PlaygroundTextState()
        keyboardController.resetComposingState(settings.value.autoCapitalize, settings.value.activeLanguage)
    }

    fun copyTextToClipboard(text: String) {
        if (text.isBlank()) return
        clipboardManager?.setPrimaryClip(ClipData.newPlainText("Taklish keyboard", text))
        if (!ContentSafetyFilter.isBlocked(text)) {
            viewModelScope.launch(Dispatchers.IO) {
                repository.saveClipboardEntry(text)
            }
        }
    }

    fun pasteFromClipboardToPlayground(): Boolean {
        val clip = playgroundInputTarget.getPrimaryClipText()
            ?: clipboardEntries.value.firstOrNull()?.content
        if (clip.isNullOrBlank()) return false
        playgroundInputTarget.commitText(clip)
        return true
    }

    fun selectDictionaryLanguage(langCode: String) {
        _selectedDictLang.value = langCode
    }

    fun updateDictionarySearch(query: String) {
        _dictSearchQuery.value = query
    }

    fun addCustomWord(
        languageCode: String,
        word: String,
        latinHint: String,
        onResult: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                repository.addCustomWord(languageCode, word, latinHint)
            }
            onResult(saved)
        }
    }

    fun deleteCustomWord(id: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteWord(id)
        }
    }

    fun addQuickPhrase(languageCode: String, title: String, content: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.addQuickPhrase(languageCode, title, content)
        }
    }

    fun deleteQuickPhrase(id: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteQuickPhrase(id)
        }
    }

    fun toggleClipboardPin(id: Int, pinned: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.toggleClipboardPin(id, pinned)
        }
    }

    fun deleteClipboardEntry(id: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteClipboardEntry(id)
        }
    }

    fun updateFontStyle(style: UnicodeFontStyle) {
        viewModelScope.launch { settingsRepository.updateFontStyle(style) }
    }

    fun updateDecoration(decoration: TextDecorationStyle) {
        viewModelScope.launch { settingsRepository.updateDecoration(decoration) }
    }

    fun updateThemePreset(preset: KeyboardThemePreset) {
        viewModelScope.launch { settingsRepository.updateThemePreset(preset) }
    }

    fun updateKeyShape(shape: KeyShapeStyle) {
        viewModelScope.launch { settingsRepository.updateKeyShape(shape) }
    }

    fun updateFontFace(face: KeyboardFontFace) {
        viewModelScope.launch { settingsRepository.updateKeyboardFontFace(face) }
    }

    fun updateHeightPercent(percent: Int) {
        viewModelScope.launch { settingsRepository.updateHeightPercent(percent) }
    }

    fun updateShowNumberRow(show: Boolean) {
        viewModelScope.launch { settingsRepository.updateShowNumberRow(show) }
    }

    fun updateShowKeyBorders(show: Boolean) {
        viewModelScope.launch { settingsRepository.updateShowKeyBorders(show) }
    }

    fun updateHaptic(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateHapticFeedback(enabled) }
    }

    fun updateSound(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateSoundFeedback(enabled) }
    }

    fun updateAutoCaps(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateAutoCapitalize(enabled) }
    }

    fun updateDoubleSpacePeriod(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateDoubleSpacePeriod(enabled) }
    }

    fun updateBackgroundDimAlpha(alpha: Float) {
        viewModelScope.launch { settingsRepository.updateBackgroundDimAlpha(alpha) }
    }

    fun savePickedBackgroundImage(uri: Uri) {
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                runCatching {
                    val context = getApplication<Application>()
                    val destFile = File(context.filesDir, "qine_kb_bg_${System.currentTimeMillis()}.jpg")
                    context.filesDir.listFiles { _, name -> name.startsWith("qine_kb_bg_") }
                        ?.forEach { it.delete() }
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        destFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                    Uri.fromFile(destFile).toString()
                }.getOrNull()
            }
            if (savedPath != null) {
                settingsRepository.updateCustomBackgroundUri(savedPath)
            }
        }
    }

    fun restoreDefaultWallpaper() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                getApplication<Application>().filesDir
                    .listFiles { _, name -> name.startsWith("qine_kb_bg_") }
                    ?.forEach { it.delete() }
            }
            settingsRepository.updateUseDefaultWallpaper(true)
        }
    }

    fun clearBackgroundImage() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                getApplication<Application>().filesDir
                    .listFiles { _, name -> name.startsWith("qine_kb_bg_") }
                    ?.forEach { it.delete() }
            }
            settingsRepository.updateCustomBackgroundUri(null)
            settingsRepository.updateUseDefaultWallpaper(false)
        }
    }
}
