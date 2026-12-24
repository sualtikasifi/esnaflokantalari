package com.esnaflokantalari.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Yazıların, dolu düğmelerin ve sarı tabelanın mürekkebi. */
private val Ink = Color(0xFF14202B)

/**
 * Emaye tabela renkleri. Yazı zeminde en az 4,5:1 karşıtlık verir; koyu temada da
 * değişmez, çünkü tabelanın kendisi sokakta da akşam renk değiştirmez.
 */
enum class SignColor(val background: Color, val content: Color) {
    Red(Color(0xFFC0272D), Color.White),
    Green(Color(0xFF1C6A49), Color.White),
    Yellow(Color(0xFFF2B32B), Ink),

    /** Balık ve bütün yer adları. */
    Blue(Color(0xFF17508C), Color.White),
}

// Renk şemasındaki görevler:
//   primary    dolu düğme, yazı alanı çerçevesi (mürekkep)
//   secondary  dokunulabilir yazı ve simge (mavi)
//   tertiary   seçili sekme ve favori kalbi (kırmızı)
//   background sayfa, surface liste ve kartlar
private val LightColors = lightColorScheme(
    primary = Ink,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE4E9),
    onPrimaryContainer = Ink,
    secondary = Color(0xFF17508C),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCE7F2),
    onSecondaryContainer = Color(0xFF103D6C),
    tertiary = Color(0xFFC0272D),
    onTertiary = Color.White,
    background = Color(0xFFEEF2F3),
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFE2E8EB),
    onSurfaceVariant = Color(0xFF4A5965),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFE8EDEF),
    surfaceContainerHighest = Color(0xFFE2E8EB),
    outline = Color(0xFF72818C),
    outlineVariant = Color(0xFFD3DCE1),
    error = Color(0xFFB3261E),
    onError = Color.White,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFECF1F4),
    onPrimary = Ink,
    primaryContainer = Color(0xFF2C3B46),
    onPrimaryContainer = Color(0xFFECF1F4),
    secondary = Color(0xFF9CC8F7),
    onSecondary = Color(0xFF0B2E52),
    secondaryContainer = Color(0xFF1F3B57),
    onSecondaryContainer = Color(0xFFD5E8FC),
    tertiary = Color(0xFFFF9A93),
    onTertiary = Color(0xFF5B0A0E),
    background = Color(0xFF0F171D),
    onBackground = Color(0xFFECF1F4),
    surface = Color(0xFF18232B),
    onSurface = Color(0xFFECF1F4),
    surfaceVariant = Color(0xFF22303A),
    onSurfaceVariant = Color(0xFFA9B7C1),
    surfaceContainerLowest = Color(0xFF0F171D),
    surfaceContainerLow = Color(0xFF18232B),
    surfaceContainer = Color(0xFF18232B),
    surfaceContainerHigh = Color(0xFF22303A),
    surfaceContainerHighest = Color(0xFF2C3B46),
    outline = Color(0xFF7F8F9B),
    outlineVariant = Color(0xFF2C3A44),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(18.dp),
)

@Composable
fun EsnafLokantalariTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
