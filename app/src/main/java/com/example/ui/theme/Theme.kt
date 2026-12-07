package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val QineDarkColorScheme = darkColorScheme(
    primary = WarmGold,
    onPrimary = WarmGoldDark,
    secondary = EthiopianEmerald,
    onSecondary = SoftIvory,
    tertiary = WarmGold,
    background = ObsidianBg,
    onBackground = SoftIvory,
    surface = ObsidianSurface,
    onSurface = SoftIvory,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = MutedSlate,
    outline = OutlineSubtle,
    error = RoseError
)

private val ColorPaletteLightVariant = androidx.compose.ui.graphics.Color(0xFFECE7DA)
private val ColorPaletteLightOutline = androidx.compose.ui.graphics.Color(0xFFD5CEBE)

private val QineLightColorScheme = lightColorScheme(
    primary = LightGoldPrimary,
    onPrimary = LightCardSurface,
    secondary = LightEmeraldSecondary,
    onSecondary = LightCardSurface,
    tertiary = LightGoldPrimary,
    background = LightIvoryBg,
    onBackground = LightInk,
    surface = LightCardSurface,
    onSurface = LightInk,
    surfaceVariant = ColorPaletteLightVariant,
    onSurfaceVariant = LightMutedInk,
    outline = ColorPaletteLightOutline,
    error = RoseError
)

@Composable
fun QineKeyboardTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> QineDarkColorScheme
        else -> QineLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = QineTypography,
        content = content
    )
}
