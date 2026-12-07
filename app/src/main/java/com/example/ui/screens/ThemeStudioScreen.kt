package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.KeyShapeStyle
import com.example.model.KeyboardFontFace
import com.example.model.KeyboardSettings
import com.example.model.KeyboardThemePreset
import com.example.ui.theme.FontFaceResolver
import kotlin.math.roundToInt

@Composable
fun ThemeStudioScreen(
    settings: KeyboardSettings,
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
    modifier: Modifier = Modifier
) {
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickBackgroundUri(uri)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "የኪቦርድ ውበትና ቅንብር",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary
        )

        // 1. Theme Presets
        SectionTitle("የቀለም ገጽታዎች (Themes)")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            KeyboardThemePreset.entries.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { preset ->
                        val selected = preset == settings.themePreset
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(preset.backgroundHex)),
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) Color(preset.accentHex) else MaterialTheme.colorScheme.outline
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSelectTheme(preset) }
                                .testTag("theme_preset_${preset.id}")
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(Color(preset.keyBgHex))
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(Color(preset.accentHex))
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "ተመርጧል",
                                            tint = Color(preset.accentHex),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = preset.amharicName,
                                    color = Color(preset.keyTextHex),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Custom Background Photo & Default Wallpaper
        SectionTitle("የኪቦርድ የጀርባ ምስል")
        val hasAnyWallpaper = !settings.customBackgroundUri.isNullOrBlank() || settings.useDefaultWallpaper
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (hasAnyWallpaper) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp)
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        if (!settings.customBackgroundUri.isNullOrBlank()) {
                            AsyncImage(
                                model = Uri.parse(settings.customBackgroundUri),
                                contentDescription = "የተመረጠ የጀርባ ምስል",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.bg_qine_default),
                                contentDescription = "ነባሪ የጀርባ ምስል",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_pick_wallpaper")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Image,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("ፎቶ ምረጥ")
                    }
                    if (hasAnyWallpaper) {
                        OutlinedButton(
                            onClick = onClearBackground,
                            modifier = Modifier.testTag("btn_clear_wallpaper")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "አስወግድ",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("አስወግድ")
                        }
                    }
                }

                if (!settings.useDefaultWallpaper || !settings.customBackgroundUri.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = onRestoreDefaultWallpaper,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_restore_default_wallpaper")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Restore,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("ነባሪውን ምስል መልስ")
                    }
                }

                if (hasAnyWallpaper) {
                    Text(
                        text = "የጀርባ መሸፈኛ ጥቁረት (${(settings.backgroundDimAlpha * 100).roundToInt()}%)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Slider(
                        value = settings.backgroundDimAlpha,
                        onValueChange = onBackgroundDimChange,
                        valueRange = 0.12f..0.85f
                    )
                }
            }
        }

        // 3. Key Shape & Keyboard Font Face
        SectionTitle("የቁልፍ ቅርጽ እና የፊደል ገጽታ")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            KeyShapeStyle.entries.forEach { shape ->
                val selected = shape == settings.keyShapeStyle
                Surface(
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(shape.cornerRadiusDp.dp),
                    border = BorderStroke(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelectKeyShape(shape) }
                        .testTag("key_shape_${shape.id}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp)
                    ) {
                        Text(
                            text = shape.amharicLabel,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            KeyboardFontFace.entries.forEach { face ->
                val selected = face == settings.keyboardFontFace
                Surface(
                    color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectFontFace(face) }
                        .testTag("font_face_${face.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${face.displayName}  •  ሰላም Selam",
                            fontFamily = FontFaceResolver.resolve(face),
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "ተመርጧል",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // 4. Layout & Behavior Controls
        SectionTitle("መጠን እና የንክኪ ቅንብሮች")
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "የኪቦርድ መጠን / ከፍታ (${settings.keyboardHeightPercent}%)",
                    style = MaterialTheme.typography.titleMedium
                )
                Slider(
                    value = settings.keyboardHeightPercent.toFloat(),
                    onValueChange = { onHeightChange(it.roundToInt()) },
                    valueRange = 75f..135f,
                    modifier = Modifier.testTag("slider_keyboard_height")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(85 to "ትንሽ", 100 to "መደበኛ", 120 to "ትልቅ").forEach { (pct, label) ->
                        val active = kotlin.math.abs(settings.keyboardHeightPercent - pct) <= 4
                        Surface(
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onHeightChange(pct) }
                                .testTag("size_preset_$pct")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                Text(
                                    text = "$label ($pct%)",
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                ToggleRow("የቁጥር መስመር አሳይ (1-0)", settings.showNumberRow, onShowNumberRowChange)
                ToggleRow("የቁልፍ ጠርዝ መሥመር አሳይ", settings.showKeyBorders, onShowBordersChange)
                ToggleRow("የንክኪ ንዝረት (Haptic)", settings.hapticFeedback, onHapticChange)
                ToggleRow("የቁልፍ ድምፅ", settings.soundFeedback, onSoundChange)
                ToggleRow("ራስ-ሰር ካፒታል ፊደል", settings.autoCapitalize, onAutoCapsChange)
                ToggleRow("ድርብ ስፔስ ነጥብ (። / .)", settings.doubleSpacePeriod, onDoubleSpacePeriodChange)
            }
        }

        // 5. Developer Identity & Contact Info
        val devContext = LocalContext.current
        SectionTitle("ስለ መተግበሪያውና አበልጻጊው")
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("developer_info_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Taklish keyboard",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = "አበልጻጊ",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "አበልጻጊ፦ Takluu Mindaa",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "ለተጨማሪ መረጃ እና አስተያየት ከታች ባሉት አድራሻዎች ማግኘት ይችላሉ፦",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                devContext.startActivity(
                                    Intent(Intent.ACTION_DIAL, Uri.parse("tel:0905258463")).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_call_developer")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Phone,
                            contentDescription = "ስልክ ደውል",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "0905258463",
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                devContext.startActivity(
                                    Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:taklishmindaa767@gmail.com")).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_email_developer")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Email,
                            contentDescription = "ኢሜይል ላክ",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "ኢሜይል ላክ",
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                    }
                }
                Text(
                    text = "taklishmindaa767@gmail.com",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground
    )
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
