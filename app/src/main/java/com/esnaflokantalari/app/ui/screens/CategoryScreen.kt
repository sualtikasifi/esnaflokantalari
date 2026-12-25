package com.esnaflokantalari.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.esnaflokantalari.app.model.FoodCategory
import com.esnaflokantalari.app.model.Place
import com.esnaflokantalari.app.ui.PlaceState
import com.esnaflokantalari.app.ui.components.AppTopBar
import com.esnaflokantalari.app.ui.components.FoodGlyph
import com.esnaflokantalari.app.ui.components.PlaceActions
import com.esnaflokantalari.app.ui.components.PlaceProblem
import com.esnaflokantalari.app.ui.components.PlacePrompt
import com.esnaflokantalari.app.ui.components.ScreenMargin
import com.esnaflokantalari.app.ui.components.SignTitle
import com.esnaflokantalari.app.ui.components.belowTopBar
import com.esnaflokantalari.app.ui.components.forList
import com.esnaflokantalari.app.ui.components.readableWidth
import com.esnaflokantalari.app.ui.components.restaurantRows
import com.esnaflokantalari.app.ui.components.sign
import com.esnaflokantalari.app.ui.components.signColor

private const val MAX_RESTAURANTS = 100

/** Tek yemek türü, yakından uzağa. */
@Composable
fun CategoryScreen(
    category: FoodCategory,
    placeState: PlaceState,
    placeActions: PlaceActions,
    onRestaurantClick: (String) -> Unit,
    onBack: () -> Unit,
) {
    val known = placeState as? PlaceState.Known
    val restaurants = remember(known?.surroundings, category) {
        known?.surroundings?.nearest(MAX_RESTAURANTS, category).orEmpty()
    }
    val listState = rememberLazyListState()
    val signGone by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 } }

    Scaffold(topBar = { AppTopBar(category.label, onBack, showTitle = signGone) }) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.belowTopBar(padding),
            contentPadding = padding.forList(),
        ) {
            item(key = "tabela") {
                Column(Modifier.readableWidth().padding(horizontal = ScreenMargin)) {
                    CategoryHeader(category)
                    if (known == null) {
                        PlacePrompt(placeState, placeActions, Modifier.padding(top = 12.dp))
                    } else {
                        PlaceLine(known.place, onChange = placeActions.onPickPlace)
                        known.problem?.let { PlaceProblem(it, placeActions, Modifier.padding(bottom = 12.dp)) }
                    }
                }
            }
            restaurantRows(restaurants, onRestaurantClick, only = category)
        }
    }
}

@Composable
private fun CategoryHeader(category: FoodCategory) {
    val color = category.signColor
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sign(color, corner = 18.dp, rim = 5.dp, line = 2.dp)
            .padding(horizontal = 22.dp, vertical = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FoodGlyph(category, color.content, 52.dp)
        SignTitle(category.label, color.content, maxSize = 36, maxLines = 2, Modifier.weight(1f))
    }
}

/** "Gebze merkezine en yakından başlayarak   Değiştir" */
@Composable
private fun PlaceLine(place: Place, onChange: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "Yeri değiştir", role = Role.Button, onClick = onChange)
            .heightIn(min = 56.dp)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (place.isChosen) "${place.district}, ${place.city} merkezine en yakından başlayarak"
            else "Sana en yakından başlayarak (${place.district}, ${place.city} civarı)",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text("Değiştir", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
    }
}
