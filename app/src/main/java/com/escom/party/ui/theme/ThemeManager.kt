package com.escom.party.ui.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// DataStore para persistir preferencias de tema
private val Context.themeDataStore: DataStore<Preferences> by preferencesDataStore(name = "theme_preferences")

private val THEME_TYPE_KEY = stringPreferencesKey("theme_type")
private val DARK_MODE_KEY = stringPreferencesKey("dark_mode")

/**
 * Gestor centralizado de temas.
 * Maneja persistencia, detección automática de modo oscuro y cambios dinámicos.
 */
class ThemeManager(private val context: Context) {

    /**
     * Observa cambios en el tipo de tema seleccionado.
     */
    fun themeTypeFlow(): Flow<ThemeType> {
        return context.themeDataStore.data
            .map { preferences ->
                val themeName = preferences[THEME_TYPE_KEY] ?: ThemeType.GUINDA_IPN.name
                ThemeType.valueOf(themeName)
            }
    }

    /**
     * Observa cambios en el modo oscuro (true = oscuro, false = claro, null = automático).
     */
    fun darkModeFlow(): Flow<Boolean?> {
        return context.themeDataStore.data
            .map { preferences ->
                when (preferences[DARK_MODE_KEY]) {
                    "true" -> true
                    "false" -> false
                    else -> null  // Automático
                }
            }
    }

    /**
     * Guarda el tipo de tema seleccionado.
     */
    suspend fun setThemeType(theme: ThemeType) {
        context.themeDataStore.edit { preferences ->
            preferences[THEME_TYPE_KEY] = theme.name
        }
    }

    /**
     * Guarda la preferencia de modo oscuro.
     * true = forzar oscuro, false = forzar claro, null = automático
     */
    suspend fun setDarkMode(isDarkMode: Boolean?) {
        context.themeDataStore.edit { preferences ->
            when (isDarkMode) {
                true -> preferences[DARK_MODE_KEY] = "true"
                false -> preferences[DARK_MODE_KEY] = "false"
                null -> preferences.remove(DARK_MODE_KEY)
            }
        }
    }
}

/**
 * CompositionLocal para acceder al ThemeManager desde cualquier parte de la UI.
 */
val LocalThemeManager = compositionLocalOf<ThemeManager?> { null }

/**
 * Convierte una ColorPalette a MaterialTheme ColorScheme.
 */
private fun createMaterialColorScheme(palette: ColorPalette): androidx.compose.material3.ColorScheme {
    return if (palette is ColorPalette.GuindaLight || palette is ColorPalette.AzulLight) {
        lightColorScheme(
            primary = palette.primary,
            secondary = palette.secondary,
            tertiary = palette.accent,
            background = palette.background,
            surface = palette.surface,
            onPrimary = palette.textPrimary,
            onSecondary = palette.textPrimary,
            onTertiary = palette.textPrimary,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary
        )
    } else {
        darkColorScheme(
            primary = palette.primary,
            secondary = palette.secondary,
            tertiary = palette.accent,
            background = palette.background,
            surface = palette.surface,
            onPrimary = palette.textPrimary,
            onSecondary = palette.textPrimary,
            onTertiary = palette.textPrimary,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary
        )
    }
}

/**
 * Tema dinámico que se adapta a los cambios de tema y modo oscuro.
 *
 * Uso en MainActivity:
 * @Composable
 * fun MainScreen() {
 *     val themeManager = LocalThemeManager.current ?: return
 *     val themeType by themeManager.themeTypeFlow().collectAsState(ThemeType.GUINDA_IPN)
 *     val darkModeOverride by themeManager.darkModeFlow().collectAsState(null)
 *
 *     ESCOMPartyDynamicTheme(themeType, darkModeOverride) {
 *         // Contenido
 *     }
 * }
 */
@Composable
fun ESCOMPartyDynamicTheme(
    theme: ThemeType = ThemeType.GUINDA_IPN,
    darkModeOverride: Boolean? = null,
    content: @Composable () -> Unit
) {
    val isDarkMode = when (darkModeOverride) {
        true -> true
        false -> false
        null -> isSystemInDarkTheme()  // Adaptarse automáticamente
    }

    val palette = getColorPalette(theme, isDarkMode)
    val colorScheme = createMaterialColorScheme(palette)

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}

/**
 * Tema estatístico (para mantener compatibilidad).
 */
@Composable
fun ESCOMPartyTheme(content: @Composable () -> Unit) {
    ESCOMPartyDynamicTheme(
        theme = ThemeType.GUINDA_IPN,
        darkModeOverride = null,
        content = content
    )
}
