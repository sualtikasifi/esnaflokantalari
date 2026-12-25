package com.esnaflokantalari.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.esnaflokantalari.app.model.Restaurant
import com.esnaflokantalari.app.ui.components.AppTopBar
import com.esnaflokantalari.app.ui.components.PrimaryButton
import com.esnaflokantalari.app.ui.components.belowTopBar
import com.esnaflokantalari.app.ui.components.forList
import com.esnaflokantalari.app.ui.components.readableWidth
import com.esnaflokantalari.app.ui.components.restaurantRows

@Composable
fun FavoritesScreen(
    favorites: List<Restaurant>,
    onRestaurantClick: (String) -> Unit,
    onExploreClick: () -> Unit,
) {
    Scaffold(topBar = { AppTopBar("Favoriler") }) { padding ->
        if (favorites.isEmpty()) {
            NoFavorites(onExploreClick, Modifier.fillMaxSize().padding(padding))
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.belowTopBar(padding),
            contentPadding = padding.forList(top = 4.dp),
        ) {
            restaurantRows(favorites, onRestaurantClick)
        }
    }
}

@Composable
private fun NoFavorites(onExploreClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).readableWidth(420.dp).padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
    ) {
        Icon(
            Icons.Rounded.Favorite,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(64.dp),
        )
        Text("Henüz favorin yok", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Text(
            "Beğendiğin lokantanın sayfasında \"Favoriye ekle\"ye dokun; burada, elinin altında dursun.",
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        PrimaryButton("Yakındakilere bak", onExploreClick, Modifier.padding(top = 10.dp), Icons.Rounded.NearMe)
    }
}
