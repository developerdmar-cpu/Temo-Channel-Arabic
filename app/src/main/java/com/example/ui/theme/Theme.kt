package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.AccentPalette

private fun buildDarkColorScheme(accent: AccentPalette) = darkColorScheme(
    primary = Color(accent.darkHex),
    onPrimary = Color(0xFF041414),
    primaryContainer = Color(accent.darkHex).copy(alpha = 0.22f),
    onPrimaryContainer = Color(0xFFEDF7F6),
    secondary = BrassGoldDark,
    onSecondary = Color(0xFF2B1C00),
    secondaryContainer = BrassContainerDark,
    onSecondaryContainer = Color(0xFFFFDEA0),
    tertiary = SlateAccentDark,
    onTertiary = Color(0xFF062530),
    background = Color(0xFF080E0E),
    onBackground = DarkOnBackground,
    surface = Color(0xD910191A),
    onSurface = DarkOnBackground,
    surfaceVariant = Color(0xCC192526),
    onSurfaceVariant = Color(0xFFB3C3BF),
    outline = Color(0x38FFFFFF),
    outlineVariant = Color(0x28FFFFFF),
    error = SignalErrorDark,
    onError = Color(0xFF3E0A05),
)

private fun buildLightColorScheme(accent: AccentPalette) = lightColorScheme(
    primary = Color(accent.lightHex),
    onPrimary = Color.White,
    primaryContainer = Color(accent.lightHex).copy(alpha = 0.16f),
    onPrimaryContainer = Color(0xFF0F1F1D),
    secondary = BrassGold,
    onSecondary = Color.White,
    secondaryContainer = BrassContainerLight,
    onSecondaryContainer = Color(0xFF473004),
    tertiary = SlateAccent,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = Color(0xDDFBFBF9),
    onSurface = LightOnBackground,
    surfaceVariant = Color(0xCCF0EFEA),
    onSurfaceVariant = Color(0xFF4A5350),
    outline = Color(0x2915221E),
    outlineVariant = Color(0x1F15221E),
    error = SignalError,
    onError = Color.White,
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SamsungN5300Theme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accentPalette: AccentPalette = AccentPalette.EMERALD,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) {
        buildDarkColorScheme(accentPalette)
    } else {
        buildLightColorScheme(accentPalette)
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
