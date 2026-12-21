package com.hammu605.englishtutor.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val BgDark = Color(0xFF0D111C)
val SurfaceDark = Color(0xFF111726)
val CardDark = Color(0xFF161E2E)
val CardElevated = Color(0xFF202A40)
val BorderSubtle = Color(0xFF283450)

val PurplePrimary = Color(0xFF9F7AEA)
val PurpleDim = Color(0xFF2B224C)
val MintAccent = Color(0xFF2EE6B6)
val MintDim = Color(0xFF113530)
val AmberAccent = Color(0xFFFBBF24)
val AmberDim = Color(0xFF3F3116)
val CoralAccent = Color(0xFFFB7185)
val CoralDim = Color(0xFF432028)
val SkyAccent = Color(0xFF60A5FA)

val TextPrimary = Color(0xFFF4F4F7)
val TextSecondary = Color(0xFF9CA3AF)
val TextMuted = Color(0xFF6B7280)

private val EnglishTutorColorScheme = darkColorScheme(
    primary = PurplePrimary,
    onPrimary = Color(0xFF1A1033),
    primaryContainer = PurpleDim,
    onPrimaryContainer = PurplePrimary,
    secondary = MintAccent,
    onSecondary = Color(0xFF0A281E),
    secondaryContainer = MintDim,
    onSecondaryContainer = MintAccent,
    tertiary = AmberAccent,
    onTertiary = Color(0xFF2C1E05),
    background = BgDark,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = CardDark,
    onSurfaceVariant = TextSecondary,
    error = CoralAccent,
    onError = Color(0xFF310B12),
    outline = BorderSubtle
)

private val AppTypography = Typography(
    headlineLarge = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold, color = TextPrimary),
    headlineMedium = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TextPrimary),
    titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary),
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal, color = TextPrimary, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, color = TextSecondary, lineHeight = 20.sp),
    labelLarge = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary),
    labelMedium = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, color = TextSecondary)
)

@Composable
fun EnglishTutorTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EnglishTutorColorScheme,
        typography = AppTypography,
        content = content
    )
}
