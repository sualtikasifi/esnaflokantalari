package com.esnaflokantalari.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.esnaflokantalari.app.model.FoodCategory
import com.esnaflokantalari.app.model.Restaurant

private val IllustrationCream = Color(0xFFF4E9DE)

/**
 * Lokantanın yemek türüne ait çizim. Bilerek fotoğraf gösterilmez: kullanıcı
 * gördüğü fotoğrafın o mekana ait olduğunu sanmamalı.
 *
 * Süs amaçlıdır, ekran okuyucu atlar; yemek türü yanında yazıyla da durur.
 */
@Composable
fun RestaurantVisual(restaurant: Restaurant, modifier: Modifier = Modifier) {
    val category = restaurant.categories.firstOrNull() ?: FoodCategory.Lokanta
    AsyncImage(
        model = "file:///android_asset/illustrations/${category.illustration}.png",
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier.background(IllustrationCream),
    )
}
