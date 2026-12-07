package com.example.ime

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.EmojiNature
import androidx.compose.material.icons.filled.EmojiObjects
import androidx.compose.material.icons.filled.EmojiPeople
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.EmojiEmotions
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.EmojiCatalog
import com.example.engine.EmojiCategory

private enum class EmojiBottomTab {
    EMOJI,
    COMBOS,
    KAOMOJI
}

@Composable
fun EmojiPickerDrawer(
    recentEmojis: List<String>,
    keyBg: Color,
    specialKeyBg: Color,
    accent: Color,
    keyText: Color,
    subtleText: Color,
    fontFamily: FontFamily,
    onPickEmoji: (String) -> Unit,
    onBackspace: () -> Unit,
    onOpenFontStyles: () -> Unit,
    onClose: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(EmojiCategory.RECENT) }
    var bottomTab by remember { mutableStateOf(EmojiBottomTab.EMOJI) }

    val categoryChips: List<Triple<EmojiCategory, String, ImageVector>> = remember {
        listOf(
            Triple(EmojiCategory.RECENT, "ቅርብ", Icons.Filled.Schedule),
            Triple(EmojiCategory.FLAGS, "ባንዲራ 🇪🇹", Icons.Filled.Flag),
            Triple(EmojiCategory.SMILEYS, "ስሜት", Icons.Filled.EmojiEmotions),
            Triple(EmojiCategory.PEOPLE, "ሰዎች", Icons.Filled.EmojiPeople),
            Triple(EmojiCategory.CELEBRATION, "በዓል", Icons.Filled.EmojiEvents),
            Triple(EmojiCategory.FOOD, "ምግብ", Icons.Filled.LocalCafe),
            Triple(EmojiCategory.TRAVEL, "ጉዞ", Icons.Filled.DirectionsCar),
            Triple(EmojiCategory.ANIMALS, "እንስሳት", Icons.Filled.EmojiNature),
            Triple(EmojiCategory.OBJECTS, "ምልክት", Icons.Filled.EmojiObjects),
            Triple(EmojiCategory.COMBOS, "ጥምረት", Icons.Filled.AutoAwesome)
        )
    }

    val searchResults = remember(searchQuery) {
        if (searchQuery.isBlank()) emptyList() else EmojiCatalog.search(searchQuery, limit = 320)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Row 1: [←] [🔍 Search Emojis & Countries] [🇪🇹 ባንዲራ]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                color = keyBg,
                shape = CircleShape,
                shadowElevation = 1.dp,
                modifier = Modifier
                    .size(34.dp)
                    .clickable(onClick = onClose)
                    .testTag("emoji_back_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "ተመለስ",
                        tint = keyText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Search Pill (now roomy for searching countries or emojis!)
            Surface(
                color = keyBg,
                shape = CircleShape,
                shadowElevation = 1.dp,
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "ፈልግ",
                        tint = subtleText,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = if (selectedCategory == EmojiCategory.FLAGS) {
                                    "ሀገር ፈልግ (ethiopia, ኢትዮጵያ...)"
                                } else {
                                    "ፈልግ (${EmojiCatalog.totalCount}+ ኢሞጂ እና ባንዲራ)"
                                },
                                color = subtleText,
                                fontSize = 11.sp,
                                fontFamily = fontFamily,
                                maxLines = 1
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = keyText,
                                fontSize = 13.sp,
                                fontFamily = fontFamily
                            ),
                            cursorBrush = SolidColor(accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("emoji_search_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "አጽዳ",
                            tint = subtleText,
                            modifier = Modifier
                                .size(15.dp)
                                .clickable { searchQuery = "" }
                        )
                    }
                }
            }

            // Direct World Flags Quick-Jump Chip
            val flagsActive = bottomTab == EmojiBottomTab.EMOJI && selectedCategory == EmojiCategory.FLAGS && searchQuery.isBlank()
            Surface(
                color = if (flagsActive) accent else keyBg,
                shape = CircleShape,
                shadowElevation = 1.dp,
                modifier = Modifier
                    .height(34.dp)
                    .clickable {
                        bottomTab = EmojiBottomTab.EMOJI
                        selectedCategory = EmojiCategory.FLAGS
                        searchQuery = ""
                    }
                    .testTag("emoji_quick_flags_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp)
                ) {
                    Text(text = "🌍", fontSize = 15.sp)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "ባንዲራ",
                        color = if (flagsActive) Color.White else keyText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = fontFamily
                    )
                }
            }
        }

        // Top Row 2: Scrollable Category Strip with Flags upfront
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            categoryChips.forEach { (cat, label, icon) ->
                val isSelected = searchQuery.isBlank() &&
                    ((cat == EmojiCategory.COMBOS && bottomTab == EmojiBottomTab.COMBOS) ||
                        (cat != EmojiCategory.COMBOS && bottomTab == EmojiBottomTab.EMOJI && selectedCategory == cat))
                Surface(
                    color = if (isSelected) accent.copy(alpha = 0.22f) else keyBg.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .height(30.dp)
                        .clickable {
                            bottomTab = if (cat == EmojiCategory.COMBOS) {
                                EmojiBottomTab.COMBOS
                            } else {
                                EmojiBottomTab.EMOJI
                            }
                            selectedCategory = cat
                            searchQuery = ""
                        }
                        .testTag("emoji_cat_${cat.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 9.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = cat.amharicTitle,
                            tint = if (isSelected) accent else subtleText,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = label,
                            color = if (isSelected) accent else keyText,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontFamily = fontFamily,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Main 8-Column Dense Grid
        Box(modifier = Modifier.weight(1f)) {
            when {
                searchQuery.isNotBlank() -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(8),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item(span = { GridItemSpan(8) }) {
                            SectionLabel(
                                text = "የፍለጋ ውጤቶች (${searchResults.size})",
                                color = subtleText,
                                fontFamily = fontFamily
                            )
                        }
                        items(searchResults) { item ->
                            EmojiCell(glyph = item.glyph, onTap = { onPickEmoji(item.glyph) })
                        }
                    }
                }

                bottomTab == EmojiBottomTab.KAOMOJI -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item(span = { GridItemSpan(3) }) {
                            SectionLabel(
                                text = "የጽሑፍ ፊቶች (Kaomoji)",
                                color = subtleText,
                                fontFamily = fontFamily
                            )
                        }
                        items(EmojiCatalog.kaomojiList) { kao ->
                            Surface(
                                color = keyBg,
                                shape = RoundedCornerShape(10.dp),
                                shadowElevation = 1.dp,
                                modifier = Modifier
                                    .height(40.dp)
                                    .clickable { onPickEmoji(kao) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = kao,
                                        color = keyText,
                                        fontSize = 13.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                bottomTab == EmojiBottomTab.COMBOS -> {
                    val combos = remember { EmojiCatalog.byCategory[EmojiCategory.COMBOS].orEmpty() }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(6),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item(span = { GridItemSpan(6) }) {
                            SectionLabel(
                                text = "${EmojiCategory.COMBOS.amharicTitle} (${combos.size})",
                                color = subtleText,
                                fontFamily = fontFamily
                            )
                        }
                        items(combos) { entry ->
                            EmojiCell(
                                glyph = entry.glyph,
                                fontSize = 20,
                                onTap = { onPickEmoji(entry.glyph) }
                            )
                        }
                    }
                }

                selectedCategory == EmojiCategory.RECENT -> {
                    val uniqueRecents = remember(recentEmojis) { recentEmojis.distinct() }
                    val smileys = remember { EmojiCatalog.byCategory[EmojiCategory.SMILEYS].orEmpty() }
                    val people = remember { EmojiCatalog.byCategory[EmojiCategory.PEOPLE].orEmpty() }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(8),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item(span = { GridItemSpan(8) }) {
                            SectionLabel(
                                text = "Recent Emoji • ${EmojiCatalog.totalCount}+ ኢሞጂዎች",
                                color = subtleText,
                                fontFamily = fontFamily
                            )
                        }
                        items(uniqueRecents, key = { "recent_$it" }) { glyph ->
                            EmojiCell(glyph = glyph, onTap = { onPickEmoji(glyph) })
                        }
                        item(span = { GridItemSpan(8) }) {
                            SectionLabel(
                                text = "Smileys & Emotions (${smileys.size})",
                                color = subtleText,
                                fontFamily = fontFamily
                            )
                        }
                        items(smileys, key = { "smiley_${it.glyph}" }) { entry ->
                            EmojiCell(glyph = entry.glyph, onTap = { onPickEmoji(entry.glyph) })
                        }
                        item(span = { GridItemSpan(8) }) {
                            SectionLabel(
                                text = "People & Gestures (${people.size})",
                                color = subtleText,
                                fontFamily = fontFamily
                            )
                        }
                        items(people, key = { "people_${it.glyph}" }) { entry ->
                            EmojiCell(glyph = entry.glyph, onTap = { onPickEmoji(entry.glyph) })
                        }
                    }
                }

                else -> {
                    val itemsForCat = remember(selectedCategory) {
                        EmojiCatalog.byCategory[selectedCategory].orEmpty()
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(8),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item(span = { GridItemSpan(8) }) {
                            SectionLabel(
                                text = "${selectedCategory.englishTitle} (${itemsForCat.size})",
                                color = subtleText,
                                fontFamily = fontFamily
                            )
                        }
                        items(itemsForCat, key = { "${selectedCategory.id}_${it.glyph}" }) { entry ->
                            EmojiCell(glyph = entry.glyph, onTap = { onPickEmoji(entry.glyph) })
                        }
                    }
                }
            }
        }

        // Bottom Bar matching screenshot: [ABC] [😊] [✨] [Aa] [:-)] [⌫]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = Color.Transparent,
                shape = CircleShape,
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .clickable(onClick = onClose)
                    .testTag("emoji_abc_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "ABC",
                        color = keyText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Surface(
                color = if (bottomTab == EmojiBottomTab.EMOJI) accent.copy(alpha = 0.2f) else keyBg,
                shape = CircleShape,
                modifier = Modifier
                    .weight(1.2f)
                    .height(38.dp)
                    .clickable {
                        bottomTab = EmojiBottomTab.EMOJI
                        if (selectedCategory == EmojiCategory.COMBOS) {
                            selectedCategory = EmojiCategory.RECENT
                        }
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.EmojiEmotions,
                        contentDescription = "ኢሞጂ",
                        tint = if (bottomTab == EmojiBottomTab.EMOJI) accent else subtleText,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Surface(
                color = if (bottomTab == EmojiBottomTab.COMBOS) accent.copy(alpha = 0.2f) else keyBg,
                shape = RoundedCornerShape(10.dp),
                shadowElevation = 0.5.dp,
                modifier = Modifier
                    .weight(1.2f)
                    .height(38.dp)
                    .clickable { bottomTab = EmojiBottomTab.COMBOS }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = "ጥምረቶች",
                        tint = if (bottomTab == EmojiBottomTab.COMBOS) accent else subtleText,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Surface(
                color = keyBg,
                shape = RoundedCornerShape(10.dp),
                shadowElevation = 0.5.dp,
                modifier = Modifier
                    .weight(1.1f)
                    .height(38.dp)
                    .clickable(onClick = onOpenFontStyles)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "Aa",
                        color = keyText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Surface(
                color = if (bottomTab == EmojiBottomTab.KAOMOJI) accent.copy(alpha = 0.2f) else keyBg,
                shape = RoundedCornerShape(10.dp),
                shadowElevation = 0.5.dp,
                modifier = Modifier
                    .weight(1.2f)
                    .height(38.dp)
                    .clickable { bottomTab = EmojiBottomTab.KAOMOJI }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = ":-)",
                        color = if (bottomTab == EmojiBottomTab.KAOMOJI) accent else keyText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Surface(
                color = specialKeyBg,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1.1f)
                    .height(38.dp)
                    .clickable(onClick = onBackspace)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                        contentDescription = "Backspace",
                        tint = keyText,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(
    text: String,
    color: Color,
    fontFamily: FontFamily
) {
    Text(
        text = text,
        color = color,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        fontFamily = fontFamily,
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
    )
}

@Composable
private fun EmojiCell(
    glyph: String,
    fontSize: Int = 25,
    onTap: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(40.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onTap)
    ) {
        Text(text = glyph, fontSize = fontSize.sp)
    }
}
