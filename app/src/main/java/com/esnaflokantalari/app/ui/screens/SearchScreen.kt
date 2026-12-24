package com.esnaflokantalari.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.esnaflokantalari.app.data.SearchResults
import com.esnaflokantalari.app.data.TURKISH_ORDER
import com.esnaflokantalari.app.model.City
import com.esnaflokantalari.app.ui.areaLabel
import com.esnaflokantalari.app.ui.components.AppTopBar
import com.esnaflokantalari.app.ui.format
import com.esnaflokantalari.app.ui.formatCount
import com.esnaflokantalari.app.ui.theme.Terracotta
import com.esnaflokantalari.app.ui.theme.TerracottaContainer
import kotlinx.coroutines.delay

/** Yazarken her harfte değil, kısa bir duraklamadan sonra aranır. */
private const val TYPING_PAUSE_MS = 150L

@Composable
fun SearchScreen(
    /** Hiçbir şey yazılmamışken gösterilir. */
    cities: List<City>,
    search: suspend (String) -> SearchResults,
    onBack: () -> Unit,
    onCityClick: (city: String, district: String?) -> Unit,
    onRestaurantClick: (String) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val sortedCities = remember(cities) { cities.sortedWith(compareBy(TURKISH_ORDER) { it.name }) }

    // Arama dizini ilk aramada kurulur; kullanıcı daha yazmadan hazır olsun.
    LaunchedEffect(cities) { search("") }

    // Aranırken önceki sonuçlar ekranda kalır. null: ekran yeni açıldı ya da bir lokantadan
    // geri dönüldü; o zaman yazmanın bitmesi beklenmez.
    val results by produceState<SearchResults?>(null, query, sortedCities) {
        if (value != null && query.isNotBlank()) delay(TYPING_PAUSE_MS)
        value = if (query.isBlank()) SearchResults(cities = sortedCities) else search(query)
    }

    Scaffold(topBar = { AppTopBar("Ara", onBack) }) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            SearchField(query, onChange = { query = it }, hint = "Lokanta, ilçe ya da şehir", focusOnOpen = true)

            val found = results ?: return@Column
            if (found.isEmpty) {
                Text(
                    "\"$query\" için sonuç bulunamadı. Daha kısa yazmayı ya da yalnızca ilçe adını dene.",
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                )
                return@Column
            }

            // Aranan söz değişince sonuçlar baştan görünür; bir lokantadan dönünce kalınan yer korunur.
            val listState = rememberSaveable(query, saver = LazyListState.Saver) { LazyListState() }
            LazyColumn(state = listState, contentPadding = PaddingValues(bottom = 16.dp)) {
                items(found.cities, key = { "il-${it.plate}" }) { city ->
                    ResultRow(
                        icon = Icons.Filled.LocationCity,
                        title = city.name,
                        detail = "${city.restaurants.size.formatCount()} lokanta",
                        onClick = { onCityClick(city.name, null) },
                    )
                }
                items(found.districts, key = { (city, district) -> "ilce-${city.plate}-${district.name}" }) { (city, district) ->
                    ResultRow(
                        icon = Icons.Filled.LocationOn,
                        title = "${district.name}, ${city.name}",
                        detail = "${district.restaurants.size.formatCount()} lokanta",
                        onClick = { onCityClick(city.name, district.name) },
                    )
                }
                items(found.restaurants, key = { it.id }) { restaurant ->
                    ResultRow(
                        icon = Icons.Filled.Restaurant,
                        title = restaurant.name,
                        detail = listOfNotNull(restaurant.distance?.format(), restaurant.areaLabel()).joinToString(" · "),
                        onClick = { onRestaurantClick(restaurant.id) },
                    )
                }
            }
        }
    }
}

@Composable
fun SearchField(query: String, onChange: (String) -> Unit, hint: String, focusOnOpen: Boolean = false) {
    val focusRequester = remember { FocusRequester() }
    // Yalnızca ekran ilk açılırken: bir sonuçtan geri dönünce klavye listenin üstünü kapatmasın.
    var shouldFocus by rememberSaveable { mutableStateOf(focusOnOpen) }
    LaunchedEffect(Unit) {
        if (shouldFocus) {
            shouldFocus = false
            focusRequester.requestFocus()
        }
    }

    OutlinedTextField(
        value = query,
        onValueChange = onChange,
        placeholder = { Text(hint) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onChange("") }) {
                    Icon(Icons.Filled.Clear, contentDescription = "Temizle")
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .focusRequester(focusRequester),
    )
}

@Composable
private fun ResultRow(icon: ImageVector, title: String, detail: String, onClick: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = {
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape).background(TerracottaContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = Terracotta)
            }
        },
        headlineContent = { Text(title) },
        supportingContent = { Text(detail) },
    )
}
