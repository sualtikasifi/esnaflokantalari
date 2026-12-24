package com.esnaflokantalari.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.esnaflokantalari.app.model.FoodCategory
import com.esnaflokantalari.app.model.Restaurant
import com.esnaflokantalari.app.ui.PlaceState
import com.esnaflokantalari.app.ui.components.AppTopBar
import com.esnaflokantalari.app.ui.components.PlaceActions
import com.esnaflokantalari.app.ui.components.PlaceBar
import com.esnaflokantalari.app.ui.components.PlacePrompt
import com.esnaflokantalari.app.ui.components.RestaurantCard

private const val MAX_RESTAURANTS = 100

/**
 * Yakından uzağa lokantalar: hem "Yakınımda" sekmesi hem de ana sayfadan seçilen
 * yemek türü ("Çorba") bu ekranı kullanır.
 */
@Composable
fun NearbyScreen(
    title: String,
    /** null: bütün yemek türleri. */
    category: FoodCategory?,
    placeState: PlaceState,
    favoriteIds: Set<String>,
    placeActions: PlaceActions,
    onToggleFavorite: (Restaurant) -> Unit,
    onRestaurantClick: (String) -> Unit,
    onBack: (() -> Unit)? = null,
) {
    Scaffold(topBar = { AppTopBar(title, onBack) }) { padding ->
        if (placeState !is PlaceState.Known) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            ) {
                PlacePrompt(placeState, placeActions)
            }
            return@Scaffold
        }

        val surroundings = placeState.surroundings
        val restaurants = remember(surroundings, category) { surroundings.nearest(MAX_RESTAURANTS, category) }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { PlaceBar(placeState, placeActions) }
            items(restaurants, key = { it.id }) { restaurant ->
                RestaurantCard(
                    restaurant = restaurant,
                    isFavorite = restaurant.id in favoriteIds,
                    onClick = { onRestaurantClick(restaurant.id) },
                    onToggleFavorite = { onToggleFavorite(restaurant) },
                )
            }
        }
    }
}
