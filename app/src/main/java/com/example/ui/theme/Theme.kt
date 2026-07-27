package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF4ADE80),           // Emerald 400 (Vivid & readable on dark)
    onPrimary = Color(0xFF052E16),         // Ultra Dark Emerald Text on Primary
    primaryContainer = Color(0xFF14532D),  // Dark Green Container
    onPrimaryContainer = Color(0xFFF0FDF4),// Very light emerald text on primary container
    secondary = Color(0xFFD7CCC8),
    onSecondary = Color(0xFF1C1917),
    background = Color(0xFF0F172A),        // Slate 900
    surface = Color(0xFF1E293B),           // Slate 800 (Card Surface)
    onBackground = AgroDarkTextPrimary,    // Slate 50 (#F8FAFC)
    onSurface = AgroDarkTextPrimary,       // Slate 50 (#F8FAFC - High contrast on cards)
    onSurfaceVariant = AgroDarkTextSecondary,// Slate 200 (#E2E8F0 - Very readable light gray)
    outline = Color(0xFF334155)            // Slate 700 (Clean visible card borders)
)

private val LightColorScheme = lightColorScheme(
    primary = AgroGreen,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE8F2EE),
    onPrimaryContainer = AgroGreenDark,
    secondary = AgroEarth,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF3EFEA),
    onSecondaryContainer = AgroEarthDark,
    tertiary = AgroAccent,
    onTertiary = Color.White,
    background = AgroBgLight,
    surface = AgroSurfaceLight,
    onBackground = AgroTextPrimary,         // Slate 900 (#0F172A)
    onSurface = AgroTextPrimary,            // Slate 900 (#0F172A)
    onSurfaceVariant = AgroTextSecondary,   // Slate 700 (#334155 - Clear secondary text)
    outline = AgroCardBorder                // Slate 200 (#E2E8F0)
)

@Composable
fun AgroConseilTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

