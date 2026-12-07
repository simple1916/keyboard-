package com.example.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.R
import com.example.model.KeyboardFontFace

object FontFaceResolver {
    val NotoSansEthiopic = FontFamily(Font(R.font.noto_sans_ethiopic, FontWeight.Normal))
    val NotoSerifEthiopic = FontFamily(Font(R.font.noto_serif_ethiopic, FontWeight.Normal))
    val Outfit = FontFamily(Font(R.font.outfit, FontWeight.Normal))
    val SpaceGrotesk = FontFamily(Font(R.font.space_grotesk, FontWeight.Normal))
    val PlayfairDisplay = FontFamily(Font(R.font.playfair_display, FontWeight.Normal))
    val JetBrainsMono = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Normal))

    fun resolve(face: KeyboardFontFace): FontFamily {
        return when (face) {
            KeyboardFontFace.NOTO_SANS_ETHIOPIC -> NotoSansEthiopic
            KeyboardFontFace.NOTO_SERIF_ETHIOPIC -> NotoSerifEthiopic
            KeyboardFontFace.OUTFIT -> Outfit
            KeyboardFontFace.SPACE_GROTESK -> SpaceGrotesk
            KeyboardFontFace.PLAYFAIR_DISPLAY -> PlayfairDisplay
            KeyboardFontFace.JETBRAINS_MONO -> JetBrainsMono
        }
    }
}
