package com.esnaflokantalari.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.esnaflokantalari.app.model.FoodCategory
import com.esnaflokantalari.app.ui.PlaceState
import com.esnaflokantalari.app.ui.components.BrandTile
import com.esnaflokantalari.app.ui.components.CategorySigns
import com.esnaflokantalari.app.ui.components.PlaceActions
import com.esnaflokantalari.app.ui.components.PlaceProblem
import com.esnaflokantalari.app.ui.components.PlacePrompt
import com.esnaflokantalari.app.ui.components.PlaceSign
import com.esnaflokantalari.app.ui.components.ScreenMargin
import com.esnaflokantalari.app.ui.components.SearchButton
import com.esnaflokantalari.app.ui.components.SectionTitle
import com.esnaflokantalari.app.ui.components.WidgetOffer
import com.esnaflokantalari.app.ui.components.SignText
import com.esnaflokantalari.app.ui.components.belowTopBar
import com.esnaflokantalari.app.ui.components.forList
import com.esnaflokantalari.app.ui.components.readableWidth
import com.esnaflokantalari.app.ui.components.restaurantRows

private const val MAX_RESTAURANTS = 100

/** İlk sekme: neredesin, canın ne çekiyor, en yakını nerede. */
@Composable
fun HomeScreen(
    placeState: PlaceState,
    placeActions: PlaceActions,
    onSearchClick: () -> Unit,
    onCategoryClick: (FoodCategory) -> Unit,
    onRestaurantClick: (String) -> Unit,
    onAboutClick: () -> Unit,
) {
    val known = placeState as? PlaceState.Known
    val restaurants = remember(known?.surroundings) { known?.surroundings?.nearest(MAX_RESTAURANTS).orEmpty() }

    // Yer değişince liste baştan görünür; bir lokantadan dönünce kalınan yer korunur.
    val listState = rememberLazyListState()
    val placeKey = known?.place?.let { "${it.city}/${it.district}/${it.isChosen}" }
    var shownPlace by rememberSaveable { mutableStateOf(placeKey) }
    LaunchedEffect(placeKey) {
        if (placeKey != shownPlace) {
            shownPlace = placeKey
            listState.scrollToItem(0)
        }
    }

    Scaffold { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.belowTopBar(padding),
            contentPadding = padding.forList(top = 4.dp, bottom = 16.dp),
        ) {
            item(key = "tabelalar") {
                Column(
                    modifier = Modifier.readableWidth().padding(horizontal = ScreenMargin),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    BrandRow(onAboutClick)
                    if (known != null) {
                        PlaceSign(known, onChange = placeActions.onPickPlace)
                        known.problem?.let { PlaceProblem(it, placeActions) }
                    } else {
                        PlacePrompt(placeState, placeActions)
                    }
                    SearchButton("Lokanta, ilçe, şehir ara", onSearchClick, Modifier.fillMaxWidth())
                    CategorySigns(onCategoryClick)
                    if (known != null) WidgetOffer()
                }
            }

            if (known != null) {
                item(key = "baslik") {
                    SectionTitle(
                        "En yakın lokantalar",
                        Modifier.readableWidth().padding(start = ScreenMargin, end = ScreenMargin, top = 18.dp, bottom = 10.dp),
                    )
                }
                restaurantRows(restaurants, onRestaurantClick)
                item(key = "son") {
                    Text(
                        "En yakın ${restaurants.size} lokanta gösteriliyor. Daha uzağı için arama yapabilir ya da şehir seçebilirsin.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.readableWidth().padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 8.dp),
                    )
                }
            }
        }
    }
}

/** Uygulamanın adı ve "Hakkında". */
@Composable
private fun BrandRow(onAboutClick: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        BrandTile(34.dp)
        SignText("GURME", MaterialTheme.colorScheme.onBackground, maxSize = 26, maxLines = 1, Modifier.weight(1f))
        // Simge, altındaki tabelaların sağ kenarıyla hizalı dursun.
        IconButton(onClick = onAboutClick, modifier = Modifier.offset(x = 12.dp)) {
            Icon(Icons.Outlined.Info, contentDescription = "Hakkında")
        }
    }
}
