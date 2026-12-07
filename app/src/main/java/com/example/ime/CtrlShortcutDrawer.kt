package com.example.ime

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.CtrlShortcutEngine

@Composable
fun CtrlQuickStrip(
    ctrlMode: CtrlMode,
    statusNotice: String?,
    keyBg: Color,
    specialKeyBg: Color,
    accent: Color,
    keyText: Color,
    subtleText: Color,
    fontFamily: FontFamily,
    onToggleLock: () -> Unit,
    onExecuteShortcut: (Char) -> Unit,
    onOpenFullGrid: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (!statusNotice.isNullOrBlank()) {
            Surface(
                color = accent.copy(alpha = 0.16f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = statusNotice,
                        color = accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (ctrlMode != CtrlMode.OFF) {
                        Text(
                            text = if (ctrlMode == CtrlMode.LOCKED) "LOCK ON" else "አንዴ",
                            color = accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        if (ctrlMode != CtrlMode.OFF) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Lock toggle pill
                Surface(
                    color = if (ctrlMode == CtrlMode.LOCKED) accent else specialKeyBg,
                    shape = CircleShape,
                    modifier = Modifier
                        .height(30.dp)
                        .clickable(onClick = onToggleLock)
                        .testTag("ctrl_lock_toggle")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 9.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Ctrl Lock",
                            tint = if (ctrlMode == CtrlMode.LOCKED) Color.White else accent,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "Lock",
                            color = if (ctrlMode == CtrlMode.LOCKED) Color.White else keyText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // All shortcuts drawer button
                Surface(
                    color = specialKeyBg,
                    shape = CircleShape,
                    modifier = Modifier
                        .height(30.dp)
                        .clickable(onClick = onOpenFullGrid)
                        .testTag("ctrl_open_all_grid")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Text(
                            text = "A–Z ሁሉም",
                            color = accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = fontFamily
                        )
                    }
                }

                CtrlShortcutEngine.quickRowShortcuts.forEach { spec ->
                    Surface(
                        color = keyBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .height(30.dp)
                            .clickable { onExecuteShortcut(spec.letter) }
                            .testTag("ctrl_quick_${spec.letter}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            Text(
                                text = spec.badge,
                                color = accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = spec.amharicTitle,
                                color = subtleText,
                                fontSize = 10.sp,
                                fontFamily = fontFamily,
                                maxLines = 1
                            )
                        }
                    }
                }

                Surface(
                    color = specialKeyBg,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(30.dp)
                        .clickable(onClick = onDismiss)
                        .testTag("ctrl_bar_close")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Ctrl ዝጋ",
                            tint = keyText,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CtrlShortcutsDrawer(
    ctrlMode: CtrlMode,
    statusNotice: String?,
    keyBg: Color,
    specialKeyBg: Color,
    accent: Color,
    keyText: Color,
    subtleText: Color,
    fontFamily: FontFamily,
    onExecuteShortcut: (Char) -> Unit,
    onActivateCtrlKeys: () -> Unit,
    onClose: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "የኮምፒውተር አቋራጮች (Ctrl A–Z)",
                color = accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = fontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = if (ctrlMode != CtrlMode.OFF) accent else specialKeyBg,
                    shape = CircleShape,
                    modifier = Modifier
                        .clickable(onClick = onActivateCtrlKeys)
                        .testTag("ctrl_drawer_use_keys")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Keyboard,
                            contentDescription = "Ctrl ቁልፎች",
                            tint = if (ctrlMode != CtrlMode.OFF) Color.White else accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "ቁልፎች ላይ",
                            color = if (ctrlMode != CtrlMode.OFF) Color.White else keyText,
                            fontSize = 11.sp,
                            fontFamily = fontFamily
                        )
                    }
                }
                Surface(
                    color = accent.copy(alpha = 0.14f),
                    shape = CircleShape,
                    modifier = Modifier
                        .clickable(onClick = onClose)
                        .testTag("ctrl_drawer_close")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "ዝጋ",
                            tint = keyText,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "ዝጋ",
                            color = keyText,
                            fontSize = 11.sp,
                            fontFamily = fontFamily
                        )
                    }
                }
            }
        }

        if (!statusNotice.isNullOrBlank()) {
            Text(
                text = statusNotice,
                color = accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = fontFamily,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(CtrlShortcutEngine.allShortcuts, key = { it.letter }) { spec ->
                Surface(
                    color = keyBg,
                    shape = RoundedCornerShape(12.dp),
                    shadowElevation = 1.dp,
                    border = BorderStroke(0.75.dp, accent.copy(alpha = 0.18f)),
                    modifier = Modifier
                        .clickable { onExecuteShortcut(spec.letter) }
                        .testTag("ctrl_grid_${spec.letter}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Surface(
                            color = accent.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = spec.badge,
                                color = accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = spec.amharicTitle,
                                color = keyText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = fontFamily,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = spec.englishTitle,
                                color = subtleText,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
