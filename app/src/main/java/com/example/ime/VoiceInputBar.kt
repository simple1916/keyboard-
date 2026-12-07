package com.example.ime

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun VoiceInputBar(
    runtimeState: KeyboardRuntimeState,
    keyBg: Color,
    specialKeyBg: Color,
    accent: Color,
    keyText: Color,
    subtleText: Color,
    fontFamily: FontFamily,
    onSelectVoiceLang: (VoiceRecognitionLang) -> Unit,
    onToggleListening: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeRed = Color(0xFFE53935)
    val micScale by animateFloatAsState(
        targetValue = if (runtimeState.isVoiceListening) 1f + (runtimeState.voiceRmsLevel * 0.25f) else 1f,
        label = "voiceMicPulse"
    )

    Surface(
        color = specialKeyBg.copy(alpha = 0.94f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            1.dp,
            if (runtimeState.isVoiceListening) activeRed.copy(alpha = 0.65f) else accent.copy(alpha = 0.35f)
        ),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 3.dp)
            .testTag("voice_input_bar")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Row 1: Language pills (አማርኛ • Afaan Oromoo • English) + Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = "ድምጽ ወደ ጽሑፍ",
                        tint = if (runtimeState.isVoiceListening) activeRed else accent,
                        modifier = Modifier.size(16.dp)
                    )
                    VoiceRecognitionLang.entries.forEach { lang ->
                        val selected = lang == runtimeState.voiceLang
                        Surface(
                            color = if (selected) accent else keyBg,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .clickable { onSelectVoiceLang(lang) }
                                .testTag("voice_lang_${lang.code}")
                        ) {
                            Text(
                                text = lang.label,
                                color = if (selected) Color.White else keyText,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontFamily = fontFamily,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.width(6.dp))

                Surface(
                    color = keyBg,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(26.dp)
                        .clickable(onClick = onClose)
                        .testTag("voice_close_btn")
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

            // Row 2: Live speech preview + Start/Stop Mic Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .background(keyBg, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    if (runtimeState.isVoiceListening) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = null,
                            tint = activeRed,
                            modifier = Modifier
                                .size(18.dp)
                                .scale(micScale)
                        )
                    }
                    val displayText = when {
                        runtimeState.voiceError != null -> runtimeState.voiceError
                        runtimeState.voicePartialText.isNotBlank() -> runtimeState.voicePartialText
                        runtimeState.isVoiceListening -> "በ${runtimeState.voiceLang.label} ይናገሩ..."
                        else -> "ለመናገር «ጀምር»ን ይጫኑ (${runtimeState.voiceLang.label})"
                    }
                    val displayColor = when {
                        runtimeState.voiceError != null -> activeRed
                        runtimeState.voicePartialText.isNotBlank() -> keyText
                        runtimeState.isVoiceListening -> accent
                        else -> subtleText
                    }
                    Text(
                        text = displayText,
                        color = displayColor,
                        fontSize = 12.sp,
                        fontFamily = fontFamily,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    color = if (runtimeState.isVoiceListening) activeRed else accent,
                    shape = CircleShape,
                    modifier = Modifier
                        .height(34.dp)
                        .clickable(onClick = onToggleListening)
                        .testTag("voice_toggle_listen_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = if (runtimeState.isVoiceListening) Icons.Filled.Stop else Icons.Filled.Mic,
                            contentDescription = if (runtimeState.isVoiceListening) "አቁም" else "ጀምር",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (runtimeState.isVoiceListening) "አቁም" else "ጀምር",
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
