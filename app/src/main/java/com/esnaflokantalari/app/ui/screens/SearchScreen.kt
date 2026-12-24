package com.esnaflokantalari.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.esnaflokantalari.app.data.SearchResults
import com.esnaflokantalari.app.model.FoodCategory
import com.esnaflokantalari.app.ui.components.CategorySigns
import com.esnaflokantalari.app.ui.components.NoResults
import com.esnaflokantalari.app.ui.components.PlaceRow
import com.esnaflokantalari.app.ui.components.ScreenMargin
import com.esnaflokantalari.app.ui.components.SearchField
import com.esnaflokantalari.app.ui.components.SectionTitle
import com.esnaflokantalari.app.ui.components.belowTopBar
import com.esnaflokantalari.app.ui.components.forList
import com.esnaflokantalari.app.ui.components.readableWidth
import com.esnaflokantalari.app.ui.components.restaurantRows
import com.esnaflokantalari.app.ui.formatCount
import kotlinx.coroutines.delay

/** Yazarken her harfte değil, kısa bir duraklamadan sonra aranır. */
private const val TYPING_PAUSE_MS = 150L

@Composable
fun SearchScreen(
    search: suspend (String) -> SearchResults,
    onBack: () -> Unit,
    onCategoryClick: (FoodCategory) -> Unit,
    onCityClick: (city: String, district: String?) -> Unit,
    onRestaurantClick: (String) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }

    // Arama dizini ilk aramada kurulur; kullanıcı daha yazmadan hazır olsun.
    LaunchedEffect(Unit) { search("") }

    // Aranırken önceki sonuçlar ekranda kalır. null: henüz bir şey aranmadı ya da ekrana bir
    // lokantadan geri dönüldü; o zaman yazmanın bitmesi beklenmez.
    val results by produceState<SearchResults?>(null, query) {
        value = if (query.isBlank()) {
            null
        } else {
            if (value != null) delay(TYPING_PAUSE_MS)
            search(query)
        }
    }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .statusBarsPadding()
                    .readableWidth()
                    .padding(start = 4.dp, end = ScreenMargin, top = 8.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                }
                SearchField(query, onChange = { query = it }, hint = "Lokanta, ilçe, şehir", focusOnOpen = true)
            }
        },
    ) { padding ->
        val found = results
        when {
            query.isBlank() -> Suggestions(padding, onCategoryClick)
            found == null -> Unit
            found.isEmpty -> NoResults(
                "\"$query\" için sonuç bulunamadı. Daha kısa yazmayı ya da yalnızca ilçe adını dene.",
                Modifier.belowTopBar(padding).readableWidth(),
            )
            else -> Results(padding, query, found, onCityClick, onRestaurantClick)
        }
    }
}

/** Hiçbir şey yazılmamışken: türe dokunmak yazmaktan kolaydır. */
@Composable
private fun Suggestions(padding: PaddingValues, onCategoryClick: (FoodCategory) -> Unit) {
    Column(
        modifier = Modifier
            .belowTopBar(padding)
            .verticalScroll(rememberScrollState())
            .readableWidth()
            .padding(padding.forList(top = 4.dp, horizontal = ScreenMargin)),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SectionTitle("Canın ne çekiyor?")
        CategorySigns(onCategoryClick)
        Text(
            "Birlikte de yazabilirsin: \"gebze kebap\", \"kadıköy çorba\"",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Start,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun Results(
    padding: PaddingValues,
    query: String,
    results: SearchResults,
    onCityClick: (city: String, district: String?) -> Unit,
    onRestaurantClick: (String) -> Unit,
) {
    // Aranan söz değişince sonuçlar baştan görünür; bir lokantadan dönünce kalınan yer korunur.
    val listState = rememberSaveable(query, saver = LazyListState.Saver) { LazyListState() }
    val hasPlaces = results.cities.isNotEmpty() || results.districts.isNotEmpty()

    LazyColumn(state = listState, modifier = Modifier.belowTopBar(padding), contentPadding = padding.forList()) {
        if (hasPlaces) {
            item(key = "yerler") { ResultsTitle("Şehir ve ilçeler") }
            itemsIndexed(results.cities, key = { _, it -> "il-${it.plate}" }) { index, city ->
                PlaceRow(
                    city.plate,
                    city.name,
                    "${city.restaurants.size.formatCount()} lokanta",
                    onClick = { onCityClick(city.name, null) },
                    divided = index > 0,
                )
            }
            itemsIndexed(
                results.districts,
                key = { _, (city, it) -> "ilce-${city.plate}-${it.name}" },
            ) { index, (city, district) ->
                PlaceRow(
                    city.plate,
                    "${district.name}, ${city.name}",
                    "${district.restaurants.size.formatCount()} lokanta",
                    onClick = { onCityClick(city.name, district.name) },
                    divided = index > 0 || results.cities.isNotEmpty(),
                )
            }
        }
        if (results.restaurants.isNotEmpty()) {
            item(key = "lokantalar") { ResultsTitle("Lokantalar") }
            restaurantRows(results.restaurants, onRestaurantClick)
        }
    }
}

@Composable
private fun ResultsTitle(text: String) {
    SectionTitle(text, Modifier.readableWidth().padding(start = ScreenMargin, end = ScreenMargin, top = 12.dp, bottom = 10.dp))
}
