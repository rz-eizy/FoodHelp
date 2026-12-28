package com.foodhelp.app.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val LocalColoresUrgencia = staticCompositionLocalOf { ColoresUrgenciaClaro }

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF2E6B3F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFB0F1BA),
    onPrimaryContainer = Color(0xFF00210C),
    secondary = Color(0xFF4E6351),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD0E8D0),
    onSecondaryContainer = Color(0xFF0B1F10),
    background = Color(0xFFF8FAF4),
    onBackground = Color(0xFF191D18),
    surface = Color(0xFFF8FAF4),
    onSurface = Color(0xFF191D18),
    surfaceVariant = Color(0xFFDCE5DA),
    onSurfaceVariant = Color(0xFF40493F),
    surfaceContainer = Color(0xFFECEFE8),
    surfaceContainerLow = Color(0xFFF2F5EF),
    surfaceContainerHigh = Color(0xFFE6E9E2),
    surfaceContainerHighest = Color(0xFFE0E4DC),
    outline = Color(0xFF707A6E),
    outlineVariant = Color(0xFFC0C9BC),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF95D5A0),
    onPrimary = Color(0xFF00391A),
    primaryContainer = Color(0xFF13522A),
    onPrimaryContainer = Color(0xFFB0F1BA),
    secondary = Color(0xFFB4CCB5),
    onSecondary = Color(0xFF203523),
    secondaryContainer = Color(0xFF374B39),
    onSecondaryContainer = Color(0xFFD0E8D0),
    background = Color(0xFF101510),
    onBackground = Color(0xFFE0E4DC),
    surface = Color(0xFF101510),
    onSurface = Color(0xFFE0E4DC),
    surfaceVariant = Color(0xFF40493F),
    onSurfaceVariant = Color(0xFFC0C9BC),
    surfaceContainer = Color(0xFF1C211C),
    surfaceContainerLow = Color(0xFF151A15),
    surfaceContainerHigh = Color(0xFF262B26),
    surfaceContainerHighest = Color(0xFF313631),
    outline = Color(0xFF8A9386),
    outlineVariant = Color(0xFF40493F),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

@Composable
fun FoodHelpTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val coloresUrgencia = if (darkTheme) ColoresUrgenciaOscuro else ColoresUrgenciaClaro

    CompositionLocalProvider(LocalColoresUrgencia provides coloresUrgencia) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
