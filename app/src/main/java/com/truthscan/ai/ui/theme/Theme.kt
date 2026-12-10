package com.truthscan.ai.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.truthscan.ai.data.model.Verdict

object TruthColors {
    val MidnightBg = Color(0xFF050814)
    val DeepNavy = Color(0xFF0A1026)
    val ElectricBlue = Color(0xFF2979FF)
    val VioletGlow = Color(0xFF7C3AED)
    val PurpleAccent = Color(0xFF9333EA)
    val CyanHighlight = Color(0xFF00E5FF)
    val MintAccent = Color(0xFF00E676)
    val AmberWarn = Color(0xFFFFB300)
    val OrangePartial = Color(0xFFFF6D00)
    val CrimsonFalse = Color(0xFFFF3D57)
    val SlateNeutral = Color(0xFF94A3B8)

    fun forVerdict(verdict: Verdict): Color = when (verdict) {
        Verdict.VERIFIED -> MintAccent
        Verdict.MOSTLY_TRUE -> Color(0xFF34D399)
        Verdict.MISLEADING -> AmberWarn
        Verdict.PARTLY_FALSE -> OrangePartial
        Verdict.FALSE -> CrimsonFalse
        Verdict.UNVERIFIED -> SlateNeutral
        Verdict.DEVELOPING -> CyanHighlight
    }
}

data class GlassPalette(
    val isDark: Boolean,
    val bgTop: Color,
    val bgBottom: Color,
    val cardFill: Color,
    val cardHighlight: Color,
    val borderStart: Color,
    val borderEnd: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val navBarFill: Color
)

val LocalGlassPalette = staticCompositionLocalOf {
    DarkGlassPalette
}

val DarkGlassPalette = GlassPalette(
    isDark = true,
    bgTop = Color(0xFF040712),
    bgBottom = Color(0xFF0B132B),
    cardFill = Color(0xB30F1733),
    cardHighlight = Color(0x26FFFFFF),
    borderStart = Color(0x6600E5FF),
    borderEnd = Color(0x557C3AED),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFF94A3B8),
    navBarFill = Color(0xE6080E23)
)

val LightGlassPalette = GlassPalette(
    isDark = false,
    bgTop = Color(0xFFF0F5FF),
    bgBottom = Color(0xFFE2ECFF),
    cardFill = Color(0xCCFFFFFF),
    cardHighlight = Color(0x4D2979FF),
    borderStart = Color(0x662979FF),
    borderEnd = Color(0x557C3AED),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    navBarFill = Color(0xEBFFFFFF)
)

private val DarkScheme = darkColorScheme(
    primary = TruthColors.ElectricBlue,
    secondary = TruthColors.VioletGlow,
    tertiary = TruthColors.CyanHighlight,
    background = TruthColors.MidnightBg,
    surface = Color(0xFF0E1630),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = Color(0xFFF1F5F9),
    onSurface = Color(0xFFF1F5F9)
)

private val LightScheme = lightColorScheme(
    primary = TruthColors.ElectricBlue,
    secondary = TruthColors.VioletGlow,
    tertiary = Color(0xFF0097A7),
    background = Color(0xFFF0F5FF),
    surface = Color(0xFFFFFFFF),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = Color(0xFF0F172A),
    onSurface = Color(0xFF0F172A)
)

private val TruthTypography = Typography(
    headlineLarge = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 21.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal, lineHeight = 19.sp),
    labelLarge = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.4.sp),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp)
)

@Composable
fun TruthScanTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkGlassPalette else LightGlassPalette
    CompositionLocalProvider(LocalGlassPalette provides palette) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkScheme else LightScheme,
            typography = TruthTypography,
            content = content
        )
    }
}
