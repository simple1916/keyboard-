package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.UnicodeStyleEngine
import com.example.model.KeyboardSettings
import com.example.model.TextDecorationStyle
import com.example.model.UnicodeFontStyle

@Composable
fun StyleLabScreen(
    settings: KeyboardSettings,
    onSelectFontStyle: (UnicodeFontStyle) -> Unit,
    onSelectDecoration: (TextDecorationStyle) -> Unit,
    onCopyStyled: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var sampleInput by remember { mutableStateOf("Selam • ሰላም") }
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Font Styles, 1 = Decorations

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "የቅርጸ-ቁምፊና የጌጣጌጥ ስቱዲዮ",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary
        )

        OutlinedTextField(
            value = sampleInput,
            onValueChange = { sampleInput = it },
            label = { Text("መሞከሪያ ጽሑፍ ያስገቡ") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("style_lab_input")
        )

        // Live combined preview card
        val combinedPreview = UnicodeStyleEngine.styleText(
            sampleInput.ifBlank { "Selam Ethiopia" },
            settings.activeFontStyle,
            settings.activeDecoration
        )
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "አሁን የተመረጠው ውጤት",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = combinedPreview,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { onCopyStyled(combinedPreview) },
                    modifier = Modifier.testTag("btn_copy_combined_style")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = "ቅዳ",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("ቅዳ")
                }
            }
        }

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                modifier = Modifier.testTag("tab_font_styles")
            ) {
                Text("ቅርጸ-ቁምፊ (${UnicodeFontStyle.entries.size})")
            }
            SegmentedButton(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                modifier = Modifier.testTag("tab_decorations")
            ) {
                Text("ጌጣጌጦች (${TextDecorationStyle.entries.size})")
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (activeTab == 0) {
                items(UnicodeFontStyle.entries) { style ->
                    val selected = style == settings.activeFontStyle
                    val preview = UnicodeStyleEngine.styleText(
                        sampleInput.ifBlank { "Selam" },
                        style,
                        TextDecorationStyle.NONE
                    )
                    StyleOptionCard(
                        title = style.amharicLabel,
                        preview = preview,
                        selected = selected,
                        tag = "studio_font_${style.id}",
                        onSelect = { onSelectFontStyle(style) },
                        onCopy = { onCopyStyled(preview) }
                    )
                }
            } else {
                items(TextDecorationStyle.entries) { deco ->
                    val selected = deco == settings.activeDecoration
                    val preview = UnicodeStyleEngine.styleText(
                        sampleInput.ifBlank { "ሰላም" },
                        settings.activeFontStyle,
                        deco
                    )
                    StyleOptionCard(
                        title = deco.amharicLabel,
                        preview = preview,
                        selected = selected,
                        tag = "studio_deco_${deco.id}",
                        onSelect = { onSelectDecoration(deco) },
                        onCopy = { onCopyStyled(preview) }
                    )
                }
            }
        }
    }
}

@Composable
private fun StyleOptionCard(
    title: String,
    preview: String,
    selected: Boolean,
    tag: String,
    onSelect: () -> Unit,
    onCopy: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = preview,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onCopy,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("ቅዳ", fontSize = 12.sp)
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "ተመርጧል",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                            .size(22.dp)
                    )
                }
            }
        }
    }
}
