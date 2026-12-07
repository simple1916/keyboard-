package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.KeyShapeStyle
import com.example.model.KeyboardFontFace
import com.example.model.KeyboardLanguage
import com.example.model.KeyboardSettings
import com.example.model.KeyboardThemePreset
import com.example.model.OneHandedMode
import com.example.model.TextDecorationStyle
import com.example.model.UnicodeFontStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.qineDataStore: DataStore<Preferences> by preferencesDataStore(name = "qine_keyboard_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("active_language")
        val FONT_STYLE = stringPreferencesKey("active_font_style")
        val DECORATION = stringPreferencesKey("active_decoration")
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val KEY_SHAPE = stringPreferencesKey("key_shape")
        val FONT_FACE = stringPreferencesKey("font_face")
        val HEIGHT_PERCENT = intPreferencesKey("height_percent")
        val NUMBER_ROW = booleanPreferencesKey("show_number_row")
        val KEY_BORDERS = booleanPreferencesKey("show_key_borders")
        val HAPTIC = booleanPreferencesKey("haptic_feedback")
        val SOUND = booleanPreferencesKey("sound_feedback")
        val AUTO_CAPS = booleanPreferencesKey("auto_capitalize")
        val DOUBLE_SPACE_PERIOD = booleanPreferencesKey("double_space_period")
        val BG_URI = stringPreferencesKey("custom_bg_uri")
        val USE_DEFAULT_WALLPAPER = booleanPreferencesKey("use_default_wallpaper")
        val BG_DIM = floatPreferencesKey("bg_dim_alpha")
        val ONE_HANDED = stringPreferencesKey("one_handed_mode")
        val RECENT_EMOJIS = stringPreferencesKey("recent_emojis")
        val SILENT_DEFAULT_V2 = booleanPreferencesKey("silent_default_applied_v2")
    }

    val settingsFlow: Flow<KeyboardSettings> = context.qineDataStore.data.map { prefs ->
        val silentV2Applied = prefs[Keys.SILENT_DEFAULT_V2] ?: false
        KeyboardSettings(
            activeLanguage = prefs[Keys.LANGUAGE]?.let { code ->
                KeyboardLanguage.entries.firstOrNull { it.code == code }
            } ?: KeyboardLanguage.AMHARIC_PHONETIC,
            activeFontStyle = UnicodeFontStyle.fromId(prefs[Keys.FONT_STYLE] ?: "normal"),
            activeDecoration = TextDecorationStyle.fromId(prefs[Keys.DECORATION] ?: "none"),
            themePreset = KeyboardThemePreset.fromId(prefs[Keys.THEME_PRESET] ?: "clean_classic"),
            keyShapeStyle = KeyShapeStyle.fromId(prefs[Keys.KEY_SHAPE] ?: "rounded"),
            keyboardFontFace = KeyboardFontFace.fromId(prefs[Keys.FONT_FACE] ?: "noto_sans_ethiopic"),
            keyboardHeightPercent = (prefs[Keys.HEIGHT_PERCENT] ?: 100).coerceIn(75, 135),
            showNumberRow = prefs[Keys.NUMBER_ROW] ?: false,
            showKeyBorders = prefs[Keys.KEY_BORDERS] ?: false,
            hapticFeedback = if (silentV2Applied) (prefs[Keys.HAPTIC] ?: false) else false,
            soundFeedback = if (silentV2Applied) (prefs[Keys.SOUND] ?: false) else false,
            autoCapitalize = prefs[Keys.AUTO_CAPS] ?: true,
            doubleSpacePeriod = prefs[Keys.DOUBLE_SPACE_PERIOD] ?: true,
            useDefaultWallpaper = prefs[Keys.USE_DEFAULT_WALLPAPER] ?: true,
            customBackgroundUri = prefs[Keys.BG_URI]?.takeIf { it.isNotBlank() },
            backgroundDimAlpha = (prefs[Keys.BG_DIM] ?: 0.34f).coerceIn(0.1f, 0.85f),
            oneHandedMode = prefs[Keys.ONE_HANDED]?.let { name ->
                OneHandedMode.entries.firstOrNull { it.name == name }
            } ?: OneHandedMode.NONE
        )
    }

    suspend fun updateLanguage(language: KeyboardLanguage) {
        context.qineDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun updateFontStyle(style: UnicodeFontStyle) {
        context.qineDataStore.edit { it[Keys.FONT_STYLE] = style.id }
    }

    suspend fun updateDecoration(decoration: TextDecorationStyle) {
        context.qineDataStore.edit { it[Keys.DECORATION] = decoration.id }
    }

    suspend fun updateThemePreset(preset: KeyboardThemePreset) {
        context.qineDataStore.edit { it[Keys.THEME_PRESET] = preset.id }
    }

    suspend fun updateKeyShape(shape: KeyShapeStyle) {
        context.qineDataStore.edit { it[Keys.KEY_SHAPE] = shape.id }
    }

    suspend fun updateKeyboardFontFace(face: KeyboardFontFace) {
        context.qineDataStore.edit { it[Keys.FONT_FACE] = face.id }
    }

    suspend fun updateHeightPercent(percent: Int) {
        context.qineDataStore.edit { it[Keys.HEIGHT_PERCENT] = percent.coerceIn(75, 135) }
    }

    private val defaultRecentEmojis = listOf(
        "⌨️", "🤔", "😮", "😁", "😴", "💤", "😍", "👌",
        "🍰", "🎉", "🙄", "😳", "😃", "😯", "🤭", "😎",
        "😜", "😊", "🙀", "🙏", "🤨", "☕", "👋", "😔",
        "🤣", "😘", "😟", "🤩", "🤓", "💑", "💋", "😉"
    )

    val recentEmojisFlow: Flow<List<String>> = context.qineDataStore.data.map { prefs ->
        val raw = prefs[Keys.RECENT_EMOJIS]
        if (raw.isNullOrBlank()) {
            defaultRecentEmojis
        } else {
            raw.split("\u001F").filter { it.isNotBlank() }.distinct()
        }
    }

    suspend fun recordRecentEmoji(emoji: String) {
        context.qineDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_EMOJIS]
                ?.split("\u001F")
                ?.filter { it.isNotBlank() }
                ?.distinct()
                ?: defaultRecentEmojis
            val updated = (listOf(emoji) + current.filter { it != emoji }).take(40)
            prefs[Keys.RECENT_EMOJIS] = updated.joinToString("\u001F")
        }
    }

    suspend fun updateShowNumberRow(show: Boolean) {
        context.qineDataStore.edit { it[Keys.NUMBER_ROW] = show }
    }

    suspend fun updateShowKeyBorders(show: Boolean) {
        context.qineDataStore.edit { it[Keys.KEY_BORDERS] = show }
    }

    suspend fun updateHapticFeedback(enabled: Boolean) {
        context.qineDataStore.edit {
            it[Keys.SILENT_DEFAULT_V2] = true
            it[Keys.HAPTIC] = enabled
        }
    }

    suspend fun updateSoundFeedback(enabled: Boolean) {
        context.qineDataStore.edit {
            it[Keys.SILENT_DEFAULT_V2] = true
            it[Keys.SOUND] = enabled
        }
    }

    suspend fun updateAutoCapitalize(enabled: Boolean) {
        context.qineDataStore.edit { it[Keys.AUTO_CAPS] = enabled }
    }

    suspend fun updateDoubleSpacePeriod(enabled: Boolean) {
        context.qineDataStore.edit { it[Keys.DOUBLE_SPACE_PERIOD] = enabled }
    }

    suspend fun updateCustomBackgroundUri(uri: String?) {
        context.qineDataStore.edit {
            if (uri.isNullOrBlank()) {
                it.remove(Keys.BG_URI)
            } else {
                it[Keys.BG_URI] = uri
                it[Keys.USE_DEFAULT_WALLPAPER] = false
            }
        }
    }

    suspend fun updateUseDefaultWallpaper(enabled: Boolean) {
        context.qineDataStore.edit {
            it[Keys.USE_DEFAULT_WALLPAPER] = enabled
            if (enabled) {
                it.remove(Keys.BG_URI)
            }
        }
    }

    suspend fun updateBackgroundDimAlpha(alpha: Float) {
        context.qineDataStore.edit { it[Keys.BG_DIM] = alpha.coerceIn(0.1f, 0.85f) }
    }

    suspend fun updateOneHandedMode(mode: OneHandedMode) {
        context.qineDataStore.edit { it[Keys.ONE_HANDED] = mode.name }
    }
}
