package com.esnaflokantalari.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.esnaflokantalari.app.R

// Barlow: yol tabelası ve plaka yazılarından esinlenen açık lisanslı yazı ailesi
// (lisansı assets/licenses/ofl-1.1-barlow.txt). Üç genişliği üç ayrı iş görür.

/** Okunacak metinler ve düğmeler. */
private val Barlow = FontFamily(
    Font(R.font.barlow_medium, FontWeight.Medium),
    Font(R.font.barlow_semibold, FontWeight.SemiBold),
)

/** Başlıklar ve listedeki lokanta adları: uzun adlar da az satıra sığar. */
private val BarlowSemiCondensed = FontFamily(Font(R.font.barlow_semi_condensed_semibold, FontWeight.SemiBold))

/** Yalnızca tabelalar ve plakalar. */
private val BarlowCondensed = FontFamily(Font(R.font.barlow_condensed_bold, FontWeight.Bold))

/** Tabela yazısı; boyutu kullanıldığı yerde verilir. */
val SignLettering = TextStyle(fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, letterSpacing = 0.3.sp)

private fun title(size: Int, lineHeight: Int) =
    TextStyle(fontFamily = BarlowSemiCondensed, fontWeight = FontWeight.SemiBold, fontSize = size.sp, lineHeight = lineHeight.sp)

private fun text(size: Int, lineHeight: Int, weight: FontWeight = FontWeight.Medium) =
    TextStyle(fontFamily = Barlow, fontWeight = weight, fontSize = size.sp, lineHeight = lineHeight.sp)

val AppTypography = Typography(
    displayLarge = title(48, 54),
    displayMedium = title(40, 46),
    displaySmall = title(34, 40),
    headlineLarge = title(30, 36),
    headlineMedium = title(28, 34),
    headlineSmall = title(25, 30),
    titleLarge = title(22, 27),
    titleMedium = title(19, 23),
    titleSmall = title(17, 21),
    bodyLarge = text(17, 24),
    bodyMedium = text(15, 21),
    bodySmall = text(14, 19),
    labelLarge = text(17, 21, FontWeight.SemiBold),
    labelMedium = text(15, 19, FontWeight.SemiBold),
    labelSmall = text(14, 18, FontWeight.SemiBold),
)
