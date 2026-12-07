package com.example.ime

import android.content.Context
import android.media.AudioManager
import android.net.Uri
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Height
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwipeRight
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ClipboardEntryEntity
import com.example.data.QuickPhraseEntity
import com.example.engine.AmharicTransliterator
import com.example.engine.UnicodeStyleEngine
import com.example.model.KeyboardLanguage
import com.example.model.KeyboardSettings
import com.example.model.OneHandedMode
import com.example.model.TextDecorationStyle
import com.example.model.UnicodeFontStyle
import com.example.ui.theme.FontFaceResolver
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun QineKeyboardPanel(
    settings: KeyboardSettings,
    runtimeState: KeyboardRuntimeState,
    clipboardEntries: List<ClipboardEntryEntity>,
    quickPhrases: List<QuickPhraseEntity>,
    recentEmojis: List<String>,
    controller: QineKeyboardController,
    onRecordRecentEmoji: (String) -> Unit,
    onResizeHeightPercent: (Int) -> Unit,
    onTogglePinClipboard: (Int, Boolean) -> Unit,
    onDeleteClipboard: (Int) -> Unit,
    onOpenStudio: (() -> Unit)? = null,
    onNavigateToSettingsTab: (() -> Unit)? = null,
    onVoiceClick: (() -> Unit)? = null,
    onVoiceSelectLanguage: ((VoiceRecognitionLang) -> Unit)? = null,
    onVoiceToggleListening: (() -> Unit)? = null,
    onVoiceClose: (() -> Unit)? = null,
    applyNavigationBarPadding: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    val preset = settings.themePreset
    val hasCustomPhoto = !settings.customBackgroundUri.isNullOrBlank()
    val hasWallpaper = hasCustomPhoto || settings.useDefaultWallpaper

    val bgColor = if (hasWallpaper) Color(0xFF0A0D13) else Color(preset.backgroundHex)
    val keyBg = when {
        hasWallpaper && !preset.isDark -> Color(0xFF151C26).copy(alpha = 0.72f)
        hasWallpaper -> Color(preset.keyBgHex).copy(alpha = 0.74f)
        else -> Color(preset.keyBgHex)
    }
    val specialKeyBg = when {
        hasWallpaper && !preset.isDark -> Color(0xFF212B3A).copy(alpha = 0.80f)
        hasWallpaper -> Color(preset.specialKeyBgHex).copy(alpha = 0.82f)
        else -> Color(preset.specialKeyBgHex)
    }
    val accent = Color(preset.accentHex)
    val keyText = if (hasWallpaper && !preset.isDark) Color(0xFFF7F9FC) else Color(preset.keyTextHex)
    val subtleText = if (hasWallpaper && !preset.isDark) Color(0xFFB7C2D4) else Color(preset.subtleTextHex)

    val fontFamily = remember(settings.keyboardFontFace) {
        FontFaceResolver.resolve(settings.keyboardFontFace)
    }

    val heightScale = settings.keyboardHeightPercent / 100f
    val keyHeight = (48f * heightScale).dp
    val cornerRadius = settings.keyShapeStyle.cornerRadiusDp.dp

    var showLanguagePickerStrip by remember { mutableStateOf(false) }
    var showFeatureHubStrip by remember { mutableStateOf(false) }
    var showInlineResizer by remember { mutableStateOf(false) }
    var forceToolbarVisible by remember { mutableStateOf(false) }

    fun triggerFeedback(isStrong: Boolean = false) {
        if (settings.hapticFeedback) {
            view.performHapticFeedback(
                if (isStrong) HapticFeedbackConstants.LONG_PRESS
                else HapticFeedbackConstants.KEYBOARD_TAP
            )
        }
        if (settings.soundFeedback) {
            audioManager?.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD, 0.6f)
        }
    }

    val baseModifier = modifier
        .fillMaxWidth()
        .background(bgColor)
        .let { if (applyNavigationBarPadding) it.navigationBarsPadding() else it }

    Box(modifier = baseModifier) {
        if (hasCustomPhoto) {
            AsyncImage(
                model = Uri.parse(settings.customBackgroundUri),
                contentDescription = "የኪቦርድ ጀርባ ምስል",
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color(0xFF070A10).copy(alpha = settings.backgroundDimAlpha))
            )
        } else if (settings.useDefaultWallpaper) {
            Image(
                painter = painterResource(id = R.drawable.bg_qine_default),
                contentDescription = "ነባሪ የኪቦርድ ጀርባ ምስል",
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color(0xFF070A10).copy(alpha = settings.backgroundDimAlpha))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 5.dp, vertical = 6.dp)
        ) {
            // 1. Top Strip: Either 5-Icon Classic Toolbar OR Live Suggestions / Fidel 7-Order Ribbon
            val showSuggestions = !forceToolbarVisible &&
                (runtimeState.suggestions.isNotEmpty() || runtimeState.fidelOrders.isNotEmpty())

            if (showSuggestions) {
                ActiveInputTopStrip(
                    settings = settings,
                    runtimeState = runtimeState,
                    keyBg = keyBg,
                    specialKeyBg = specialKeyBg,
                    accent = accent,
                    keyText = keyText,
                    fontFamily = fontFamily,
                    onBackToToolbar = {
                        triggerFeedback()
                        forceToolbarVisible = true
                    },
                    onSelectFidelOrder = { orderChar ->
                        triggerFeedback()
                        controller.onSelectFidelOrder(orderChar, settings)
                    },
                    onSelectSuggestion = { word ->
                        triggerFeedback()
                        controller.onSuggestionSelected(word, settings)
                    }
                )
            } else {
                ClassicFiveIconToolbar(
                    settings = settings,
                    runtimeState = runtimeState,
                    keyBg = keyBg,
                    accent = accent,
                    subtleText = subtleText,
                    keyText = keyText,
                    showFeatureHub = showFeatureHubStrip,
                    showTranslateBar = runtimeState.isTranslateBarOpen,
                    showVoiceBar = runtimeState.isVoiceBarOpen || runtimeState.isVoiceListening,
                    ctrlMode = runtimeState.ctrlMode,
                    onToggleGridHub = {
                        triggerFeedback()
                        forceToolbarVisible = false
                        showLanguagePickerStrip = false
                        showFeatureHubStrip = !showFeatureHubStrip
                    },
                    onToggleCtrl = {
                        triggerFeedback()
                        forceToolbarVisible = false
                        showFeatureHubStrip = false
                        showLanguagePickerStrip = false
                        controller.onToggleCtrlMode()
                    },
                    onClipboardClick = {
                        triggerFeedback()
                        forceToolbarVisible = false
                        showFeatureHubStrip = false
                        showLanguagePickerStrip = false
                        controller.onSelectDrawerTab(KeyboardDrawerTab.CLIPBOARD)
                    },
                    onVoiceClick = {
                        triggerFeedback()
                        forceToolbarVisible = false
                        showFeatureHubStrip = false
                        showLanguagePickerStrip = false
                        onVoiceClick?.invoke()
                    },
                    onTranslateClick = {
                        triggerFeedback()
                        forceToolbarVisible = false
                        showFeatureHubStrip = false
                        showLanguagePickerStrip = false
                        controller.onToggleTranslateBar(settings)
                    },
                    onSettingsClick = {
                        triggerFeedback()
                        if (onOpenStudio != null) {
                            onOpenStudio()
                        } else if (onNavigateToSettingsTab != null) {
                            onNavigateToSettingsTab()
                        } else {
                            showFeatureHubStrip = !showFeatureHubStrip
                        }
                    },
                    onQuickStyleCircleClick = {
                        triggerFeedback()
                        forceToolbarVisible = false
                        val nextTab = if (runtimeState.drawerTab == KeyboardDrawerTab.FONT_STYLES) {
                            KeyboardDrawerTab.DECORATIONS
                        } else {
                            KeyboardDrawerTab.FONT_STYLES
                        }
                        controller.onSelectDrawerTab(nextTab)
                    }
                )
            }

            // Inline PC Ctrl + A..Z Quick Bar & Status Notice
            AnimatedVisibility(
                visible = runtimeState.ctrlMode != CtrlMode.OFF || !runtimeState.ctrlStatusNotice.isNullOrBlank()
            ) {
                CtrlQuickStrip(
                    ctrlMode = runtimeState.ctrlMode,
                    statusNotice = runtimeState.ctrlStatusNotice,
                    keyBg = keyBg,
                    specialKeyBg = specialKeyBg,
                    accent = accent,
                    keyText = keyText,
                    subtleText = subtleText,
                    fontFamily = fontFamily,
                    onToggleLock = {
                        triggerFeedback()
                        controller.onToggleCtrlMode(longPressLock = true)
                    },
                    onExecuteShortcut = { letter ->
                        triggerFeedback()
                        controller.onExecuteCtrlShortcut(letter, settings)
                    },
                    onOpenFullGrid = {
                        triggerFeedback()
                        controller.onSelectDrawerTab(KeyboardDrawerTab.CTRL_SHORTCUTS)
                    },
                    onDismiss = {
                        triggerFeedback()
                        controller.onDisableCtrlMode()
                    }
                )
            }

            // Inline Voice-to-Text Bar (above keys)
            AnimatedVisibility(visible = runtimeState.isVoiceBarOpen) {
                VoiceInputBar(
                    runtimeState = runtimeState,
                    keyBg = keyBg,
                    specialKeyBg = specialKeyBg,
                    accent = accent,
                    keyText = keyText,
                    subtleText = subtleText,
                    fontFamily = fontFamily,
                    onSelectVoiceLang = { lang ->
                        triggerFeedback()
                        onVoiceSelectLanguage?.invoke(lang)
                    },
                    onToggleListening = {
                        triggerFeedback()
                        onVoiceToggleListening?.invoke()
                    },
                    onClose = {
                        triggerFeedback()
                        onVoiceClose?.invoke()
                    }
                )
            }

            // Inline Google Translate Bar (above keys)
            AnimatedVisibility(visible = runtimeState.isTranslateBarOpen) {
                GoogleTranslateBar(
                    runtimeState = runtimeState,
                    keyBg = keyBg,
                    specialKeyBg = specialKeyBg,
                    accent = accent,
                    keyText = keyText,
                    subtleText = subtleText,
                    fontFamily = fontFamily,
                    onChangeLanguages = { src, tgt ->
                        triggerFeedback()
                        controller.onChangeTranslateLanguages(src, tgt)
                    },
                    onSwapLanguages = {
                        triggerFeedback()
                        controller.onSwapTranslateLanguages()
                    },
                    onPasteFromClipboard = {
                        triggerFeedback()
                        controller.onPasteIntoTranslate()
                    },
                    onClearInput = {
                        triggerFeedback()
                        controller.onClearTranslateInput()
                    },
                    onTranslateNow = {
                        triggerFeedback()
                        controller.triggerGoogleTranslateNow()
                    },
                    onCommitTranslation = {
                        triggerFeedback()
                        controller.commitTranslatedResult(settings)
                    },
                    onClose = {
                        triggerFeedback()
                        controller.onToggleTranslateBar(settings)
                    }
                )
            }

            // Expandable 4-language bar (when user taps center Translate/Language icon or long-presses Globe)
            AnimatedVisibility(visible = showLanguagePickerStrip) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    KeyboardLanguage.entries.forEach { lang ->
                        val selected = lang == settings.activeLanguage
                        Surface(
                            color = if (selected) accent else keyBg,
                            shape = RoundedCornerShape(18.dp),
                            shadowElevation = 1.dp,
                            modifier = Modifier
                                .clickable {
                                    triggerFeedback()
                                    controller.onSelectLanguage(lang, settings)
                                    showLanguagePickerStrip = false
                                }
                                .testTag("lang_chip_${lang.code}")
                        ) {
                            Text(
                                text = lang.displayName,
                                color = if (selected) Color.White else keyText,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontFamily = fontFamily,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Expandable Feature Hub (when user taps top-left 4-squares Grid icon)
            AnimatedVisibility(visible = showFeatureHubStrip) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HubChip(
                        label = "ቅርጸ-ቁምፊ (Aa)",
                        active = runtimeState.drawerTab == KeyboardDrawerTab.FONT_STYLES ||
                            settings.activeFontStyle != UnicodeFontStyle.NORMAL,
                        accent = accent,
                        keyBg = keyBg,
                        keyText = keyText,
                        onClick = {
                            triggerFeedback()
                            showFeatureHubStrip = false
                            controller.onSelectDrawerTab(KeyboardDrawerTab.FONT_STYLES)
                        }
                    )
                    HubChip(
                        label = "ጌጣጌጥ (✨)",
                        active = runtimeState.drawerTab == KeyboardDrawerTab.DECORATIONS ||
                            settings.activeDecoration != TextDecorationStyle.NONE,
                        accent = accent,
                        keyBg = keyBg,
                        keyText = keyText,
                        onClick = {
                            triggerFeedback()
                            showFeatureHubStrip = false
                            controller.onSelectDrawerTab(KeyboardDrawerTab.DECORATIONS)
                        }
                    )
                    HubChip(
                        label = "ኢሞጂ 😊",
                        active = runtimeState.drawerTab == KeyboardDrawerTab.EMOJI,
                        accent = accent,
                        keyBg = keyBg,
                        keyText = keyText,
                        onClick = {
                            triggerFeedback()
                            showFeatureHubStrip = false
                            controller.onSelectDrawerTab(KeyboardDrawerTab.EMOJI)
                        }
                    )
                    HubChip(
                        label = "ፈጣን መልዕክት ⚡",
                        active = runtimeState.drawerTab == KeyboardDrawerTab.QUICK_PHRASES,
                        accent = accent,
                        keyBg = keyBg,
                        keyText = keyText,
                        onClick = {
                            triggerFeedback()
                            showFeatureHubStrip = false
                            controller.onSelectDrawerTab(KeyboardDrawerTab.QUICK_PHRASES)
                        }
                    )
                    HubChip(
                        label = "የአንድ እጅ ✋",
                        active = settings.oneHandedMode != OneHandedMode.NONE,
                        accent = accent,
                        keyBg = keyBg,
                        keyText = keyText,
                        onClick = {
                            triggerFeedback()
                            showFeatureHubStrip = false
                            controller.onToggleOneHandedMode(settings.oneHandedMode)
                        }
                    )
                    HubChip(
                        label = "መጠን (${settings.keyboardHeightPercent}%)",
                        active = showInlineResizer,
                        accent = accent,
                        keyBg = keyBg,
                        keyText = keyText,
                        onClick = {
                            triggerFeedback()
                            showInlineResizer = !showInlineResizer
                        }
                    )
                    HubChip(
                        label = "Ctrl (A–Z) ⌨️",
                        active = runtimeState.ctrlMode != CtrlMode.OFF ||
                            runtimeState.drawerTab == KeyboardDrawerTab.CTRL_SHORTCUTS,
                        accent = accent,
                        keyBg = keyBg,
                        keyText = keyText,
                        onClick = {
                            triggerFeedback()
                            showFeatureHubStrip = false
                            controller.onSelectDrawerTab(KeyboardDrawerTab.CTRL_SHORTCUTS)
                        }
                    )
                    HubChip(
                        label = "ድምጽ → ጽሑፍ 🎙️",
                        active = runtimeState.isVoiceBarOpen,
                        accent = accent,
                        keyBg = keyBg,
                        keyText = keyText,
                        onClick = {
                            triggerFeedback()
                            showFeatureHubStrip = false
                            onVoiceClick?.invoke()
                        }
                    )
                    HubChip(
                        label = "ቋንቋ 🌐",
                        active = showLanguagePickerStrip,
                        accent = accent,
                        keyBg = keyBg,
                        keyText = keyText,
                        onClick = {
                            triggerFeedback()
                            showFeatureHubStrip = false
                            showLanguagePickerStrip = !showLanguagePickerStrip
                        }
                    )
                }
            }

            // Live Inline Keyboard Resize Bar
            AnimatedVisibility(visible = showInlineResizer) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .background(keyBg, RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Height,
                        contentDescription = "የኪቦርድ መጠን",
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${settings.keyboardHeightPercent}%",
                        color = keyText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Slider(
                        value = settings.keyboardHeightPercent.toFloat(),
                        onValueChange = { onResizeHeightPercent(it.toInt()) },
                        valueRange = 75f..135f,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        color = accent.copy(alpha = 0.16f),
                        shape = CircleShape,
                        modifier = Modifier.clickable { showInlineResizer = false }
                    ) {
                        Text(
                            text = "እሺ",
                            color = accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            // 2. Main Area: Drawer OR Crisp Key Grid
            if (runtimeState.drawerTab != KeyboardDrawerTab.NONE) {
                val baseGridHeight = (keyHeight * if (settings.showNumberRow) 5 else 4) + 26.dp
                val drawerHeight = if (runtimeState.drawerTab == KeyboardDrawerTab.EMOJI) {
                    maxOf(baseGridHeight, 300.dp)
                } else {
                    baseGridHeight
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(drawerHeight)
                ) {
                    when (runtimeState.drawerTab) {
                        KeyboardDrawerTab.FONT_STYLES -> FontStyleDrawer(
                            activeStyle = settings.activeFontStyle,
                            keyBg = keyBg,
                            accent = accent,
                            keyText = keyText,
                            subtleText = subtleText,
                            fontFamily = fontFamily,
                            onSelect = {
                                triggerFeedback()
                                controller.onSelectFontStyle(it)
                            },
                            onClose = { controller.onSelectDrawerTab(KeyboardDrawerTab.NONE) }
                        )

                        KeyboardDrawerTab.DECORATIONS -> DecorationDrawer(
                            activeDecoration = settings.activeDecoration,
                            keyBg = keyBg,
                            accent = accent,
                            keyText = keyText,
                            subtleText = subtleText,
                            fontFamily = fontFamily,
                            onSelect = {
                                triggerFeedback()
                                controller.onSelectDecoration(it)
                            },
                            onClose = { controller.onSelectDrawerTab(KeyboardDrawerTab.NONE) }
                        )

                        KeyboardDrawerTab.EMOJI -> EmojiPickerDrawer(
                            recentEmojis = recentEmojis,
                            keyBg = keyBg,
                            specialKeyBg = specialKeyBg,
                            accent = accent,
                            keyText = keyText,
                            subtleText = subtleText,
                            fontFamily = fontFamily,
                            onPickEmoji = { emoji ->
                                triggerFeedback()
                                onRecordRecentEmoji(emoji)
                                controller.onInsertDirectSnippet(emoji, settings, false)
                            },
                            onBackspace = {
                                triggerFeedback()
                                controller.onBackspacePressed(settings)
                            },
                            onOpenFontStyles = {
                                triggerFeedback()
                                controller.onSelectDrawerTab(KeyboardDrawerTab.FONT_STYLES)
                            },
                            onClose = { controller.onSelectDrawerTab(KeyboardDrawerTab.NONE) }
                        )

                        KeyboardDrawerTab.CLIPBOARD -> ClipboardDrawer(
                            entries = clipboardEntries,
                            statusNotice = runtimeState.clipboardStatusNotice,
                            keyBg = keyBg,
                            specialKeyBg = specialKeyBg,
                            accent = accent,
                            keyText = keyText,
                            subtleText = subtleText,
                            fontFamily = fontFamily,
                            onCopy = {
                                triggerFeedback()
                                controller.onCopyFromField()
                            },
                            onCut = {
                                triggerFeedback()
                                controller.onCutFromField()
                            },
                            onPasteLatest = {
                                triggerFeedback()
                                controller.onPasteLatestClipboard(settings, clipboardEntries.firstOrNull()?.content)
                            },
                            onSelectAll = {
                                triggerFeedback()
                                controller.onSelectAllInField()
                            },
                            onClearUnpinned = {
                                triggerFeedback()
                                controller.onClearUnpinnedClipboard()
                            },
                            onPaste = { text ->
                                triggerFeedback()
                                controller.onInsertDirectSnippet(text, settings, false)
                            },
                            onTogglePin = onTogglePinClipboard,
                            onDelete = onDeleteClipboard,
                            onClose = { controller.onSelectDrawerTab(KeyboardDrawerTab.NONE) }
                        )

                        KeyboardDrawerTab.QUICK_PHRASES -> QuickPhrasesDrawer(
                            phrases = quickPhrases,
                            keyBg = keyBg,
                            accent = accent,
                            keyText = keyText,
                            subtleText = subtleText,
                            fontFamily = fontFamily,
                            onInsert = { text ->
                                triggerFeedback()
                                controller.onInsertDirectSnippet(text, settings, true)
                            },
                            onClose = { controller.onSelectDrawerTab(KeyboardDrawerTab.NONE) }
                        )

                        KeyboardDrawerTab.CTRL_SHORTCUTS -> CtrlShortcutsDrawer(
                            ctrlMode = runtimeState.ctrlMode,
                            statusNotice = runtimeState.ctrlStatusNotice,
                            keyBg = keyBg,
                            specialKeyBg = specialKeyBg,
                            accent = accent,
                            keyText = keyText,
                            subtleText = subtleText,
                            fontFamily = fontFamily,
                            onExecuteShortcut = { letter ->
                                triggerFeedback()
                                controller.onExecuteCtrlShortcut(letter, settings)
                            },
                            onActivateCtrlKeys = {
                                triggerFeedback()
                                controller.onToggleCtrlMode(longPressLock = true)
                            },
                            onClose = { controller.onSelectDrawerTab(KeyboardDrawerTab.NONE) }
                        )

                        KeyboardDrawerTab.NONE -> Unit
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (settings.oneHandedMode == OneHandedMode.RIGHT) {
                        OneHandedRail(
                            isLeftDock = false,
                            accent = accent,
                            subtleText = subtleText,
                            specialKeyBg = specialKeyBg,
                            onExpand = {
                                triggerFeedback()
                                controller.onToggleOneHandedMode(OneHandedMode.LEFT)
                            },
                            onFlip = {
                                triggerFeedback()
                                controller.onToggleOneHandedMode(OneHandedMode.RIGHT)
                            }
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        if (runtimeState.layer != KeyboardLayer.LETTERS) {
                            SymbolsLayout(
                                layer = runtimeState.layer,
                                settings = settings,
                                keyHeight = keyHeight,
                                cornerRadius = cornerRadius,
                                keyBg = keyBg,
                                specialKeyBg = specialKeyBg,
                                accent = accent,
                                keyText = keyText,
                                subtleText = subtleText,
                                fontFamily = fontFamily,
                                onKeyTap = { symbol ->
                                    forceToolbarVisible = false
                                    triggerFeedback()
                                    controller.onKeyCharacter(symbol, settings)
                                },
                                onToggleSecondary = {
                                    triggerFeedback()
                                    controller.onToggleSecondarySymbols()
                                },
                                onBackToLetters = {
                                    triggerFeedback()
                                    controller.onToggleSymbolsLayer()
                                },
                                onBackspace = {
                                    forceToolbarVisible = false
                                    triggerFeedback()
                                    controller.onBackspacePressed(settings)
                                },
                                onSpace = {
                                    forceToolbarVisible = false
                                    triggerFeedback()
                                    controller.onSpacePressed(settings)
                                },
                                onEnter = {
                                    forceToolbarVisible = false
                                    triggerFeedback()
                                    controller.onEnterPressed(settings)
                                },
                                onCursorSwipe = { controller.onCursorSwipe(it) }
                            )
                        } else if (settings.activeLanguage == KeyboardLanguage.AMHARIC_FIDEL) {
                            DirectFidelLayout(
                                settings = settings,
                                keyHeight = keyHeight,
                                cornerRadius = cornerRadius,
                                keyBg = keyBg,
                                specialKeyBg = specialKeyBg,
                                accent = accent,
                                keyText = keyText,
                                subtleText = subtleText,
                                fontFamily = fontFamily,
                                onFidelBaseTap = { baseChar ->
                                    forceToolbarVisible = false
                                    triggerFeedback()
                                    controller.onKeyCharacter(baseChar.toString(), settings)
                                },
                                onPunctuation = { p ->
                                    forceToolbarVisible = false
                                    triggerFeedback()
                                    controller.onPunctuationOrSymbol(p, settings)
                                },
                                onOpenEmoji = {
                                    triggerFeedback(true)
                                    controller.onSelectDrawerTab(KeyboardDrawerTab.EMOJI)
                                },
                                onToggleSymbols = {
                                    triggerFeedback()
                                    controller.onToggleSymbolsLayer()
                                },
                                onCycleLanguage = {
                                    triggerFeedback()
                                    controller.onCycleLanguage(settings)
                                },
                                onOpenLanguageStrip = {
                                    triggerFeedback(true)
                                    showLanguagePickerStrip = !showLanguagePickerStrip
                                },
                                onBackspace = {
                                    forceToolbarVisible = false
                                    triggerFeedback()
                                    controller.onBackspacePressed(settings)
                                },
                                onSpace = {
                                    forceToolbarVisible = false
                                    triggerFeedback()
                                    controller.onSpacePressed(settings)
                                },
                                onEnter = {
                                    forceToolbarVisible = false
                                    triggerFeedback()
                                    controller.onEnterPressed(settings)
                                },
                                onCursorSwipe = { controller.onCursorSwipe(it) }
                            )
                        } else {
                            QwertyLayout(
                                settings = settings,
                                shiftMode = runtimeState.shiftMode,
                                ctrlMode = runtimeState.ctrlMode,
                                keyHeight = keyHeight,
                                cornerRadius = cornerRadius,
                                keyBg = keyBg,
                                specialKeyBg = specialKeyBg,
                                accent = accent,
                                keyText = keyText,
                                subtleText = subtleText,
                                fontFamily = fontFamily,
                                onCharTap = { ch ->
                                    forceToolbarVisible = false
                                    triggerFeedback()
                                    controller.onKeyCharacter(ch, settings)
                                },
                                onLongPressDigit = { digit ->
                                    forceToolbarVisible = false
                                    triggerFeedback(true)
                                    controller.onPunctuationOrSymbol(digit, settings)
                                },
                                onPunctuation = { p ->
                                    forceToolbarVisible = false
                                    triggerFeedback()
                                    controller.onPunctuationOrSymbol(p, settings)
                                },
                                onOpenEmoji = {
                                    triggerFeedback(true)
                                    controller.onSelectDrawerTab(KeyboardDrawerTab.EMOJI)
                                },
                                onShift = {
                                    triggerFeedback()
                                    controller.onShiftPressed()
                                },
                                onToggleSymbols = {
                                    triggerFeedback()
                                    controller.onToggleSymbolsLayer()
                                },
                                onCycleLanguage = {
                                    triggerFeedback()
                                    controller.onCycleLanguage(settings)
                                },
                                onOpenLanguageStrip = {
                                    triggerFeedback(true)
                                    showLanguagePickerStrip = !showLanguagePickerStrip
                                },
                                onBackspace = {
                                    forceToolbarVisible = false
                                    triggerFeedback()
                                    controller.onBackspacePressed(settings)
                                },
                                onSpace = {
                                    forceToolbarVisible = false
                                    triggerFeedback()
                                    controller.onSpacePressed(settings)
                                },
                                onEnter = {
                                    forceToolbarVisible = false
                                    triggerFeedback()
                                    controller.onEnterPressed(settings)
                                },
                                onCursorSwipe = { controller.onCursorSwipe(it) }
                            )
                        }
                    }

                    if (settings.oneHandedMode == OneHandedMode.LEFT) {
                        OneHandedRail(
                            isLeftDock = true,
                            accent = accent,
                            subtleText = subtleText,
                            specialKeyBg = specialKeyBg,
                            onExpand = {
                                triggerFeedback()
                                controller.onToggleOneHandedMode(OneHandedMode.LEFT)
                            },
                            onFlip = {
                                triggerFeedback()
                                controller.onToggleOneHandedMode(OneHandedMode.NONE)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClassicFiveIconToolbar(
    settings: KeyboardSettings,
    runtimeState: KeyboardRuntimeState,
    keyBg: Color,
    accent: Color,
    subtleText: Color,
    keyText: Color,
    showFeatureHub: Boolean,
    showTranslateBar: Boolean,
    showVoiceBar: Boolean,
    ctrlMode: CtrlMode,
    onToggleGridHub: () -> Unit,
    onToggleCtrl: () -> Unit,
    onClipboardClick: () -> Unit,
    onVoiceClick: () -> Unit,
    onTranslateClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onQuickStyleCircleClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(
            onClick = onToggleGridHub,
            modifier = Modifier
                .size(36.dp)
                .testTag("toolbar_grid_hub")
        ) {
            Icon(
                imageVector = Icons.Filled.GridView,
                contentDescription = "ተጨማሪ መሣሪያዎች",
                tint = if (showFeatureHub) accent else subtleText,
                modifier = Modifier.size(20.dp)
            )
        }

        // Computer-style Ctrl modifier pill (Ctrl + A..Z)
        val ctrlActive = ctrlMode != CtrlMode.OFF
        Surface(
            color = if (ctrlActive) accent else keyBg.copy(alpha = 0.85f),
            shape = RoundedCornerShape(10.dp),
            shadowElevation = if (ctrlActive) 2.dp else 0.5.dp,
            border = BorderStroke(
                width = 0.75.dp,
                color = if (ctrlActive) accent else subtleText.copy(alpha = 0.3f)
            ),
            modifier = Modifier
                .height(30.dp)
                .clickable(onClick = onToggleCtrl)
                .testTag("toolbar_ctrl_toggle")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 9.dp)
            ) {
                Text(
                    text = if (ctrlMode == CtrlMode.LOCKED) "CTRL🔒" else "Ctrl",
                    color = if (ctrlActive) Color.White else keyText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        IconButton(
            onClick = onClipboardClick,
            modifier = Modifier
                .size(36.dp)
                .testTag("toolbar_clipboard")
        ) {
            Icon(
                imageVector = Icons.Filled.ContentPaste,
                contentDescription = "ክሊፕቦርድ",
                tint = if (runtimeState.drawerTab == KeyboardDrawerTab.CLIPBOARD) accent else subtleText,
                modifier = Modifier.size(19.dp)
            )
        }

        IconButton(
            onClick = onVoiceClick,
            modifier = Modifier
                .size(36.dp)
                .testTag("toolbar_voice_mic")
        ) {
            Icon(
                imageVector = Icons.Filled.Mic,
                contentDescription = "ድምጽ ወደ ጽሑፍ",
                tint = if (showVoiceBar) Color(0xFFE53935) else subtleText,
                modifier = Modifier.size(21.dp)
            )
        }

        IconButton(
            onClick = onTranslateClick,
            modifier = Modifier
                .size(38.dp)
                .testTag("toolbar_translate")
        ) {
            Icon(
                imageVector = Icons.Filled.Translate,
                contentDescription = "Google Translate",
                tint = if (showTranslateBar) accent else subtleText,
                modifier = Modifier.size(21.dp)
            )
        }

        IconButton(
            onClick = onSettingsClick,
            modifier = Modifier
                .size(38.dp)
                .testTag("toolbar_settings")
        ) {
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = "ቅንብሮች",
                tint = subtleText,
                modifier = Modifier.size(21.dp)
            )
        }

        // Far-right elevated circular button matching reference layout
        val styleActive = settings.activeFontStyle != UnicodeFontStyle.NORMAL ||
            settings.activeDecoration != TextDecorationStyle.NONE ||
            runtimeState.drawerTab == KeyboardDrawerTab.FONT_STYLES ||
            runtimeState.drawerTab == KeyboardDrawerTab.DECORATIONS
        Surface(
            color = if (styleActive) accent else keyBg,
            shape = CircleShape,
            shadowElevation = 2.dp,
            modifier = Modifier
                .size(38.dp)
                .clickable(onClick = onQuickStyleCircleClick)
                .testTag("toolbar_font_style")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = "ቅርጸ-ቁምፊ እና ጌጣጌጥ",
                    tint = if (styleActive) Color.White else keyText,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun ActiveInputTopStrip(
    settings: KeyboardSettings,
    runtimeState: KeyboardRuntimeState,
    keyBg: Color,
    specialKeyBg: Color,
    accent: Color,
    keyText: Color,
    fontFamily: FontFamily,
    onBackToToolbar: () -> Unit,
    onSelectFidelOrder: (String) -> Unit,
    onSelectSuggestion: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (runtimeState.fidelOrders.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(specialKeyBg.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 4.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                runtimeState.fidelOrders.forEach { orderChar ->
                    val styledOrder = UnicodeStyleEngine.styleText(
                        orderChar,
                        settings.activeFontStyle,
                        TextDecorationStyle.NONE
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectFidelOrder(orderChar) }
                            .testTag("fidel_order_$orderChar")
                    ) {
                        Text(
                            text = styledOrder,
                            color = accent,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = fontFamily
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBackToToolbar)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "መሣሪያዎች",
                    tint = keyText.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp)
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (settings.activeLanguage == KeyboardLanguage.AMHARIC_PHONETIC &&
                    runtimeState.composingRaw.isNotEmpty()
                ) {
                    Surface(
                        color = accent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "${runtimeState.composingRaw} →",
                            color = accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }

                runtimeState.suggestions.forEachIndexed { index, suggestion ->
                    val styledPreview = UnicodeStyleEngine.styleText(
                        suggestion,
                        settings.activeFontStyle,
                        settings.activeDecoration
                    )
                    Surface(
                        color = if (index == 0) keyBg else Color.Transparent,
                        shape = RoundedCornerShape(8.dp),
                        shadowElevation = if (index == 0) 1.dp else 0.dp,
                        modifier = Modifier
                            .clickable { onSelectSuggestion(suggestion) }
                            .testTag("suggestion_chip_$index")
                    ) {
                        Text(
                            text = styledPreview,
                            color = if (index == 0) accent else keyText,
                            fontSize = 15.sp,
                            fontWeight = if (index == 0) FontWeight.Bold else FontWeight.Medium,
                            fontFamily = fontFamily,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HubChip(
    label: String,
    active: Boolean,
    accent: Color,
    keyBg: Color,
    keyText: Color,
    onClick: () -> Unit
) {
    Surface(
        color = if (active) accent else keyBg,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 1.dp,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = if (active) Color.White else keyText,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun QwertyLayout(
    settings: KeyboardSettings,
    shiftMode: ShiftMode,
    ctrlMode: CtrlMode,
    keyHeight: Dp,
    cornerRadius: Dp,
    keyBg: Color,
    specialKeyBg: Color,
    accent: Color,
    keyText: Color,
    subtleText: Color,
    fontFamily: FontFamily,
    onCharTap: (String) -> Unit,
    onLongPressDigit: (String) -> Unit,
    onPunctuation: (String) -> Unit,
    onOpenEmoji: () -> Unit,
    onShift: () -> Unit,
    onToggleSymbols: () -> Unit,
    onCycleLanguage: () -> Unit,
    onOpenLanguageStrip: () -> Unit,
    onBackspace: () -> Unit,
    onSpace: () -> Unit,
    onEnter: () -> Unit,
    onCursorSwipe: (Int) -> Unit
) {
    val row1 = listOf(
        "q" to "1", "w" to "2", "e" to "3", "r" to "4", "t" to "5",
        "y" to "6", "u" to "7", "i" to "8", "o" to "9", "p" to "0"
    )
    val row2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
    val row3 = listOf("z", "x", "c", "v", "b", "n", "m")
    val isCtrlActive = ctrlMode != CtrlMode.OFF

    if (settings.showNumberRow) {
        NumberRow(
            keyHeight = keyHeight * 0.80f,
            cornerRadius = cornerRadius,
            keyBg = keyBg,
            keyText = keyText,
            fontFamily = fontFamily,
            onNumberTap = onPunctuation
        )
    }

    // Row 1: q¹ w² e³ r⁴ t⁵ y⁶ u⁷ i⁸ o⁹ p⁰
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        row1.forEach { (key, digit) ->
            val label = if (isCtrlActive) key.uppercase() else formatKeyCap(key, shiftMode, settings)
            val cornerHint = when {
                isCtrlActive -> "^${key.uppercase()}"
                settings.activeLanguage == KeyboardLanguage.AMHARIC_PHONETIC ->
                    "${AmharicTransliterator.transliterate(key)} $digit"
                else -> digit
            }
            CharacterKey(
                label = label,
                topRightHint = cornerHint,
                keyHeight = keyHeight,
                cornerRadius = cornerRadius,
                keyBg = keyBg,
                keyText = keyText,
                hintColor = if (isCtrlActive) accent else subtleText,
                accent = accent,
                showBorder = settings.showKeyBorders || isCtrlActive,
                fontFamily = fontFamily,
                modifier = Modifier.weight(1f),
                onTap = { onCharTap(key) },
                onLongPress = { onLongPressDigit(digit) }
            )
        }
    }

    // Row 2: centered a s d f g h j k l
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        row2.forEach { key ->
            val label = if (isCtrlActive) key.uppercase() else formatKeyCap(key, shiftMode, settings)
            val cornerHint = when {
                isCtrlActive -> "^${key.uppercase()}"
                settings.activeLanguage == KeyboardLanguage.AMHARIC_PHONETIC ->
                    AmharicTransliterator.transliterate(key)
                else -> null
            }
            CharacterKey(
                label = label,
                topRightHint = cornerHint,
                keyHeight = keyHeight,
                cornerRadius = cornerRadius,
                keyBg = keyBg,
                keyText = keyText,
                hintColor = if (isCtrlActive) accent else subtleText,
                accent = accent,
                showBorder = settings.showKeyBorders || isCtrlActive,
                fontFamily = fontFamily,
                modifier = Modifier.weight(1f),
                onTap = { onCharTap(key) }
            )
        }
    }

    // Row 3: [Shift] z x c v b n m [Backspace]
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        SpecialActionKey(
            keyHeight = keyHeight,
            shape = RoundedCornerShape(cornerRadius),
            bgColor = if (shiftMode != ShiftMode.OFF) accent else specialKeyBg,
            showBorder = settings.showKeyBorders,
            borderColor = accent.copy(alpha = 0.2f),
            modifier = Modifier
                .weight(1.45f)
                .testTag("key_shift"),
            onTap = onShift
        ) {
            Icon(
                imageVector = Icons.Filled.ArrowUpward,
                contentDescription = "Shift",
                tint = if (shiftMode != ShiftMode.OFF) Color.White else keyText,
                modifier = Modifier.size(21.dp)
            )
        }

        row3.forEach { key ->
            val label = if (isCtrlActive) key.uppercase() else formatKeyCap(key, shiftMode, settings)
            val cornerHint = when {
                isCtrlActive -> "^${key.uppercase()}"
                settings.activeLanguage == KeyboardLanguage.AMHARIC_PHONETIC ->
                    AmharicTransliterator.transliterate(key)
                else -> null
            }
            CharacterKey(
                label = label,
                topRightHint = cornerHint,
                keyHeight = keyHeight,
                cornerRadius = cornerRadius,
                keyBg = keyBg,
                keyText = keyText,
                hintColor = if (isCtrlActive) accent else subtleText,
                accent = accent,
                showBorder = settings.showKeyBorders || isCtrlActive,
                fontFamily = fontFamily,
                modifier = Modifier.weight(1f),
                onTap = { onCharTap(key) }
            )
        }

        if (settings.activeLanguage == KeyboardLanguage.AFAN_OROMO) {
            CharacterKey(
                label = "'",
                topRightHint = null,
                keyHeight = keyHeight,
                cornerRadius = cornerRadius,
                keyBg = specialKeyBg,
                keyText = keyText,
                hintColor = subtleText,
                accent = accent,
                showBorder = settings.showKeyBorders,
                fontFamily = fontFamily,
                modifier = Modifier.weight(0.95f),
                onTap = { onCharTap("'") }
            )
        }

        BackspaceRepeatKey(
            keyHeight = keyHeight,
            cornerRadius = cornerRadius,
            bgColor = specialKeyBg,
            tint = keyText,
            showBorder = settings.showKeyBorders,
            borderColor = accent.copy(alpha = 0.2f),
            modifier = Modifier.weight(1.45f),
            onBackspace = onBackspace
        )
    }

    // Row 4: [?123 pill] [,☺] [🌐] [Spacebar] [.] [Enter blue pill]
    BottomControlRow(
        settings = settings,
        keyHeight = keyHeight,
        cornerRadius = cornerRadius,
        keyBg = keyBg,
        specialKeyBg = specialKeyBg,
        accent = accent,
        keyText = keyText,
        subtleText = subtleText,
        fontFamily = fontFamily,
        leftPunctuation = if (settings.activeLanguage == KeyboardLanguage.AMHARIC_PHONETIC) "፣" else ",",
        rightPunctuation = if (settings.activeLanguage == KeyboardLanguage.AMHARIC_PHONETIC) "።" else ".",
        onToggleSymbols = onToggleSymbols,
        onOpenEmoji = onOpenEmoji,
        onCycleLanguage = onCycleLanguage,
        onOpenLanguageStrip = onOpenLanguageStrip,
        onPunctuation = onPunctuation,
        onSpace = onSpace,
        onEnter = onEnter,
        onCursorSwipe = onCursorSwipe
    )
}

@Composable
private fun DirectFidelLayout(
    settings: KeyboardSettings,
    keyHeight: Dp,
    cornerRadius: Dp,
    keyBg: Color,
    specialKeyBg: Color,
    accent: Color,
    keyText: Color,
    subtleText: Color,
    fontFamily: FontFamily,
    onFidelBaseTap: (Char) -> Unit,
    onPunctuation: (String) -> Unit,
    onOpenEmoji: () -> Unit,
    onToggleSymbols: () -> Unit,
    onCycleLanguage: () -> Unit,
    onOpenLanguageStrip: () -> Unit,
    onBackspace: () -> Unit,
    onSpace: () -> Unit,
    onEnter: () -> Unit,
    onCursorSwipe: (Int) -> Unit
) {
    val rows = AmharicTransliterator.directFidelRows

    if (settings.showNumberRow) {
        NumberRow(
            keyHeight = keyHeight * 0.80f,
            cornerRadius = cornerRadius,
            keyBg = keyBg,
            keyText = keyText,
            fontFamily = fontFamily,
            onNumberTap = onPunctuation
        )
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        rows[0].forEach { base ->
            CharacterKey(
                label = base.toString(),
                topRightHint = null,
                keyHeight = keyHeight,
                cornerRadius = cornerRadius,
                keyBg = keyBg,
                keyText = keyText,
                hintColor = subtleText,
                accent = accent,
                showBorder = settings.showKeyBorders,
                fontFamily = fontFamily,
                modifier = Modifier.weight(1f),
                onTap = { onFidelBaseTap(base) }
            )
        }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        rows[1].forEach { base ->
            CharacterKey(
                label = base.toString(),
                topRightHint = null,
                keyHeight = keyHeight,
                cornerRadius = cornerRadius,
                keyBg = keyBg,
                keyText = keyText,
                hintColor = subtleText,
                accent = accent,
                showBorder = settings.showKeyBorders,
                fontFamily = fontFamily,
                modifier = Modifier.weight(1f),
                onTap = { onFidelBaseTap(base) }
            )
        }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        rows[2].forEach { base ->
            CharacterKey(
                label = base.toString(),
                topRightHint = null,
                keyHeight = keyHeight,
                cornerRadius = cornerRadius,
                keyBg = keyBg,
                keyText = keyText,
                hintColor = subtleText,
                accent = accent,
                showBorder = settings.showKeyBorders,
                fontFamily = fontFamily,
                modifier = Modifier.weight(1f),
                onTap = { onFidelBaseTap(base) }
            )
        }
        BackspaceRepeatKey(
            keyHeight = keyHeight,
            cornerRadius = cornerRadius,
            bgColor = specialKeyBg,
            tint = keyText,
            showBorder = settings.showKeyBorders,
            borderColor = accent.copy(alpha = 0.2f),
            modifier = Modifier.weight(1.35f),
            onBackspace = onBackspace
        )
    }

    BottomControlRow(
        settings = settings,
        keyHeight = keyHeight,
        cornerRadius = cornerRadius,
        keyBg = keyBg,
        specialKeyBg = specialKeyBg,
        accent = accent,
        keyText = keyText,
        subtleText = subtleText,
        fontFamily = fontFamily,
        leftPunctuation = "፣",
        rightPunctuation = "።",
        onToggleSymbols = onToggleSymbols,
        onOpenEmoji = onOpenEmoji,
        onCycleLanguage = onCycleLanguage,
        onOpenLanguageStrip = onOpenLanguageStrip,
        onPunctuation = onPunctuation,
        onSpace = onSpace,
        onEnter = onEnter,
        onCursorSwipe = onCursorSwipe
    )
}

@Composable
private fun SymbolsLayout(
    layer: KeyboardLayer,
    settings: KeyboardSettings,
    keyHeight: Dp,
    cornerRadius: Dp,
    keyBg: Color,
    specialKeyBg: Color,
    accent: Color,
    keyText: Color,
    subtleText: Color,
    fontFamily: FontFamily,
    onKeyTap: (String) -> Unit,
    onToggleSecondary: () -> Unit,
    onBackToLetters: () -> Unit,
    onBackspace: () -> Unit,
    onSpace: () -> Unit,
    onEnter: () -> Unit,
    onCursorSwipe: (Int) -> Unit
) {
    val rows = if (layer == KeyboardLayer.SYMBOLS_1) {
        listOf(
            listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
            listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/"),
            listOf("*", "\"", "'", ":", ";", "!", "?")
        )
    } else {
        listOf(
            listOf("፩", "፪", "፫", "፬", "፭", "፮", "፯", "፰", "፱", "፲"),
            listOf("።", "፣", "፤", "፥", "፦", "፧", "፨", "«", "»", "÷"),
            listOf("~", "`", "|", "•", "√", "π", "€")
        )
    }

    rows[0].let { r0 ->
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            r0.forEach { sym ->
                CharacterKey(
                    label = sym,
                    topRightHint = null,
                    keyHeight = keyHeight,
                    cornerRadius = cornerRadius,
                    keyBg = keyBg,
                    keyText = keyText,
                    hintColor = subtleText,
                    accent = accent,
                    showBorder = settings.showKeyBorders,
                    fontFamily = fontFamily,
                    modifier = Modifier.weight(1f),
                    onTap = { onKeyTap(sym) }
                )
            }
        }
    }

    rows[1].let { r1 ->
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            r1.forEach { sym ->
                CharacterKey(
                    label = sym,
                    topRightHint = null,
                    keyHeight = keyHeight,
                    cornerRadius = cornerRadius,
                    keyBg = keyBg,
                    keyText = keyText,
                    hintColor = subtleText,
                    accent = accent,
                    showBorder = settings.showKeyBorders,
                    fontFamily = fontFamily,
                    modifier = Modifier.weight(1f),
                    onTap = { onKeyTap(sym) }
                )
            }
        }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        SpecialActionKey(
            keyHeight = keyHeight,
            shape = RoundedCornerShape(cornerRadius),
            bgColor = specialKeyBg,
            showBorder = settings.showKeyBorders,
            borderColor = accent.copy(alpha = 0.2f),
            modifier = Modifier.weight(1.45f),
            onTap = onToggleSecondary
        ) {
            Text(
                text = if (layer == KeyboardLayer.SYMBOLS_1) "፩፪/=" else "123",
                color = accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
        rows[2].forEach { sym ->
            CharacterKey(
                label = sym,
                topRightHint = null,
                keyHeight = keyHeight,
                cornerRadius = cornerRadius,
                keyBg = keyBg,
                keyText = keyText,
                hintColor = subtleText,
                accent = accent,
                showBorder = settings.showKeyBorders,
                fontFamily = fontFamily,
                modifier = Modifier.weight(1f),
                onTap = { onKeyTap(sym) }
            )
        }
        BackspaceRepeatKey(
            keyHeight = keyHeight,
            cornerRadius = cornerRadius,
            bgColor = specialKeyBg,
            tint = keyText,
            showBorder = settings.showKeyBorders,
            borderColor = accent.copy(alpha = 0.2f),
            modifier = Modifier.weight(1.45f),
            onBackspace = onBackspace
        )
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        SpecialActionKey(
            keyHeight = keyHeight,
            shape = CircleShape,
            bgColor = specialKeyBg,
            showBorder = settings.showKeyBorders,
            borderColor = accent.copy(alpha = 0.2f),
            modifier = Modifier.weight(1.45f),
            onTap = onBackToLetters
        ) {
            Text(
                text = "ABC",
                color = keyText,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        CharacterKey(
            label = "፣",
            topRightHint = null,
            keyHeight = keyHeight,
            cornerRadius = cornerRadius,
            keyBg = specialKeyBg,
            keyText = keyText,
            hintColor = subtleText,
            accent = accent,
            showBorder = settings.showKeyBorders,
            fontFamily = fontFamily,
            modifier = Modifier.weight(0.95f),
            onTap = { onKeyTap("፣") }
        )
        SpacebarKey(
            languageLabel = settings.activeLanguage.displayName,
            keyHeight = keyHeight,
            cornerRadius = cornerRadius,
            keyBg = keyBg,
            keyText = keyText,
            accent = accent,
            showBorder = settings.showKeyBorders,
            fontFamily = fontFamily,
            modifier = Modifier.weight(4.1f),
            onSpace = onSpace,
            onCursorSwipe = onCursorSwipe
        )
        CharacterKey(
            label = ".",
            topRightHint = null,
            keyHeight = keyHeight,
            cornerRadius = cornerRadius,
            keyBg = specialKeyBg,
            keyText = keyText,
            hintColor = subtleText,
            accent = accent,
            showBorder = settings.showKeyBorders,
            fontFamily = fontFamily,
            modifier = Modifier.weight(0.95f),
            onTap = { onKeyTap(".") }
        )
        SpecialActionKey(
            keyHeight = keyHeight,
            shape = CircleShape,
            bgColor = accent,
            showBorder = false,
            borderColor = Color.Transparent,
            modifier = Modifier.weight(1.45f),
            onTap = onEnter
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardReturn,
                contentDescription = "Enter",
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun NumberRow(
    keyHeight: Dp,
    cornerRadius: Dp,
    keyBg: Color,
    keyText: Color,
    fontFamily: FontFamily,
    onNumberTap: (String) -> Unit
) {
    val nums = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        nums.forEach { n ->
            Surface(
                color = keyBg,
                shape = RoundedCornerShape(cornerRadius),
                shadowElevation = 1.dp,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
                    .clickable { onNumberTap(n) }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = n,
                        color = keyText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = fontFamily
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BottomControlRow(
    settings: KeyboardSettings,
    keyHeight: Dp,
    cornerRadius: Dp,
    keyBg: Color,
    specialKeyBg: Color,
    accent: Color,
    keyText: Color,
    subtleText: Color,
    fontFamily: FontFamily,
    leftPunctuation: String,
    rightPunctuation: String,
    onToggleSymbols: () -> Unit,
    onOpenEmoji: () -> Unit,
    onCycleLanguage: () -> Unit,
    onOpenLanguageStrip: () -> Unit,
    onPunctuation: (String) -> Unit,
    onSpace: () -> Unit,
    onEnter: () -> Unit,
    onCursorSwipe: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Pill ?123 button
        SpecialActionKey(
            keyHeight = keyHeight,
            shape = CircleShape,
            bgColor = specialKeyBg,
            showBorder = settings.showKeyBorders,
            borderColor = accent.copy(alpha = 0.2f),
            modifier = Modifier
                .weight(1.45f)
                .testTag("key_symbols"),
            onTap = onToggleSymbols
        ) {
            Text(
                text = "?123",
                color = keyText,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }

        // Comma + Emoji long-press key (stacked ☺ and , just like screenshot!)
        Surface(
            color = specialKeyBg,
            shape = RoundedCornerShape(cornerRadius),
            shadowElevation = 1.dp,
            modifier = Modifier
                .weight(0.95f)
                .height(keyHeight)
                .combinedClickable(
                    onClick = { onPunctuation(leftPunctuation) },
                    onLongClick = onOpenEmoji
                )
                .testTag("key_comma_emoji")
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Icon(
                    imageVector = Icons.Outlined.EmojiEmotions,
                    contentDescription = "ኢሞጂ",
                    tint = subtleText,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = leftPunctuation,
                    color = keyText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 16.sp
                )
            }
        }

        // White elevated Globe button
        Surface(
            color = keyBg,
            shape = RoundedCornerShape(cornerRadius),
            shadowElevation = 1.5.dp,
            modifier = Modifier
                .weight(1.05f)
                .height(keyHeight)
                .combinedClickable(
                    onClick = onCycleLanguage,
                    onLongClick = onOpenLanguageStrip
                )
                .testTag("key_cycle_language")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.Language,
                    contentDescription = "ቋንቋ ቀይር",
                    tint = keyText,
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        // Wide elevated Spacebar with clean centered language name
        SpacebarKey(
            languageLabel = when (settings.activeLanguage) {
                KeyboardLanguage.ENGLISH -> "English"
                KeyboardLanguage.AFAN_OROMO -> "Afaan Oromoo"
                KeyboardLanguage.AMHARIC_PHONETIC -> "አማርኛ (ላቲን)"
                KeyboardLanguage.AMHARIC_FIDEL -> "አማርኛ (ግዕዝ)"
            },
            keyHeight = keyHeight,
            cornerRadius = cornerRadius,
            keyBg = keyBg,
            keyText = keyText,
            accent = accent,
            showBorder = settings.showKeyBorders,
            fontFamily = fontFamily,
            modifier = Modifier.weight(3.8f),
            onSpace = onSpace,
            onCursorSwipe = onCursorSwipe
        )

        // Period key (tap = . / ።, long-press = ?!)
        Surface(
            color = specialKeyBg,
            shape = RoundedCornerShape(cornerRadius),
            shadowElevation = 1.dp,
            modifier = Modifier
                .weight(0.95f)
                .height(keyHeight)
                .combinedClickable(
                    onClick = { onPunctuation(rightPunctuation) },
                    onLongClick = { onPunctuation("?") }
                )
                .testTag("key_period")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = rightPunctuation,
                    color = keyText,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Bold Blue/Accent Pill Enter key
        SpecialActionKey(
            keyHeight = keyHeight,
            shape = CircleShape,
            bgColor = accent,
            showBorder = false,
            borderColor = Color.Transparent,
            modifier = Modifier
                .weight(1.45f)
                .testTag("key_enter"),
            onTap = onEnter
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardReturn,
                contentDescription = "Enter",
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CharacterKey(
    label: String,
    topRightHint: String?,
    keyHeight: Dp,
    cornerRadius: Dp,
    keyBg: Color,
    keyText: Color,
    hintColor: Color,
    accent: Color,
    showBorder: Boolean,
    fontFamily: FontFamily,
    modifier: Modifier = Modifier,
    onTap: () -> Unit,
    onLongPress: (() -> Unit)? = null
) {
    val border = if (showBorder) BorderStroke(0.75.dp, accent.copy(alpha = 0.18f)) else null
    Surface(
        color = keyBg,
        shape = RoundedCornerShape(cornerRadius),
        shadowElevation = 1.5.dp,
        border = border,
        modifier = modifier
            .height(keyHeight)
            .combinedClickable(
                onClick = onTap,
                onLongClick = onLongPress
            )
            .testTag("key_char_$label")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (topRightHint != null) {
                Text(
                    text = topRightHint,
                    color = hintColor.copy(alpha = 0.8f),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = fontFamily,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 2.dp, end = 4.dp)
                )
            }
            Text(
                text = label,
                color = keyText,
                fontSize = 21.sp,
                fontWeight = FontWeight.Normal,
                fontFamily = fontFamily,
                maxLines = 1,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

@Composable
private fun SpecialActionKey(
    keyHeight: Dp,
    shape: androidx.compose.ui.graphics.Shape,
    bgColor: Color,
    showBorder: Boolean,
    borderColor: Color,
    modifier: Modifier = Modifier,
    onTap: () -> Unit,
    content: @Composable () -> Unit
) {
    val border = if (showBorder) BorderStroke(0.75.dp, borderColor) else null
    Surface(
        color = bgColor,
        shape = shape,
        shadowElevation = 1.dp,
        border = border,
        modifier = modifier
            .height(keyHeight)
            .clickable(onClick = onTap)
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
private fun BackspaceRepeatKey(
    keyHeight: Dp,
    cornerRadius: Dp,
    bgColor: Color,
    tint: Color,
    showBorder: Boolean,
    borderColor: Color,
    modifier: Modifier = Modifier,
    onBackspace: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val currentOnBackspace by rememberUpdatedState(onBackspace)
    val border = if (showBorder) BorderStroke(0.75.dp, borderColor) else null
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(cornerRadius),
        shadowElevation = 1.dp,
        border = border,
        modifier = modifier
            .height(keyHeight)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        currentOnBackspace()
                        val job = scope.launch {
                            delay(380L)
                            while (true) {
                                currentOnBackspace()
                                delay(65L)
                            }
                        }
                        tryAwaitRelease()
                        job.cancel()
                    }
                )
            }
            .testTag("key_backspace")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Backspace,
                contentDescription = "Backspace",
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SpacebarKey(
    languageLabel: String,
    keyHeight: Dp,
    cornerRadius: Dp,
    keyBg: Color,
    keyText: Color,
    accent: Color,
    showBorder: Boolean,
    fontFamily: FontFamily,
    modifier: Modifier = Modifier,
    onSpace: () -> Unit,
    onCursorSwipe: (Int) -> Unit
) {
    var accumulatedDrag by remember { mutableFloatStateOf(0f) }
    val currentOnCursorSwipe by rememberUpdatedState(onCursorSwipe)
    val border = if (showBorder) BorderStroke(0.75.dp, accent.copy(alpha = 0.2f)) else null
    Surface(
        color = keyBg,
        shape = RoundedCornerShape(cornerRadius),
        shadowElevation = 1.5.dp,
        border = border,
        modifier = modifier
            .height(keyHeight)
            .clickable(onClick = onSpace)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { accumulatedDrag = 0f },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        accumulatedDrag += dragAmount.x
                        val threshold = 24f
                        if (abs(accumulatedDrag) >= threshold) {
                            val steps = (accumulatedDrag / threshold).toInt()
                            currentOnCursorSwipe(steps)
                            accumulatedDrag -= steps * threshold
                        }
                    }
                )
            }
            .testTag("key_space")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = languageLabel,
                color = keyText.copy(alpha = 0.85f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
                fontFamily = fontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun OneHandedRail(
    isLeftDock: Boolean,
    accent: Color,
    subtleText: Color,
    specialKeyBg: Color,
    onExpand: () -> Unit,
    onFlip: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(42.dp)
            .padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            color = specialKeyBg,
            shape = CircleShape,
            modifier = Modifier
                .size(36.dp)
                .clickable(onClick = onExpand)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.Keyboard,
                    contentDescription = "ሙሉ ስፋት",
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Surface(
            color = specialKeyBg,
            shape = CircleShape,
            modifier = Modifier
                .size(36.dp)
                .clickable(onClick = onFlip)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = if (isLeftDock) "→" else "←",
                    color = subtleText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun FontStyleDrawer(
    activeStyle: UnicodeFontStyle,
    keyBg: Color,
    accent: Color,
    keyText: Color,
    subtleText: Color,
    fontFamily: FontFamily,
    onSelect: (UnicodeFontStyle) -> Unit,
    onClose: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        DrawerHeader(
            title = "የቅርጸ-ቁምፊ ቅጦች (Font Styles)",
            accent = accent,
            keyText = keyText,
            fontFamily = fontFamily,
            onClose = onClose
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(UnicodeFontStyle.entries) { style ->
                val selected = style == activeStyle
                Surface(
                    color = if (selected) accent else keyBg,
                    shape = RoundedCornerShape(12.dp),
                    shadowElevation = 1.dp,
                    border = BorderStroke(1.dp, if (selected) accent else accent.copy(alpha = 0.15f)),
                    modifier = Modifier
                        .clickable { onSelect(style) }
                        .testTag("drawer_font_${style.id}")
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = style.samplePreview,
                            color = if (selected) Color.White else keyText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = style.amharicLabel,
                            color = if (selected) Color.White.copy(alpha = 0.85f) else subtleText,
                            fontSize = 11.sp,
                            fontFamily = fontFamily,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DecorationDrawer(
    activeDecoration: TextDecorationStyle,
    keyBg: Color,
    accent: Color,
    keyText: Color,
    subtleText: Color,
    fontFamily: FontFamily,
    onSelect: (TextDecorationStyle) -> Unit,
    onClose: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        DrawerHeader(
            title = "የጽሑፍ ጌጣጌጦች (Text Decorations)",
            accent = accent,
            keyText = keyText,
            fontFamily = fontFamily,
            onClose = onClose
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(TextDecorationStyle.entries) { deco ->
                val selected = deco == activeDecoration
                Surface(
                    color = if (selected) accent else keyBg,
                    shape = RoundedCornerShape(12.dp),
                    shadowElevation = 1.dp,
                    border = BorderStroke(1.dp, if (selected) accent else accent.copy(alpha = 0.15f)),
                    modifier = Modifier
                        .clickable { onSelect(deco) }
                        .testTag("drawer_deco_${deco.id}")
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = UnicodeStyleEngine.decorateText("ቅኔ", deco),
                            color = if (selected) Color.White else keyText,
                            fontSize = 15.sp,
                            fontFamily = fontFamily,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = deco.amharicLabel,
                            color = if (selected) Color.White.copy(alpha = 0.85f) else subtleText,
                            fontSize = 11.sp,
                            fontFamily = fontFamily,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}


@Composable
private fun ClipboardDrawer(
    entries: List<ClipboardEntryEntity>,
    statusNotice: String?,
    keyBg: Color,
    specialKeyBg: Color,
    accent: Color,
    keyText: Color,
    subtleText: Color,
    fontFamily: FontFamily,
    onCopy: () -> Unit,
    onCut: () -> Unit,
    onPasteLatest: () -> Unit,
    onSelectAll: () -> Unit,
    onClearUnpinned: () -> Unit,
    onPaste: (String) -> Unit,
    onTogglePin: (Int, Boolean) -> Unit,
    onDelete: (Int) -> Unit,
    onClose: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        DrawerHeader(
            title = "ቅዳ እና ለጥፍ (ክሊፕቦርድ)",
            accent = accent,
            keyText = keyText,
            fontFamily = fontFamily,
            onClose = onClose
        )

        // Active Copy / Paste / Cut / Select All / Clear Action Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ClipboardActionChip(
                icon = Icons.Filled.ContentCopy,
                label = "ቅዳ",
                bgColor = specialKeyBg,
                tint = accent,
                textColor = keyText,
                fontFamily = fontFamily,
                modifier = Modifier
                    .weight(1f)
                    .testTag("clipboard_action_copy"),
                onClick = onCopy
            )
            ClipboardActionChip(
                icon = Icons.Filled.ContentPaste,
                label = "ለጥፍ",
                bgColor = accent,
                tint = Color.White,
                textColor = Color.White,
                fontFamily = fontFamily,
                modifier = Modifier
                    .weight(1f)
                    .testTag("clipboard_action_paste"),
                onClick = onPasteLatest
            )
            ClipboardActionChip(
                icon = Icons.Filled.ContentCut,
                label = "ቁረጥ",
                bgColor = specialKeyBg,
                tint = accent,
                textColor = keyText,
                fontFamily = fontFamily,
                modifier = Modifier
                    .weight(1f)
                    .testTag("clipboard_action_cut"),
                onClick = onCut
            )
            ClipboardActionChip(
                icon = Icons.Filled.SelectAll,
                label = "ምረጥ",
                bgColor = specialKeyBg,
                tint = accent,
                textColor = keyText,
                fontFamily = fontFamily,
                modifier = Modifier
                    .weight(1f)
                    .testTag("clipboard_action_select_all"),
                onClick = onSelectAll
            )
        }

        if (!statusNotice.isNullOrBlank() || entries.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = statusNotice ?: "ለመለጠፍ ከታች ይንኩ",
                    color = if (statusNotice != null) accent else subtleText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = fontFamily
                )
                if (entries.isNotEmpty()) {
                    Text(
                        text = "አጽዳ",
                        color = accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = fontFamily,
                        modifier = Modifier
                            .clickable(onClick = onClearUnpinned)
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }
        }

        if (entries.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "የተቀዳ ጽሑፍ እዚህ ይቀመጣል",
                    color = subtleText,
                    fontSize = 13.sp,
                    fontFamily = fontFamily
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(entries, key = { it.id }) { entry ->
                    Surface(
                        color = keyBg,
                        shape = RoundedCornerShape(10.dp),
                        shadowElevation = 1.dp,
                        border = BorderStroke(
                            1.dp,
                            if (entry.isPinned) accent.copy(alpha = 0.6f) else accent.copy(alpha = 0.14f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPaste(entry.content) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = entry.content,
                                color = keyText,
                                fontSize = 13.sp,
                                fontFamily = fontFamily,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onTogglePin(entry.id, !entry.isPinned) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = if (entry.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                    contentDescription = "Pin",
                                    tint = if (entry.isPinned) accent else subtleText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = { onDelete(entry.id) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Delete",
                                    tint = subtleText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClipboardActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    bgColor: Color,
    tint: Color,
    textColor: Color,
    fontFamily: FontFamily,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(10.dp),
        shadowElevation = 1.dp,
        modifier = modifier
            .height(34.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                color = textColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = fontFamily,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QuickPhrasesDrawer(
    phrases: List<QuickPhraseEntity>,
    keyBg: Color,
    accent: Color,
    keyText: Color,
    subtleText: Color,
    fontFamily: FontFamily,
    onInsert: (String) -> Unit,
    onClose: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        DrawerHeader(
            title = "ፈጣን መልዕክቶች (Quick Phrases)",
            accent = accent,
            keyText = keyText,
            fontFamily = fontFamily,
            onClose = onClose
        )
        LazyColumn(
            contentPadding = PaddingValues(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(phrases, key = { it.id }) { phrase ->
                Surface(
                    color = keyBg,
                    shape = RoundedCornerShape(10.dp),
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onInsert(phrase.content) }
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(
                            text = phrase.title,
                            color = accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = fontFamily
                        )
                        Text(
                            text = phrase.content,
                            color = keyText,
                            fontSize = 13.sp,
                            fontFamily = fontFamily,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerHeader(
    title: String,
    accent: Color,
    keyText: Color,
    fontFamily: FontFamily,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = accent,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = fontFamily
        )
        Surface(
            color = accent.copy(alpha = 0.14f),
            shape = CircleShape,
            modifier = Modifier
                .clickable(onClick = onClose)
                .testTag("drawer_close_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "ወደ ቁልፎች ተመለስ",
                    tint = keyText,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "ቁልፎች",
                    color = keyText,
                    fontSize = 11.sp,
                    fontFamily = fontFamily
                )
            }
        }
    }
}

private fun formatKeyCap(
    raw: String,
    shiftMode: ShiftMode,
    settings: KeyboardSettings
): String {
    val cased = if (shiftMode != ShiftMode.OFF) raw.uppercase() else raw.lowercase()
    return if (settings.activeLanguage != KeyboardLanguage.AMHARIC_PHONETIC) {
        UnicodeStyleEngine.styleText(cased, settings.activeFontStyle, TextDecorationStyle.NONE)
    } else {
        cased
    }
}
