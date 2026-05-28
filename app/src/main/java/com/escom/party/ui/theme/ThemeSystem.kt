package com.escom.party.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Enumeración de temas disponibles.
 */
enum class ThemeType {
    GUINDA_IPN,  // Color primario #6A0F2A (Guinda del IPN)
    AZUL_ESCOM   // Color primario #003DA5 (Azul de ESCOM)
}

/**
 * Definición de paleta de colores para cada tema.
 * Cada tema tiene variantes claro (Light) y oscuro (Dark).
 */
sealed class ColorPalette {
    abstract val primary: Color
    abstract val secondary: Color
    abstract val accent: Color
    abstract val background: Color
    abstract val surface: Color
    abstract val textPrimary: Color
    abstract val textSecondary: Color
    abstract val textError: Color

    // Colores de botones para Compilador Dice
    abstract val buttonRed: Color
    abstract val buttonGreen: Color
    abstract val buttonBlue: Color
    abstract val buttonYellow: Color

    // Tema Guinda (IPN) - Oscuro
    object GuindaDark : ColorPalette() {
        override val primary = Color(0xFF6A0F2A)       // Guinda IPN
        override val secondary = Color(0xFF00D4AA)     // Cyan
        override val accent = Color(0xFFFFD60A)        // Amarillo
        override val background = Color(0xFF0D0D1A)    // Negro profundo
        override val surface = Color(0xFF1A1A2E)       // Gris oscuro
        override val textPrimary = Color.White
        override val textSecondary = Color(0xFFB0B0B0)
        override val textError = Color(0xFFFF6B6B)

        override val buttonRed = Color(0xFFE63946)
        override val buttonGreen = Color(0xFF00C48C)
        override val buttonBlue = Color(0xFF5B8DEF)
        override val buttonYellow = Color(0xFFFFD60A)
    }

    // Tema Guinda (IPN) - Claro
    object GuindaLight : ColorPalette() {
        override val primary = Color(0xFF6A0F2A)       // Guinda IPN
        override val secondary = Color(0xFF00A883)     // Cyan más oscuro
        override val accent = Color(0xFFFFC800)        // Amarillo más oscuro
        override val background = Color(0xFFFAFAFA)    // Blanco casi puro
        override val surface = Color(0xFFF0F0F0)       // Gris claro
        override val textPrimary = Color(0xFF1A1A1A)   // Negro casi puro
        override val textSecondary = Color(0xFF666666)
        override val textError = Color(0xFFD32F2F)

        override val buttonRed = Color(0xFFB71C1C)
        override val buttonGreen = Color(0xFF00796B)
        override val buttonBlue = Color(0xFF1565C0)
        override val buttonYellow = Color(0xFFFBC02D)
    }

    // Tema Azul (ESCOM) - Oscuro
    object AzulDark : ColorPalette() {
        override val primary = Color(0xFF003DA5)       // Azul ESCOM
        override val secondary = Color(0xFF00D4AA)     // Cyan
        override val accent = Color(0xFFFFD60A)        // Amarillo
        override val background = Color(0xFF0D0D1A)    // Negro profundo
        override val surface = Color(0xFF1A1A2E)       // Gris oscuro
        override val textPrimary = Color.White
        override val textSecondary = Color(0xFFB0B0B0)
        override val textError = Color(0xFFFF6B6B)

        override val buttonRed = Color(0xFFE63946)
        override val buttonGreen = Color(0xFF00C48C)
        override val buttonBlue = Color(0xFF5B8DEF)
        override val buttonYellow = Color(0xFFFFD60A)
    }

    // Tema Azul (ESCOM) - Claro
    object AzulLight : ColorPalette() {
        override val primary = Color(0xFF003DA5)       // Azul ESCOM
        override val secondary = Color(0xFF00A883)     // Cyan más oscuro
        override val accent = Color(0xFFFFC800)        // Amarillo más oscuro
        override val background = Color(0xFFFAFAFA)    // Blanco casi puro
        override val surface = Color(0xFFF0F0F0)       // Gris claro
        override val textPrimary = Color(0xFF1A1A1A)   // Negro casi puro
        override val textSecondary = Color(0xFF666666)
        override val textError = Color(0xFFD32F2F)

        override val buttonRed = Color(0xFFB71C1C)
        override val buttonGreen = Color(0xFF00796B)
        override val buttonBlue = Color(0xFF1565C0)
        override val buttonYellow = Color(0xFFFBC02D)
    }
}

/**
 * Obtiene la paleta de colores según el tema y modo (claro/oscuro).
 */
fun getColorPalette(theme: ThemeType, isDarkMode: Boolean): ColorPalette {
    return when (theme) {
        ThemeType.GUINDA_IPN -> if (isDarkMode) ColorPalette.GuindaDark else ColorPalette.GuindaLight
        ThemeType.AZUL_ESCOM -> if (isDarkMode) ColorPalette.AzulDark else ColorPalette.AzulLight
    }
}

/**
 * Paleta de colores actual (observable por la app).
 * Se actualiza cuando cambia el tema.
 */
object ESCOMColors : ColorPalette by ColorPalette.GuindaDark {
    // Inicialmente usa Guinda Dark
    // Se actualiza mediante updateColorPalette()
}

/**
 * Actualiza la paleta global de colores.
 * Llamar cuando cambia el tema.
 */
fun updateColorPalette(palette: ColorPalette) {
    // Copiar valores de la nueva paleta
    // Nota: Esto es una simplificación. En la práctica, usarías
    // un CompositionLocal o StateFlow para cambiar dinámicamente.
}
