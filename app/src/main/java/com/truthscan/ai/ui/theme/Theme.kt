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
    // True AMOLED monochrome core
    val PureBlack = Color(0xFF000000)
    val CardCharcoal = Color(0xFF141416)
    val ElevatedCharcoal = Color(0xFF1C1C1F)
    val IconContainerDark = Color(0xFF242428)
    val SubtleHairlineDark = Color(0xFF27272B)

    // Refined semantic tones (used sparingly on verdicts, charts, and indicators)
    val ElectricBlue = Color(0xFFFFFFFF)     // Crisp primary highlight on OLED
    val VioletGlow = Color(0xFFA78BFA)       // Soft editorial violet for fact-checks
    val CyanHighlight = Color(0xFFA1A1AA)    // Clean cool silver-gray for subtle labels
    val MintAccent = Color(0xFF30D158)       // Real-world iOS/editorial emerald green
    val AmberWarn = Color(0xFFFFD60A)        // Editorial amber
    val OrangePartial = Color(0xFFFF9F0A)    // Editorial orange
    val CrimsonFalse = Color(0xFFFF453A)     // Editorial crimson red
    val SlateNeutral = Color(0xFF8E8E93)     // Neutral iOS gray
    val DevelopingBlue = Color(0xFF64D2FF)   // Clean sky blue for developing stories

    fun forVerdict(verdict: Verdict): Color = when (verdict) {
        Verdict.VERIFIED -> MintAccent
        Verdict.MOSTLY_TRUE -> Color(0xFF34C759)
        Verdict.MISLEADING -> AmberWarn
        Verdict.PARTLY_FALSE -> OrangePartial
        Verdict.FALSE -> CrimsonFalse
        Verdict.UNVERIFIED -> SlateNeutral
        Verdict.DEVELOPING -> DevelopingBlue
    }
}

data class GlassPalette(
    val isDark: Boolean,
    val bgTop: Color,
    val bgBottom: Color,
    val cardFill: Color,
    val elevatedFill: Color,
    val iconBadgeFill: Color,
    val borderStart: Color,
    val borderEnd: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val ctaBackground: Color,
    val ctaContent: Color,
    val navBarFill: Color,
    val navPillFill: Color
)

val LocalGlassPalette = staticCompositionLocalOf {
    DarkGlassPalette
}

val DarkGlassPalette = GlassPalette(
    isDark = true,
    bgTop = Color(0xFF000000),
    bgBottom = Color(0xFF000000),
    cardFill = Color(0xFF141416),
    elevatedFill = Color(0xFF1C1C1F),
    iconBadgeFill = Color(0xFF232327),
    borderStart = Color(0x26FFFFFF),
    borderEnd = Color(0x0DFFFFFF),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFF8E8E93),
    ctaBackground = Color(0xFFFFFFFF),
    ctaContent = Color(0xFF000000),
    navBarFill = Color(0xDE161619),
    navPillFill = Color(0x2BFFFFFF)
)

val LightGlassPalette = GlassPalette(
    isDark = false,
    bgTop = Color(0xFFF5F5F7),
    bgBottom = Color(0xFFF5F5F7),
    cardFill = Color(0xFFFFFFFF),
    elevatedFill = Color(0xFFF0F0F5),
    iconBadgeFill = Color(0xFFECECF1),
    borderStart = Color(0x1F000000),
    borderEnd = Color(0x0D000000),
    textPrimary = Color(0xFF111113),
    textSecondary = Color(0xFF636366),
    ctaBackground = Color(0xFF111113),
    ctaContent = Color(0xFFFFFFFF),
    navBarFill = Color(0xE8FFFFFF),
    navPillFill = Color(0x14000000)
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFFFFFFFF),
    onPrimary = Color(0xFF000000),
    secondary = Color(0xFFD4D4D8),
    onSecondary = Color(0xFF000000),
    tertiary = Color(0xFF8E8E93),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF141416),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF1C1C1F),
    onSurfaceVariant = Color(0xFF8E8E93),
    outline = Color(0xFF2C2C30),
    outlineVariant = Color(0xFF1F1F23)
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF111113),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF48484A),
    onSecondary = Color(0xFFFFFFFF),
    tertiary = Color(0xFF636366),
    background = Color(0xFFF5F5F7),
    onBackground = Color(0xFF111113),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111113),
    surfaceVariant = Color(0xFFEBEBF0),
    onSurfaceVariant = Color(0xFF636366),
    outline = Color(0xFFD1D1D6),
    outlineVariant = Color(0xFFE5E5EA)
)

private val TruthTypography = Typography(
    headlineLarge = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.6).sp),
    headlineMedium = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal, lineHeight = 19.sp),
    labelLarge = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.2.sp),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.3.sp)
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
