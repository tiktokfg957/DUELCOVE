package com.duelcove.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Фирменная палитра DUELCOVE
val DcBg = Color(0xFF0B0C10)
val DcSurface = Color(0xFF14161C)
val DcSurfaceHigh = Color(0xFF1C1F27)
val DcSurfaceTop = Color(0xFF232733)
val DcStroke = Color(0xFF2B303C)
val DcRed = Color(0xFFFF3142)
val DcRedDeep = Color(0xFFB4122A)
val DcRedSoft = Color(0x26FF3142)
val DcText = Color(0xFFF3F5F9)
val DcTextDim = Color(0xFF98A1B3)
val DcTextMute = Color(0xFF6B7385)
val DcGreen = Color(0xFF35D07F)
val DcAmber = Color(0xFFFFB224)
val DcBlue = Color(0xFF5B93FF)

private val DcColors = darkColorScheme(
    primary = DcRed,
    onPrimary = Color.White,
    primaryContainer = DcRedDeep,
    onPrimaryContainer = Color.White,
    secondary = Color(0xFFB8C0D0),
    onSecondary = Color(0xFF101218),
    background = DcBg,
    onBackground = DcText,
    surface = DcSurface,
    onSurface = DcText,
    surfaceVariant = DcSurfaceHigh,
    onSurfaceVariant = DcTextDim,
    outline = DcStroke,
    outlineVariant = DcStroke,
    error = Color(0xFFFF5A5F),
    onError = Color.White
)

private val DcTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black,
        fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.3).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold,
        fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = (-0.2).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold,
        fontSize = 20.sp, lineHeight = 26.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold,
        fontSize = 18.sp, lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp, lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp, lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal,
        fontSize = 15.sp, lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal,
        fontSize = 14.sp, lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal,
        fontSize = 12.sp, lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold,
        fontSize = 14.sp, lineHeight = 18.sp, letterSpacing = 0.2.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.3.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold,
        fontSize = 10.sp, lineHeight = 14.sp, letterSpacing = 0.6.sp
    )
)

@Composable
fun DuelcoveTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // DUELCOVE всегда тёмный: фирменная киберспортивная эстетика.
    MaterialTheme(
        colorScheme = DcColors,
        typography = DcTypography,
        content = content
    )
}
