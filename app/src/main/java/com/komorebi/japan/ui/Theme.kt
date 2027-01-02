package com.komorebi.japan.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * KOMOREBI 1.2.0 reference palette (see docs/REFERENCE_SPEC.md):
 * soft warm-grey ground, white floating cards, vibrant orange-vermilion hero,
 * peach pill tags, black pill CTAs, bold sans type everywhere.
 * The reference is a light design; the theme is always light so every screen
 * reads like the reference. `dark` is accepted for API compatibility with the
 * stored preference but intentionally not applied.
 */
object K {
    val Ink = Color(0xFF161616)
    val Bg = Color(0xFFF4F4F2)
    val Card = Color.White
    val Grey = Color(0xFF8A8A86)
    val GreySoft = Color(0xFFEFEFEC)
    val Orange = Color(0xFFFF5A1F)
    val Vermilion = Color(0xFFE83E12)
    val Peach = Color(0xFFF9C29B)
    val PeachSoft = Color(0xFFFDE8D7)
    val RoseSoft = Color(0xFFF3D5D5)
    val Ivory = Bg
    val Matcha = Color(0xFFB84A2B)
    val Sakura = RoseSoft
    val Stone = Grey
    val Forest = Ink
    val Gold = Color(0xFFF59A5C)
    // 1.8 alignment tokens: one gutter / radius / rhythm on every screen.
    val Gutter = 20.dp
    val CardRadius = 28.dp
    val HeroRadius = 36.dp
    val RowGap = 14.dp
    val SectionGap = 28.dp
    val TouchMin = 48.dp
    // 1.8.1 polish tokens
    val BorderWarm = Color(0xFFF3E9DC)
    val InkSoft = Color(0xFF2E2018)
    val OrangeSoft = Color(0xFFFFE3D3)
}

@Composable
fun KomorebiTheme(dark: Boolean = false, content: @Composable () -> Unit) {
    val scheme = lightColorScheme(
        primary = K.Orange, onPrimary = Color.White,
        background = K.Bg, onBackground = K.Ink,
        surface = Color.White, onSurface = K.Ink,
        surfaceVariant = K.GreySoft, onSurfaceVariant = K.Grey,
        secondary = K.Peach, onSecondary = K.Ink,
        tertiary = K.Vermilion, onTertiary = Color.White,
        outline = Color.Transparent, outlineVariant = Color.Transparent
    )
    val sans = FontFamily.SansSerif
    val type = Typography(
        displayLarge = TextStyle(fontFamily = sans, fontWeight = FontWeight.ExtraBold, fontSize = 38.sp, lineHeight = 42.sp, letterSpacing = (-0.8).sp),
        displayMedium = TextStyle(fontFamily = sans, fontWeight = FontWeight.ExtraBold, fontSize = 32.sp, lineHeight = 36.sp, letterSpacing = (-0.6).sp),
        headlineLarge = TextStyle(fontFamily = sans, fontWeight = FontWeight.ExtraBold, fontSize = 28.sp, lineHeight = 33.sp, letterSpacing = (-0.5).sp),
        headlineMedium = TextStyle(fontFamily = sans, fontWeight = FontWeight.ExtraBold, fontSize = 23.sp, lineHeight = 28.sp, letterSpacing = (-0.4).sp),
        headlineSmall = TextStyle(fontFamily = sans, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, lineHeight = 25.sp),
        titleLarge = TextStyle(fontFamily = sans, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 23.sp, letterSpacing = (-0.3).sp),
        titleMedium = TextStyle(fontFamily = sans, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 21.sp),
        titleSmall = TextStyle(fontFamily = sans, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 19.sp),
        bodyLarge = TextStyle(fontFamily = sans, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 23.sp),
        bodyMedium = TextStyle(fontFamily = sans, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = TextStyle(fontFamily = sans, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 17.sp),
        labelLarge = TextStyle(fontFamily = sans, fontWeight = FontWeight.Bold, fontSize = 14.sp),
        labelMedium = TextStyle(fontFamily = sans, fontWeight = FontWeight.Bold, fontSize = 12.sp),
        labelSmall = TextStyle(fontFamily = sans, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.4.sp)
    )
    MaterialTheme(
        colorScheme = scheme, typography = type,
        shapes = Shapes(
            extraSmall = RoundedCornerShape(14.dp),
            small = RoundedCornerShape(20.dp),
            medium = RoundedCornerShape(28.dp),
            large = RoundedCornerShape(28.dp),
            extraLarge = RoundedCornerShape(32.dp)
        ),
        content = content
    )
}
