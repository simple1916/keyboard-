package com.example.ime

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.TranslateLang

private enum class InlineLangPickerMode {
    NONE,
    SOURCE,
    TARGET
}

@Composable
fun GoogleTranslateBar(
    runtimeState: KeyboardRuntimeState,
    keyBg: Color,
    specialKeyBg: Color,
    accent: Color,
    keyText: Color,
    subtleText: Color,
    fontFamily: FontFamily,
    onChangeLanguages: (TranslateLang, TranslateLang) -> Unit,
    onSwapLanguages: () -> Unit,
    onPasteFromClipboard: () -> Unit,
    onClearInput: () -> Unit,
    onTranslateNow: () -> Unit,
    onCommitTranslation: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pickerMode by remember { mutableStateOf(InlineLangPickerMode.NONE) }

    Surface(
        color = specialKeyBg.copy(alpha = 0.94f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 3.dp)
            .testTag("google_translate_bar")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Row 1: Google Translate branding + [Source] <-> [Target] + [Paste] + [Close]
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Translate,
                        contentDescription = "Google Translate",
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )

                    Surface(
                        color = if (pickerMode == InlineLangPickerMode.SOURCE) accent else keyBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .clickable {
                                pickerMode = if (pickerMode == InlineLangPickerMode.SOURCE) {
                                    InlineLangPickerMode.NONE
                                } else {
                                    InlineLangPickerMode.SOURCE
                                }
                            }
                            .testTag("translate_source_lang")
                    ) {
                        Text(
                            text = runtimeState.translateSourceLang.shortLabel,
                            color = if (pickerMode == InlineLangPickerMode.SOURCE) Color.White else keyText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = fontFamily,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }

                    Surface(
                        color = accent.copy(alpha = 0.14f),
                        shape = CircleShape,
                        modifier = Modifier
                            .size(26.dp)
                            .clickable(onClick = onSwapLanguages)
                            .testTag("translate_swap_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.SwapHoriz,
                                contentDescription = "ቋንቋ አቀያይር",
                                tint = accent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Surface(
                        color = if (pickerMode == InlineLangPickerMode.TARGET) accent else keyBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .clickable {
                                pickerMode = if (pickerMode == InlineLangPickerMode.TARGET) {
                                    InlineLangPickerMode.NONE
                                } else {
                                    InlineLangPickerMode.TARGET
                                }
                            }
                            .testTag("translate_target_lang")
                    ) {
                        Text(
                            text = runtimeState.translateTargetLang.shortLabel,
                            color = if (pickerMode == InlineLangPickerMode.TARGET) Color.White else accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = fontFamily,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = keyBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .clickable(onClick = onPasteFromClipboard)
                            .testTag("translate_paste_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentPaste,
                                contentDescription = "ለጥፍ",
                                tint = accent,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "ለጥፍ",
                                color = keyText,
                                fontSize = 11.sp,
                                fontFamily = fontFamily
                            )
                        }
                    }

                    Surface(
                        color = keyBg,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(26.dp)
                            .clickable(onClick = onClose)
                            .testTag("translate_close_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Clear,
                                contentDescription = "ዝጋ",
                                tint = subtleText,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            // Inline language picker strip (safe inside InputMethodService — no PopupWindow!)
            AnimatedVisibility(visible = pickerMode != InlineLangPickerMode.NONE) {
                val options = if (pickerMode == InlineLangPickerMode.SOURCE) {
                    TranslateLang.entries
                } else {
                    TranslateLang.entries.filter { it != TranslateLang.AUTO }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    options.forEach { lang ->
                        val isSelected = if (pickerMode == InlineLangPickerMode.SOURCE) {
                            lang == runtimeState.translateSourceLang
                        } else {
                            lang == runtimeState.translateTargetLang
                        }
                        Surface(
                            color = if (isSelected) accent else keyBg,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.clickable {
                                if (pickerMode == InlineLangPickerMode.SOURCE) {
                                    onChangeLanguages(lang, runtimeState.translateTargetLang)
                                } else {
                                    onChangeLanguages(runtimeState.translateSourceLang, lang)
                                }
                                pickerMode = InlineLangPickerMode.NONE
                            }
                        ) {
                            Text(
                                text = lang.amharicLabel,
                                color = if (isSelected) Color.White else keyText,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontFamily = fontFamily,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // Row 2: Live Source Input Box
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(keyBg, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val inputText = runtimeState.fullTranslateInput
                Text(
                    text = if (inputText.isEmpty()) {
                        "Google Translate፦ የሚተረጎም ጽሑፍ ይጻፉ ወይም «ለጥፍ»ን ይጫኑ..."
                    } else {
                        inputText
                    },
                    color = if (inputText.isEmpty()) subtleText else keyText,
                    fontSize = 13.sp,
                    fontFamily = fontFamily,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (inputText.isNotEmpty()) {
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Filled.Clear,
                        contentDescription = "አጽዳ",
                        tint = subtleText,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable(onClick = onClearInput)
                    )
                }
            }

            // Row 3: Live Translated Result + [ተርጉም] + [አስገባ ✓]
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    when {
                        runtimeState.isTranslating -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = accent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "በመተርጎም ላይ...",
                                    color = subtleText,
                                    fontSize = 12.sp,
                                    fontFamily = fontFamily
                                )
                            }
                        }

                        runtimeState.translateError != null -> {
                            Text(
                                text = runtimeState.translateError,
                                color = Color(0xFFE53935),
                                fontSize = 11.sp,
                                fontFamily = fontFamily,
                                modifier = Modifier.clickable(onClick = onTranslateNow)
                            )
                        }

                        runtimeState.translateResultText.isNotBlank() -> {
                            Text(
                                text = runtimeState.translateResultText,
                                color = accent,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = fontFamily,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        else -> {
                            Text(
                                text = "ውጤቱ እዚህ ይታያል",
                                color = subtleText.copy(alpha = 0.8f),
                                fontSize = 11.sp,
                                fontFamily = fontFamily
                            )
                        }
                    }
                }

                if (runtimeState.fullTranslateInput.isNotBlank()) {
                    Surface(
                        color = keyBg,
                        shape = CircleShape,
                        modifier = Modifier
                            .clickable(onClick = onTranslateNow)
                            .testTag("translate_run_btn")
                    ) {
                        Text(
                            text = "ተርጉም",
                            color = accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = fontFamily,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }

                    Surface(
                        color = accent,
                        shape = CircleShape,
                        modifier = Modifier
                            .clickable(onClick = onCommitTranslation)
                            .testTag("translate_insert_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "አስገባ",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "አስገባ",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = fontFamily
                            )
                        }
                    }
                }
            }
        }
    }
}
