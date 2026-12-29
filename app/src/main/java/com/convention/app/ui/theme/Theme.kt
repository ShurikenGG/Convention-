package com.convention.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ConventionColorScheme = darkColorScheme(
    primary = Color.White,
    onPrimary = ConvBlack,
    primaryContainer = ConvSurfaceRaised,
    onPrimaryContainer = ConvOnSurface,
    secondary = ConvBlue,
    onSecondary = Color.White,
    tertiary = ConvGreen,
    onTertiary = ConvBlack,
    background = ConvBlack,
    onBackground = ConvOnSurface,
    surface = ConvSurface,
    onSurface = ConvOnSurface,
    surfaceVariant = ConvSurfaceRaised,
    onSurfaceVariant = ConvMuted,
    surfaceContainer = ConvSurfaceCard,
    surfaceContainerHigh = ConvSurfaceRaised,
    surfaceContainerHighest = ConvSurfaceRaised,
    outline = ConvStroke,
    outlineVariant = ConvStrokeSoft,
    error = ConvRed,
    onError = Color.White
)

// Deliberately sharp corners (2–6dp) — the editorial Launcher look, not bubbly Material.
private val ConventionShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(4.dp),
    large = RoundedCornerShape(6.dp),
    extraLarge = RoundedCornerShape(6.dp)
)

private val ConventionTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 32.sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 19.sp
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.SemiBold, fontSize = 10.sp, lineHeight = 13.sp, letterSpacing = 1.2.sp
    )
)

@Composable
fun ConventionTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ConventionColorScheme,
        typography = ConventionTypography,
        shapes = ConventionShapes,
        content = content
    )
}
