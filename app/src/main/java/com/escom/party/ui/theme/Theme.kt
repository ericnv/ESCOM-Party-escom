package com.escom.party.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

/**
 * Esquema de colores oscuro personalizado para ESCOM Party.
 */
private val DarkColorScheme = darkColorScheme(
    primary = ESCOMColors.Primary,
    secondary = ESCOMColors.Secondary,
    tertiary = ESCOMColors.Accent,
    background = ESCOMColors.BackgroundDark,
    surface = ESCOMColors.SurfaceDark,
    onPrimary = ESCOMColors.TextPrimary,
    onSecondary = ESCOMColors.TextPrimary,
    onTertiary = ESCOMColors.TextPrimary,
    onBackground = ESCOMColors.TextPrimary,
    onSurface = ESCOMColors.TextPrimary
)

/**
 * Tema personalizado de ESCOM Party.
 * Aplica colores y tipografía específicos para la aplicación.
 */
@Composable
fun ESCOMPartyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        content = content
    )
}
