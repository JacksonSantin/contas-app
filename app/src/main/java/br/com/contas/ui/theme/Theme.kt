package br.com.contas.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Verde = Color(0xFF1B5E4B)
val VerdeClaro = Color(0xFF4CD9A8)
val Vermelho = Color(0xFFD32F2F)
val Laranja = Color(0xFFF9A825)

private val Light = lightColorScheme(
    primary = Verde,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFBFF1DE),
    onPrimaryContainer = Color(0xFF00201A),
    secondary = Color(0xFF4A635B),
    secondaryContainer = Color(0xFFCDE9DD),
    tertiary = Color(0xFF9A4A1B),
    tertiaryContainer = Color(0xFFFFDBCB),
    error = Vermelho,
    background = Color(0xFFF6FAF8),
    surface = Color(0xFFF6FAF8),
    surfaceVariant = Color(0xFFDCE5E0),
    onSurfaceVariant = Color(0xFF3F4945),
    outline = Color(0xFF6F7975),
)

private val Dark = darkColorScheme(
    primary = VerdeClaro,
    onPrimary = Color(0xFF00382C),
    primaryContainer = Color(0xFF005141),
    onPrimaryContainer = Color(0xFFBFF1DE),
    secondary = Color(0xFFB1CCC1),
    secondaryContainer = Color(0xFF334B43),
    tertiary = Color(0xFFFFB68F),
    tertiaryContainer = Color(0xFF7B3307),
    error = Color(0xFFFFB4AB),
    background = Color(0xFF0F1A16),
    surface = Color(0xFF0F1A16),
    surfaceVariant = Color(0xFF3F4945),
    onSurfaceVariant = Color(0xFFBFC9C4),
    outline = Color(0xFF89938E),
)

@Composable
fun ContasTheme(escuro: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (escuro) Dark else Light, content = content)
}
