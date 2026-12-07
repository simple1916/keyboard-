package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.sp
import com.example.data.DictionaryWordEntity
import com.example.data.QuickPhraseEntity
import com.example.model.KeyShapeStyle
import com.example.model.KeyboardFontFace
import com.example.model.KeyboardSettings
import com.example.model.KeyboardThemePreset
import com.example.model.TextDecorationStyle
import com.example.model.UnicodeFontStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsHubScreen(
    settings: KeyboardSettings,
    selectedDictLang: String,
    dictSearchQuery: String,
    dictWords: List<DictionaryWordEntity>,
    languageCounts: Map<String, Int>,
    quickPhrases: List<QuickPhraseEntity>,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onSelectFontStyle: (UnicodeFontStyle) -> Unit,
    onSelectDecoration: (TextDecorationStyle) -> Unit,
    onCopyStyled: (String) -> Unit,
    onSelectTheme: (KeyboardThemePreset) -> Unit,
    onSelectKeyShape: (KeyShapeStyle) -> Unit,
    onSelectFontFace: (KeyboardFontFace) -> Unit,
    onHeightChange: (Int) -> Unit,
    onShowNumberRowChange: (Boolean) -> Unit,
    onShowBordersChange: (Boolean) -> Unit,
    onHapticChange: (Boolean) -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onAutoCapsChange: (Boolean) -> Unit,
    onDoubleSpacePeriodChange: (Boolean) -> Unit,
    onPickBackgroundUri: (Uri) -> Unit,
    onRestoreDefaultWallpaper: () -> Unit,
    onClearBackground: () -> Unit,
    onBackgroundDimChange: (Float) -> Unit,
    onSelectDictLanguage: (String) -> Unit,
    onSearchDictChange: (String) -> Unit,
    onAddWord: (String, String, String) -> Unit,
    onDeleteWord: (Int) -> Unit,
    onAddQuickPhrase: (String, String, String) -> Unit,
    onDeleteQuickPhrase: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf("ውበትና መጠን", "ቅርጸ-ቁምፊና ጌጥ", "መዝገበ-ቃላት")

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("የTaklish keyboard ቅንብሮች") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "ወደ መጻፊያ ተመለስ"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(text = title, fontSize = 12.sp, maxLines = 1) },
                        modifier = Modifier.testTag("settings_tab_$idx")
                    )
                }
            }

            when (selectedTab) {
                0 -> ThemeStudioScreen(
                    settings = settings,
                    onSelectTheme = onSelectTheme,
                    onSelectKeyShape = onSelectKeyShape,
                    onSelectFontFace = onSelectFontFace,
                    onHeightChange = onHeightChange,
                    onShowNumberRowChange = onShowNumberRowChange,
                    onShowBordersChange = onShowBordersChange,
                    onHapticChange = onHapticChange,
                    onSoundChange = onSoundChange,
                    onAutoCapsChange = onAutoCapsChange,
                    onDoubleSpacePeriodChange = onDoubleSpacePeriodChange,
                    onPickBackgroundUri = onPickBackgroundUri,
                    onRestoreDefaultWallpaper = onRestoreDefaultWallpaper,
                    onClearBackground = onClearBackground,
                    onBackgroundDimChange = onBackgroundDimChange,
                    modifier = Modifier.weight(1f)
                )

                1 -> StyleLabScreen(
                    settings = settings,
                    onSelectFontStyle = onSelectFontStyle,
                    onSelectDecoration = onSelectDecoration,
                    onCopyStyled = onCopyStyled,
                    modifier = Modifier.weight(1f)
                )

                else -> DictionaryScreen(
                    selectedLanguageCode = selectedDictLang,
                    searchQuery = dictSearchQuery,
                    words = dictWords,
                    languageCounts = languageCounts,
                    quickPhrases = quickPhrases,
                    onSelectLanguage = onSelectDictLanguage,
                    onSearchQueryChange = onSearchDictChange,
                    onAddWord = onAddWord,
                    onDeleteWord = onDeleteWord,
                    onAddQuickPhrase = onAddQuickPhrase,
                    onDeleteQuickPhrase = onDeleteQuickPhrase,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
