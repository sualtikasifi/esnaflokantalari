package com.esnaflokantalari.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.esnaflokantalari.app.model.FoodCategory

private const val COLUMNS = 3
private const val LABEL_SIZE = 19
private val GAP = 8.dp

// Yan yana dizilişte yazıdan arta kalan yer: kenar payları, çizim ve aradaki boşluk.
private val GLYPH = 28.dp
private val GLYPH_GAP = 6.dp
private val START = 9.dp
private val END = 8.dp

private val labels = FoodCategory.entries.map { it.shortLabel }

/** Dokuz yemek türü, her biri kendi renginde küçük bir tabela. */
@Composable
fun CategorySigns(onClick: (FoodCategory) -> Unit) {
    // Yazı büyükse ya da ekran darsa çizim yazının yanına sığmaz, üstüne geçer.
    val stacked = isLargeText() || LocalConfiguration.current.screenWidthDp < 350

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val labelWidth = (maxWidth - GAP * (COLUMNS - 1)) / COLUMNS - START - GLYPH - GLYPH_GAP - END
        // Dokuz ad da aynı boyda yazılır. Büyük yazı isteyende ise her ad sığdığı kadar büyür.
        val labelSize = if (stacked) LABEL_SIZE else signTextSize(labels, labelWidth, LABEL_SIZE, maxLines = 2)

        Column(verticalArrangement = Arrangement.spacedBy(GAP)) {
            FoodCategory.entries.chunked(COLUMNS).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(GAP)) {
                    row.forEach { CategorySign(it, stacked, labelSize, onClick = { onClick(it) }, Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun CategorySign(
    category: FoodCategory,
    stacked: Boolean,
    labelSize: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = category.signColor
    val frame = modifier
        .sign(color, corner = 13.dp, rim = 3.5.dp, line = 1.25.dp)
        .clickable(role = Role.Button, onClick = onClick)

    // Kimi ad iki satıra bölünür, kimi küçülür; bütün tabelalar yine de aynı boyda olsun.
    val labelHeight = signTextHeight(labelSize, lines = if (stacked) 1 else 2)

    if (stacked) {
        Column(
            modifier = frame.heightIn(min = labelHeight + 65.dp).padding(horizontal = 9.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            FoodGlyph(category, color.content, 38.dp)
            SignText(category.shortLabel, color.content, maxSize = labelSize, maxLines = 1, textAlign = TextAlign.Center)
        }
    } else {
        Row(
            modifier = frame
                .heightIn(min = maxOf(56.dp, labelHeight + 14.dp))
                .padding(start = START, end = END, top = 7.dp, bottom = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(GLYPH_GAP),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FoodGlyph(category, color.content, GLYPH)
            SignText(category.shortLabel, color.content, maxSize = labelSize, maxLines = 2, Modifier.weight(1f))
        }
    }
}
