package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.StudioViewModel
import com.example.ui.screens.PlaygroundScreen
import com.example.ui.screens.SettingsHubScreen
import com.example.ui.theme.QineKeyboardTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_REQUEST_MIC_PERMISSION = "extra_request_mic_permission"
    }

    private var studioViewModel: StudioViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val requestMicOnLaunch = intent?.getBooleanExtra(EXTRA_REQUEST_MIC_PERMISSION, false) == true
        setContent {
            val viewModel: StudioViewModel = viewModel()
            studioViewModel = viewModel
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            QineKeyboardTheme(darkTheme = settings.themePreset.isDark) {
                QineStudioApp(
                    viewModel = viewModel,
                    requestMicOnLaunch = requestMicOnLaunch
                )
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            studioViewModel?.refreshImeStatus()
        }
    }
}

@Composable
fun QineStudioApp(
    viewModel: StudioViewModel,
    requestMicOnLaunch: Boolean = false
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val playgroundState by viewModel.playground.collectAsStateWithLifecycle()
    val runtimeState by viewModel.keyboardRuntimeState.collectAsStateWithLifecycle()
    val imeStatus by viewModel.imeStatus.collectAsStateWithLifecycle()
    val clipboardEntries by viewModel.clipboardEntries.collectAsStateWithLifecycle()
    val quickPhrases by viewModel.quickPhrases.collectAsStateWithLifecycle()
    val recentEmojis by viewModel.recentEmojis.collectAsStateWithLifecycle()
    val selectedDictLang by viewModel.selectedDictLang.collectAsStateWithLifecycle()
    val dictSearchQuery by viewModel.dictSearchQuery.collectAsStateWithLifecycle()
    val dictWords by viewModel.dictionaryWords.collectAsStateWithLifecycle()
    val languageCounts by viewModel.languageCounts.collectAsStateWithLifecycle()

    var showSettings by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshImeStatus()
    }

    if (showSettings) {
        BackHandler {
            showSettings = false
        }
    }

    fun showCopiedMessage(text: String) {
        if (text.isBlank()) return
        viewModel.copyTextToClipboard(text)
        scope.launch {
            snackbarHostState.showSnackbar("ጽሑፉ ወደ ክሊፕቦርድ ተቀድቷል!")
        }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        if (!showSettings) {
            Box(modifier = Modifier.fillMaxSize()) {
                PlaygroundScreen(
                    settings = settings,
                    playgroundState = playgroundState,
                    runtimeState = runtimeState,
                    imeStatus = imeStatus,
                    clipboardEntries = clipboardEntries,
                    quickPhrases = quickPhrases,
                    recentEmojis = recentEmojis,
                    controller = viewModel.keyboardController,
                    onRecordRecentEmoji = viewModel::recordRecentEmoji,
                    onResizeHeightPercent = viewModel::updateHeightPercent,
                    onCopyPlayground = ::showCopiedMessage,
                    onPastePlayground = {
                        val pasted = viewModel.pasteFromClipboardToPlayground()
                        if (!pasted) {
                            scope.launch {
                                snackbarHostState.showSnackbar("ክሊፕቦርዱ ባዶ ነው")
                            }
                        }
                    },
                    onClearPlayground = viewModel::clearPlayground,
                    onTogglePinClipboard = viewModel::toggleClipboardPin,
                    onDeleteClipboard = viewModel::deleteClipboardEntry,
                    onOpenSettings = { showSettings = true },
                    requestMicOnLaunch = requestMicOnLaunch,
                    onShowMessage = { msg ->
                        scope.launch {
                            snackbarHostState.showSnackbar(msg)
                        }
                    }
                )

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 48.dp)
                )
            }
        } else {
            SettingsHubScreen(
                settings = settings,
                selectedDictLang = selectedDictLang,
                dictSearchQuery = dictSearchQuery,
                dictWords = dictWords,
                languageCounts = languageCounts,
                quickPhrases = quickPhrases,
                snackbarHostState = snackbarHostState,
                onBack = { showSettings = false },
                onSelectFontStyle = { style ->
                    viewModel.updateFontStyle(style)
                    scope.launch {
                        snackbarHostState.showSnackbar("ቅርጸ-ቁምፊው (${style.amharicLabel}) ተመርጧል")
                    }
                },
                onSelectDecoration = { deco ->
                    viewModel.updateDecoration(deco)
                    scope.launch {
                        snackbarHostState.showSnackbar("ጌጣጌጡ (${deco.amharicLabel}) ተመርጧል")
                    }
                },
                onCopyStyled = ::showCopiedMessage,
                onSelectTheme = viewModel::updateThemePreset,
                onSelectKeyShape = viewModel::updateKeyShape,
                onSelectFontFace = viewModel::updateFontFace,
                onHeightChange = viewModel::updateHeightPercent,
                onShowNumberRowChange = viewModel::updateShowNumberRow,
                onShowBordersChange = viewModel::updateShowKeyBorders,
                onHapticChange = viewModel::updateHaptic,
                onSoundChange = viewModel::updateSound,
                onAutoCapsChange = viewModel::updateAutoCaps,
                onDoubleSpacePeriodChange = viewModel::updateDoubleSpacePeriod,
                onPickBackgroundUri = viewModel::savePickedBackgroundImage,
                onRestoreDefaultWallpaper = viewModel::restoreDefaultWallpaper,
                onClearBackground = viewModel::clearBackgroundImage,
                onBackgroundDimChange = viewModel::updateBackgroundDimAlpha,
                onSelectDictLanguage = viewModel::selectDictionaryLanguage,
                onSearchDictChange = viewModel::updateDictionarySearch,
                onAddWord = { lang, word, hint ->
                    viewModel.addCustomWord(lang, word, hint) { saved ->
                        scope.launch {
                            if (saved) {
                                snackbarHostState.showSnackbar("«$word» ወደ መዝገቡ ተጨምሯል!")
                            } else {
                                snackbarHostState.showSnackbar("ይህ ቃል ተገቢ ስላልሆነ አይቀመጥም!")
                            }
                        }
                    }
                },
                onDeleteWord = viewModel::deleteCustomWord,
                onAddQuickPhrase = viewModel::addQuickPhrase,
                onDeleteQuickPhrase = viewModel::deleteQuickPhrase
            )
        }
    }
}
