package com.notas.wlk.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.notas.wlk.data.NoteColor
import com.notas.wlk.data.ThemeMode

private val LightColors = lightColorScheme(
    primary = Color(0xFFB06000),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFEEFC3),
    onPrimaryContainer = Color(0xFF3E2700),
    secondary = Color(0xFF5F6368),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE8EAED),
    onSecondaryContainer = Color(0xFF202124),
    tertiary = Color(0xFF1A73E8),
    background = Color(0xFFFAFAFA),
    onBackground = Color(0xFF202124),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF202124),
    surfaceVariant = Color(0xFFF1F3F4),
    onSurfaceVariant = Color(0xFF5F6368),
    outline = Color(0xFFDADCE0),
    outlineVariant = Color(0xFFE0E0E0)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFDD663),
    onPrimary = Color(0xFF3C2500),
    primaryContainer = Color(0xFF41331C),
    onPrimaryContainer = Color(0xFFFEEFC3),
    secondary = Color(0xFFBDC1C6),
    onSecondary = Color(0xFF202124),
    secondaryContainer = Color(0xFF3C4043),
    onSecondaryContainer = Color(0xFFE8EAED),
    tertiary = Color(0xFF8AB4F8),
    background = Color(0xFF191A1D),
    onBackground = Color(0xFFE8EAED),
    surface = Color(0xFF202124),
    onSurface = Color(0xFFE8EAED),
    surfaceVariant = Color(0xFF2C2D31),
    onSurfaceVariant = Color(0xFF9AA0A6),
    outline = Color(0xFF5F6368),
    outlineVariant = Color(0xFF3C4043)
)

private val DarkCoral = Color(0xFF5C2B29)
private val DarkPeach = Color(0xFF5A3D28)
private val DarkSand = Color(0xFF534822)
private val DarkMint = Color(0xFF25443C)
private val DarkSage = Color(0xFF31492C)
private val DarkFog = Color(0xFF284255)
private val DarkStorm = Color(0xFF2B3E5E)
private val DarkDusk = Color(0xFF42275E)
private val DarkBlossom = Color(0xFF5B2245)
private val DarkClay = Color(0xFF442F19)
private val DarkChalk = Color(0xFF3C3F43)

private val LightCoral = Color(0xFFFAAFA8)
private val LightPeach = Color(0xFFF39F76)
private val LightSand = Color(0xFFFFF8B8)
private val LightMint = Color(0xFFB4DDD3)
private val LightSage = Color(0xFFE2F6D3)
private val LightFog = Color(0xFFD4E4ED)
private val LightStorm = Color(0xFFAECCDC)
private val LightDusk = Color(0xFFD3BFDB)
private val LightBlossom = Color(0xFFF6E2DD)
private val LightClay = Color(0xFFE9E3D4)
private val LightChalk = Color(0xFFEFEFF1)

@Composable
fun NoteColor.containerColor(isDark: Boolean): Color {
    return if (this == NoteColor.DEFAULT) {
        MaterialTheme.colorScheme.background
    } else if (isDark) {
        when (this) {
            NoteColor.DEFAULT -> MaterialTheme.colorScheme.background
            NoteColor.CORAL -> DarkCoral
            NoteColor.PEACH -> DarkPeach
            NoteColor.SAND -> DarkSand
            NoteColor.MINT -> DarkMint
            NoteColor.SAGE -> DarkSage
            NoteColor.FOG -> DarkFog
            NoteColor.STORM -> DarkStorm
            NoteColor.DUSK -> DarkDusk
            NoteColor.BLOSSOM -> DarkBlossom
            NoteColor.CLAY -> DarkClay
            NoteColor.CHALK -> DarkChalk
        }
    } else {
        when (this) {
            NoteColor.DEFAULT -> MaterialTheme.colorScheme.background
            NoteColor.CORAL -> LightCoral
            NoteColor.PEACH -> LightPeach
            NoteColor.SAND -> LightSand
            NoteColor.MINT -> LightMint
            NoteColor.SAGE -> LightSage
            NoteColor.FOG -> LightFog
            NoteColor.STORM -> LightStorm
            NoteColor.DUSK -> LightDusk
            NoteColor.BLOSSOM -> LightBlossom
            NoteColor.CLAY -> LightClay
            NoteColor.CHALK -> LightChalk
        }
    }
}

@Composable
fun NoteColor.borderColor(isDark: Boolean): Color {
    return if (this == NoteColor.DEFAULT) {
        MaterialTheme.colorScheme.outlineVariant
    } else {
        Color.Transparent
    }
}

@Composable
fun NotasTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val context = LocalContext.current

    // All three modes use Material You dynamic palette on Android 12+
    val colorScheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        if (isDark) DarkColors else LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
