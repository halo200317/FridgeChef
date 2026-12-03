package com.fridgechef.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val WarmColorScheme = lightColorScheme(
    primary = Color(0xFFD84315),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDBD0),
    onPrimaryContainer = Color(0xFF3E0B00),
    secondary = Color(0xFF6B5B53),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF5DFD6),
    onSecondaryContainer = Color(0xFF241913),
    tertiary = Color(0xFF2E7D32),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC8E6C9),
    onTertiaryContainer = Color(0xFF0B2E0D),
    background = Color(0xFFFFFBF8),
    onBackground = Color(0xFF201A18),
    surface = Color(0xFFFFFBF8),
    onSurface = Color(0xFF201A18),
    surfaceVariant = Color(0xFFF4E6E0),
    onSurfaceVariant = Color(0xFF52443E),
    outline = Color(0xFF85746C)
)

@Composable
fun FridgeChefTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = WarmColorScheme,
        typography = Typography(),
        content = content
    )
}
