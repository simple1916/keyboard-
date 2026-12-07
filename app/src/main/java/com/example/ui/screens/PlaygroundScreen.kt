package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ClipboardEntryEntity
import com.example.data.QuickPhraseEntity
import com.example.ime.KeyboardRuntimeState
import com.example.ime.QineKeyboardController
import com.example.ime.QineKeyboardPanel
import com.example.ime.VoiceRecognitionLang
import com.example.ime.VoiceSpeechManager
import com.example.model.KeyboardSettings
import com.example.ui.ImeStatus
import com.example.ui.PlaygroundTextState

@Composable
fun PlaygroundScreen(
    settings: KeyboardSettings,
    playgroundState: PlaygroundTextState,
    runtimeState: KeyboardRuntimeState,
    imeStatus: ImeStatus,
    clipboardEntries: List<ClipboardEntryEntity>,
    quickPhrases: List<QuickPhraseEntity>,
    recentEmojis: List<String>,
    controller: QineKeyboardController,
    onRecordRecentEmoji: (String) -> Unit,
    onResizeHeightPercent: (Int) -> Unit,
    onCopyPlayground: (String) -> Unit,
    onPastePlayground: () -> Unit,
    onClearPlayground: () -> Unit,
    onTogglePinClipboard: (Int, Boolean) -> Unit,
    onDeleteClipboard: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    requestMicOnLaunch: Boolean = false,
    onShowMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val softwareKeyboard = LocalSoftwareKeyboardController.current
    val systemImeFocusRequester = remember { FocusRequester() }
    var showDeveloperDialog by remember { mutableStateOf(false) }
    var useSystemImeTestBox by rememberSaveable { mutableStateOf(false) }
    var systemImeText by rememberSaveable { mutableStateOf("") }

    val currentSettings by rememberUpdatedState(settings)
    val voiceSpeechManager = remember(context) {
        VoiceSpeechManager(
            context = context.applicationContext,
            onStateChanged = { listening, partial, err, rms ->
                controller.updateVoiceStatus(listening, partial, err, rms)
            },
            onFinalTranscript = { transcript ->
                controller.commitVoiceTranscript(transcript, currentSettings)
            }
        )
    }
    DisposableEffect(voiceSpeechManager) {
        onDispose { voiceSpeechManager.destroy() }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onShowMessage("የማይክሮፎን ፈቃድ ተሰጥቷል! በድምጽ መጻፍ ይችላሉ")
            controller.openVoiceBar(currentSettings.activeLanguage)
            val lang = VoiceRecognitionLang.fromKeyboardLanguage(currentSettings.activeLanguage)
            voiceSpeechManager.startListening(lang)
        } else {
            onShowMessage("ለድምጽ ወደ ጽሑፍ የማይክሮፎን ፈቃድ ያስፈልጋል")
        }
    }

    LaunchedEffect(requestMicOnLaunch) {
        if (requestMicOnLaunch && !voiceSpeechManager.hasRecordAudioPermission()) {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(useSystemImeTestBox) {
        if (useSystemImeTestBox) {
            runCatching { systemImeFocusRequester.requestFocus() }
            softwareKeyboard?.show()
        } else {
            softwareKeyboard?.hide()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .let { if (useSystemImeTestBox) it.imePadding() else it }
    ) {
        // Clean Top Workspace (no bottom navigation bar clutter!)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Minimal Top Header with Developer Info & Settings buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Taklish keyboard",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (imeStatus.isDefault) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f),
                            shape = CircleShape
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "ነቅቷል",
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = { showDeveloperDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_developer_info")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "ስለ አበልጻጊው",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = CircleShape,
                        modifier = Modifier
                            .clickable(onClick = onOpenSettings)
                            .testTag("btn_open_settings")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = "ቅንብሮች",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "ቅንብሮች",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (!imeStatus.isDefault) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (imeStatus.isEnabled) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        }
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (imeStatus.isEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (imeStatus.isEnabled) {
                                "ደረጃ ፩ ተጠናቋል (ON ሆኗል ✓) — በስልክዎ ላይ እንዲሠራ አሁን «፪. ኪቦርድ ምረጥ»ን ተጭነው Taklish keyboardን ይምረጡ!"
                            } else {
                                "በስልክዎ ላይ ለመጠቀም ፪ ደረጃዎችን ያጠናቅቁ፦ ፩) ኪቦርዱን ON ያድርጉ፣ ፪) ኪቦርድ ምረጥን ተጭነው Taklish keyboardን ይምረጡ።"
                            },
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (imeStatus.isEnabled) {
                                OutlinedButton(
                                    onClick = {
                                        val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        context.startActivity(intent)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("btn_enable_ime")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "፩. ነቅቷል ✓",
                                        fontSize = 12.sp,
                                        maxLines = 1
                                    )
                                }

                                Button(
                                    onClick = {
                                        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                                        imm?.showInputMethodPicker()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("btn_select_ime")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Keyboard,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "፪. ኪቦርድ ምረጥ",
                                        fontSize = 12.sp,
                                        maxLines = 1
                                    )
                                }
                            } else {
                                Button(
                                    onClick = {
                                        val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        context.startActivity(intent)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("btn_enable_ime")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "፩. ኪቦርዱን አንቃ",
                                        fontSize = 12.sp,
                                        maxLines = 1
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        onShowMessage("መጀመሪያ «፩. ኪቦርዱን አንቃ»ን ተጭነው Taklish keyboardን ON ያድርጉ")
                                        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                                        imm?.showInputMethodPicker()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("btn_select_ime")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Keyboard,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "፪. ኪቦርድ ምረጥ",
                                        fontSize = 12.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Spacious Live Typing Pad
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (useSystemImeTestBox) "የስልኩ ኪቦርድ ሙከራ" else settings.activeLanguage.displayName,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                color = if (useSystemImeTestBox) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                shape = CircleShape,
                                modifier = Modifier
                                    .clickable {
                                        useSystemImeTestBox = !useSystemImeTestBox
                                    }
                                    .testTag("btn_toggle_system_ime_test")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Keyboard,
                                        contentDescription = "የስልኩን ኪቦርድ ሞክር",
                                        tint = if (useSystemImeTestBox) Color.White else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (useSystemImeTestBox) "ውስጣዊ" else "የስልኩ ኪቦርድ",
                                        color = if (useSystemImeTestBox) Color.White else MaterialTheme.colorScheme.onSurface,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = CircleShape,
                                modifier = Modifier
                                    .clickable {
                                        val txt = if (useSystemImeTestBox) systemImeText else playgroundState.fullText
                                        onCopyPlayground(txt)
                                    }
                                    .testTag("btn_copy_playground")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = "ቅዳ",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(text = "ቅዳ", fontSize = 11.sp)
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = CircleShape,
                                modifier = Modifier
                                    .clickable {
                                        if (useSystemImeTestBox) {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                            val clip = runCatching {
                                                cm?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()
                                            }.getOrNull()
                                            if (!clip.isNullOrBlank()) {
                                                systemImeText += clip
                                            }
                                        } else {
                                            onPastePlayground()
                                        }
                                    }
                                    .testTag("btn_paste_playground")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentPaste,
                                        contentDescription = "ለጥፍ",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(text = "ለጥፍ", fontSize = 11.sp)
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = CircleShape,
                                modifier = Modifier
                                    .clickable {
                                        if (useSystemImeTestBox) {
                                            systemImeText = ""
                                        } else {
                                            onClearPlayground()
                                        }
                                    }
                                    .testTag("btn_clear_playground")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Clear,
                                        contentDescription = "አጽዳ",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(text = "አጽዳ", fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    if (useSystemImeTestBox) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(152.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.65f))
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    runCatching { systemImeFocusRequester.requestFocus() }
                                    softwareKeyboard?.show()
                                }
                                .padding(12.dp)
                        ) {
                            if (systemImeText.isEmpty()) {
                                Text(
                                    text = "የስልኩን Taklish keyboard ለመሞከር እዚህ ይንኩ እና ይጻፉ...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BasicTextField(
                                value = systemImeText,
                                onValueChange = { systemImeText = it },
                                textStyle = TextStyle(
                                    color = MaterialTheme.colorScheme.onBackground,
                                    fontSize = 17.sp,
                                    lineHeight = 24.sp
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .focusRequester(systemImeFocusRequester)
                                    .testTag("system_ime_edit_text")
                            )
                        }
                    } else {
                        val textScrollState = rememberScrollState()
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.65f))
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                    RoundedCornerShape(12.dp)
                                )
                                .verticalScroll(textScrollState)
                                .padding(12.dp)
                                .testTag("playground_text_display")
                        ) {
                            if (playgroundState.fullText.isEmpty()) {
                                Text(
                                    text = "ከታች ባሉት ቁልፎች እዚህ ይጻፉ፦ 🌐 ቁልፍን በመንካት አማርኛ (ላቲን→ግዕዝ / ቀጥተኛ ግዕዝ)፣ Afaan Oromoo እና English መቀየር ይችላሉ፤ «የስልኩ ኪቦርድ»ን ተጭነው ዋናውን የስልክ ኪቦርድ መሞከርም ይችላሉ።",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                val primaryColor = MaterialTheme.colorScheme.primary
                                val textColor = MaterialTheme.colorScheme.onBackground
                                val selectionBg = primaryColor.copy(alpha = 0.24f)
                                val annotated = buildAnnotatedString {
                                    withStyle(
                                        SpanStyle(
                                            color = textColor,
                                            background = if (playgroundState.isAllSelected) selectionBg else Color.Transparent
                                        )
                                    ) {
                                        append(playgroundState.committedBefore)
                                    }
                                    if (playgroundState.composing.isNotEmpty()) {
                                        withStyle(
                                            SpanStyle(
                                                color = primaryColor,
                                                textDecoration = TextDecoration.Underline,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        ) {
                                            append(playgroundState.composing)
                                        }
                                    }
                                    withStyle(SpanStyle(color = primaryColor)) {
                                        append("│")
                                    }
                                    withStyle(
                                        SpanStyle(
                                            color = textColor,
                                            background = if (playgroundState.isAllSelected) selectionBg else Color.Transparent
                                        )
                                    ) {
                                        append(playgroundState.committedAfter)
                                    }
                                }
                                Text(
                                    text = annotated,
                                    fontSize = 17.sp,
                                    lineHeight = 24.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Docked Keyboard positioned strictly ABOVE the system's 3-button navigation bar
        if (!useSystemImeTestBox) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF090B10))
            ) {
                QineKeyboardPanel(
                    settings = settings,
                    runtimeState = runtimeState,
                    clipboardEntries = clipboardEntries,
                    quickPhrases = quickPhrases,
                    recentEmojis = recentEmojis,
                    controller = controller,
                    onRecordRecentEmoji = onRecordRecentEmoji,
                    onResizeHeightPercent = onResizeHeightPercent,
                    onTogglePinClipboard = onTogglePinClipboard,
                    onDeleteClipboard = onDeleteClipboard,
                    onOpenStudio = null,
                    onNavigateToSettingsTab = onOpenSettings,
                    onVoiceClick = {
                        if (runtimeState.isVoiceBarOpen) {
                            voiceSpeechManager.stopListening()
                            controller.closeVoiceBar()
                        } else if (!voiceSpeechManager.hasRecordAudioPermission()) {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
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
                        if (runtimeState.isVoiceListening) {
                            voiceSpeechManager.stopListening()
                        } else if (!voiceSpeechManager.hasRecordAudioPermission()) {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else {
                            voiceSpeechManager.startListening(runtimeState.voiceLang)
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

    if (showDeveloperDialog) {
        AlertDialog(
            onDismissRequest = { showDeveloperDialog = false },
            title = {
                Text(
                    text = "ስለ Taklish keyboard እና አበልጻጊው",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "አበልጻጊ (Developer)",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Takluu Mindaa",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_DIAL, Uri.parse("tel:0905258463")).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                }
                            }
                            .padding(vertical = 4.dp)
                            .testTag("dialog_developer_phone")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Phone,
                            contentDescription = "ስልክ ቁጥር",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "ስልክ ቁጥር (ለተጨማሪ መረጃ)",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "0905258463",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:taklishmindaa767@gmail.com")).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                }
                            }
                            .padding(vertical = 4.dp)
                            .testTag("dialog_developer_email")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Email,
                            contentDescription = "ኢሜይል",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "ኢሜይል",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "taklishmindaa767@gmail.com",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showDeveloperDialog = false },
                    modifier = Modifier.testTag("btn_close_developer_dialog")
                ) {
                    Text("ዝጋ")
                }
            }
        )
    }
}
