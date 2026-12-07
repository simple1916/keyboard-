package com.example.ime

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.data.QineDatabase
import com.example.data.QineRepository
import com.example.data.SettingsRepository
import com.example.engine.ContentSafetyFilter
import com.example.model.KeyboardSettings
import com.example.ui.theme.QineKeyboardTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class QineInputMethodService :
    InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    override val lifecycle: Lifecycle get() = lifecycleRegistry

    private val store = ViewModelStore()
    override val viewModelStore: ViewModelStore get() = store

    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var repository: QineRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var settingsState: StateFlow<KeyboardSettings>
    private lateinit var controller: QineKeyboardController
    private lateinit var voiceSpeechManager: VoiceSpeechManager
    private var clipboardManager: ClipboardManager? = null

    private val clipboardListener = ClipboardManager.OnPrimaryClipChangedListener {
        syncCurrentSystemClip()
    }

    private fun syncCurrentSystemClip() {
        val text = runCatching {
            clipboardManager?.primaryClip
                ?.takeIf { it.itemCount > 0 }
                ?.getItemAt(0)
                ?.coerceToText(this)
                ?.toString()
        }.getOrNull()
        if (!text.isNullOrBlank() && !ContentSafetyFilter.isBlocked(text)) {
            serviceScope.launch(Dispatchers.IO) {
                repository.saveClipboardEntry(text)
            }
        }
    }

    private val imeInputTarget = object : KeyboardInputTarget {
        override fun setComposingText(text: String) {
            currentInputConnection?.setComposingText(text, 1)
        }

        override fun commitText(text: String) {
            currentInputConnection?.commitText(text, 1)
        }

        override fun finishComposingText() {
            currentInputConnection?.finishComposingText()
        }

        override fun deleteSurroundingText(beforeLength: Int) {
            val ic = currentInputConnection ?: return
            val selected = ic.getSelectedText(0)
            if (!selected.isNullOrEmpty()) {
                ic.commitText("", 1)
            } else {
                ic.deleteSurroundingText(beforeLength, 0)
            }
        }

        override fun sendEnterOrAction() {
            val ic = currentInputConnection ?: return
            val info = currentInputEditorInfo
            val action = info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
            val handled = when (action) {
                EditorInfo.IME_ACTION_SEARCH,
                EditorInfo.IME_ACTION_SEND,
                EditorInfo.IME_ACTION_GO,
                EditorInfo.IME_ACTION_DONE,
                EditorInfo.IME_ACTION_NEXT -> ic.performEditorAction(action)
                else -> false
            }
            if (!handled) {
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
            }
        }

        override fun moveCursor(delta: Int) {
            val ic = currentInputConnection ?: return
            val extracted = ic.getExtractedText(ExtractedTextRequest(), 0) ?: return
            val newPos = (extracted.selectionStart + delta).coerceIn(0, extracted.text.length)
            ic.setSelection(newPos, newPos)
        }

        override fun getTextBeforeCursor(maxChars: Int): String {
            return currentInputConnection?.getTextBeforeCursor(maxChars, 0)?.toString().orEmpty()
        }

        override fun copySelectionOrAll(): String? {
            val ic = currentInputConnection ?: return null
            ic.finishComposingText()
            val selected = ic.getSelectedText(0)?.toString()
            if (!selected.isNullOrEmpty()) {
                ic.performContextMenuAction(android.R.id.copy)
                return selected
            }
            val extracted = ic.getExtractedText(ExtractedTextRequest(), 0)?.text?.toString()
            if (!extracted.isNullOrEmpty()) {
                return extracted
            }
            return ic.getTextBeforeCursor(2000, 0)?.toString()?.takeIf { it.isNotEmpty() }
        }

        override fun cutSelectionOrAll(): String? {
            val ic = currentInputConnection ?: return null
            ic.finishComposingText()
            val selected = ic.getSelectedText(0)?.toString()
            if (!selected.isNullOrEmpty()) {
                ic.performContextMenuAction(android.R.id.cut)
                return selected
            }
            val extracted = ic.getExtractedText(ExtractedTextRequest(), 0)?.text?.toString()
            if (!extracted.isNullOrEmpty()) {
                ic.performContextMenuAction(android.R.id.selectAll)
                ic.commitText("", 1)
                return extracted
            }
            return null
        }

        override fun selectAll() {
            val ic = currentInputConnection ?: return
            ic.finishComposingText()
            ic.performContextMenuAction(android.R.id.selectAll)
        }

        override fun getPrimaryClipText(): String? {
            return runCatching {
                clipboardManager?.primaryClip
                    ?.takeIf { it.itemCount > 0 }
                    ?.getItemAt(0)
                    ?.coerceToText(this@QineInputMethodService)
                    ?.toString()
            }.getOrNull()
        }

        override fun setPrimaryClipText(text: String) {
            if (text.isBlank()) return
            runCatching {
                clipboardManager?.setPrimaryClip(ClipData.newPlainText("Taklish keyboard", text))
            }
        }

        override fun sendCtrlShortcut(letter: Char): Boolean {
            val ic = currentInputConnection ?: return false
            val upper = letter.uppercaseChar()
            if (upper !in 'A'..'Z') return false
            ic.finishComposingText()

            return when (upper) {
                'A' -> {
                    ic.performContextMenuAction(android.R.id.selectAll) ||
                        dispatchCtrlKeyChord(ic, KeyEvent.KEYCODE_A)
                }
                'C' -> {
                    val copied = copySelectionOrAll()
                    if (!copied.isNullOrEmpty()) {
                        setPrimaryClipText(copied)
                        if (!ContentSafetyFilter.isBlocked(copied)) {
                            serviceScope.launch(Dispatchers.IO) {
                                repository.saveClipboardEntry(copied)
                            }
                        }
                        true
                    } else {
                        ic.performContextMenuAction(android.R.id.copy) ||
                            dispatchCtrlKeyChord(ic, KeyEvent.KEYCODE_C)
                    }
                }
                'X' -> {
                    val cut = cutSelectionOrAll()
                    if (!cut.isNullOrEmpty()) {
                        setPrimaryClipText(cut)
                        if (!ContentSafetyFilter.isBlocked(cut)) {
                            serviceScope.launch(Dispatchers.IO) {
                                repository.saveClipboardEntry(cut)
                            }
                        }
                        true
                    } else {
                        ic.performContextMenuAction(android.R.id.cut) ||
                            dispatchCtrlKeyChord(ic, KeyEvent.KEYCODE_X)
                    }
                }
                'V' -> {
                    if (ic.performContextMenuAction(android.R.id.paste)) {
                        true
                    } else {
                        val clip = getPrimaryClipText()
                        if (!clip.isNullOrEmpty()) {
                            ic.commitText(clip, 1)
                            true
                        } else {
                            dispatchCtrlKeyChord(ic, KeyEvent.KEYCODE_V)
                        }
                    }
                }
                'Z' -> {
                    ic.performContextMenuAction(android.R.id.undo) ||
                        dispatchCtrlKeyChord(ic, KeyEvent.KEYCODE_Z)
                }
                'Y' -> {
                    ic.performContextMenuAction(android.R.id.redo) ||
                        dispatchCtrlKeyChord(ic, KeyEvent.KEYCODE_Y)
                }
                else -> {
                    val keyCode = KeyEvent.KEYCODE_A + (upper - 'A')
                    dispatchCtrlKeyChord(ic, keyCode)
                }
            }
        }

        private fun dispatchCtrlKeyChord(
            ic: android.view.inputmethod.InputConnection,
            keyCode: Int
        ): Boolean {
            val now = android.os.SystemClock.uptimeMillis()
            val meta = KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON
            val flags = KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE
            val deviceId = android.view.KeyCharacterMap.VIRTUAL_KEYBOARD
            ic.sendKeyEvent(
                KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_CTRL_LEFT, 0, meta, deviceId, 0, flags)
            )
            val sentDown = ic.sendKeyEvent(
                KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, meta, deviceId, 0, flags)
            )
            ic.sendKeyEvent(
                KeyEvent(now + 4, now + 4, KeyEvent.ACTION_UP, keyCode, 0, meta, deviceId, 0, flags)
            )
            ic.sendKeyEvent(
                KeyEvent(now + 4, now + 4, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_CTRL_LEFT, 0, 0, deviceId, 0, flags)
            )
            return sentDown
        }
    }

    private fun moveLifecycleTo(target: Lifecycle.State) {
        if (lifecycleRegistry.currentState != target &&
            lifecycleRegistry.currentState != Lifecycle.State.DESTROYED
        ) {
            lifecycleRegistry.currentState = target
        }
    }

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        moveLifecycleTo(Lifecycle.State.CREATED)

        val db = QineDatabase.getInstance(applicationContext)
        repository = QineRepository(db)
        settingsRepository = SettingsRepository(applicationContext)
        settingsState = settingsRepository.settingsFlow.stateIn(
            scope = serviceScope,
            started = SharingStarted.Eagerly,
            initialValue = KeyboardSettings()
        )
        controller = QineKeyboardController(
            scope = serviceScope,
            repository = repository,
            settingsRepository = settingsRepository,
            inputTarget = imeInputTarget
        )
        voiceSpeechManager = VoiceSpeechManager(
            context = applicationContext,
            onStateChanged = { listening, partial, err, rms ->
                controller.updateVoiceStatus(listening, partial, err, rms)
            },
            onFinalTranscript = { transcript ->
                controller.commitVoiceTranscript(transcript, settingsState.value)
            }
        )

        serviceScope.launch(Dispatchers.IO) {
            repository.ensureSeeded()
        }

        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboardManager?.addPrimaryClipChangedListener(clipboardListener)
        syncCurrentSystemClip()
    }

    override fun onCreateInputView(): View {
        window?.window?.decorView?.let { decor ->
            decor.setViewTreeLifecycleOwner(this)
            decor.setViewTreeViewModelStoreOwner(this)
            decor.setViewTreeSavedStateRegistryOwner(this)
        }
        if (lifecycleRegistry.currentState < Lifecycle.State.STARTED) {
            moveLifecycleTo(Lifecycle.State.STARTED)
        }

        return ComposeView(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setViewTreeLifecycleOwner(this@QineInputMethodService)
            setViewTreeViewModelStoreOwner(this@QineInputMethodService)
            setViewTreeSavedStateRegistryOwner(this@QineInputMethodService)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                val settings by settingsState.collectAsState()
                val runtime by controller.state.collectAsState()
                val clipboard by repository.observeClipboard().collectAsState(initial = emptyList())
                val phrases by repository.observeQuickPhrases().collectAsState(initial = emptyList())
                val recentEmojis by settingsRepository.recentEmojisFlow.collectAsState(initial = emptyList())

                QineKeyboardTheme(darkTheme = settings.themePreset.isDark) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0A0D12))
                    ) {
                    QineKeyboardPanel(
                        settings = settings,
                        runtimeState = runtime,
                        clipboardEntries = clipboard,
                        quickPhrases = phrases,
                        recentEmojis = recentEmojis,
                        controller = controller,
                        onRecordRecentEmoji = { emoji ->
                            serviceScope.launch { settingsRepository.recordRecentEmoji(emoji) }
                        },
                        onResizeHeightPercent = { pct ->
                            serviceScope.launch { settingsRepository.updateHeightPercent(pct) }
                        },
                        onTogglePinClipboard = { id, pinned ->
                            serviceScope.launch(Dispatchers.IO) {
                                repository.toggleClipboardPin(id, pinned)
                            }
                        },
                        onDeleteClipboard = { id ->
                            serviceScope.launch(Dispatchers.IO) {
                                repository.deleteClipboardEntry(id)
                            }
                        },
                        onOpenStudio = {
                            val intent = Intent(this@QineInputMethodService, MainActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            startActivity(intent)
                        },
                        onVoiceClick = {
                            if (controller.state.value.isVoiceBarOpen) {
                                voiceSpeechManager.stopListening()
                                controller.closeVoiceBar()
                            } else if (!voiceSpeechManager.hasRecordAudioPermission()) {
                                val intent = Intent(this@QineInputMethodService, MainActivity::class.java).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    putExtra(MainActivity.EXTRA_REQUEST_MIC_PERMISSION, true)
                                }
                                startActivity(intent)
                            } else {
                                controller.openVoiceBar(settings.activeLanguage)
                                val lang = VoiceRecognitionLang.fromKeyboardLanguage(settings.activeLanguage)
                                voiceSpeechManager.startListening(lang)
                            }
                        },
                        onVoiceSelectLanguage = { lang ->
                            controller.setVoiceLanguage(lang)
                            if (voiceSpeechManager.hasRecordAudioPermission()) {
                                voiceSpeechManager.startListening(lang)
                            }
                        },
                        onVoiceToggleListening = {
                            if (controller.state.value.isVoiceListening) {
                                voiceSpeechManager.stopListening()
                            } else if (!voiceSpeechManager.hasRecordAudioPermission()) {
                                val intent = Intent(this@QineInputMethodService, MainActivity::class.java).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    putExtra(MainActivity.EXTRA_REQUEST_MIC_PERMISSION, true)
                                }
                                startActivity(intent)
                            } else {
                                voiceSpeechManager.startListening(controller.state.value.voiceLang)
                            }
                        },
                        onVoiceClose = {
                            voiceSpeechManager.stopListening()
                            controller.closeVoiceBar()
                        },
                        applyNavigationBarPadding = false
                    )
                        Spacer(
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsBottomHeight(WindowInsets.navigationBars)
                        )
                    }
                }
            }
        }
    }

    override fun onEvaluateInputViewShown(): Boolean {
        super.onEvaluateInputViewShown()
        return true
    }

    override fun onShowInputRequested(flags: Int, configChange: Boolean): Boolean {
        super.onShowInputRequested(flags, configChange)
        return true
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onComputeInsets(outInsets: Insets) {
        super.onComputeInsets(outInsets)
        if (!isFullscreenMode) {
            outInsets.contentTopInsets = outInsets.visibleTopInsets
        }
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        window?.window?.decorView?.let { decor ->
            decor.setViewTreeLifecycleOwner(this)
            decor.setViewTreeViewModelStoreOwner(this)
            decor.setViewTreeSavedStateRegistryOwner(this)
        }
        if (::controller.isInitialized && ::settingsState.isInitialized) {
            controller.resetComposingState(
                autoCapitalize = settingsState.value.autoCapitalize,
                language = settingsState.value.activeLanguage
            )
        }
    }

    override fun onWindowShown() {
        super.onWindowShown()
        moveLifecycleTo(Lifecycle.State.RESUMED)
    }

    override fun onWindowHidden() {
        super.onWindowHidden()
        moveLifecycleTo(Lifecycle.State.STARTED)
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        window?.window?.decorView?.let { decor ->
            decor.setViewTreeLifecycleOwner(this)
            decor.setViewTreeViewModelStoreOwner(this)
            decor.setViewTreeSavedStateRegistryOwner(this)
        }
        moveLifecycleTo(Lifecycle.State.RESUMED)
        controller.resetComposingState(
            autoCapitalize = settingsState.value.autoCapitalize,
            language = settingsState.value.activeLanguage
        )
        syncCurrentSystemClip()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        if (::voiceSpeechManager.isInitialized) {
            voiceSpeechManager.stopListening()
        }
        moveLifecycleTo(Lifecycle.State.STARTED)
    }

    override fun onFinishInput() {
        super.onFinishInput()
        if (::controller.isInitialized) {
            controller.resetComposingState(false)
        }
    }

    override fun onDestroy() {
        if (::voiceSpeechManager.isInitialized) {
            voiceSpeechManager.destroy()
        }
        clipboardManager?.removePrimaryClipChangedListener(clipboardListener)
        moveLifecycleTo(Lifecycle.State.DESTROYED)
        store.clear()
        serviceScope.cancel()
        super.onDestroy()
    }
}
