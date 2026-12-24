package com.esnaflokantalari.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.esnaflokantalari.app.data.TURKISH_ORDER
import com.esnaflokantalari.app.model.City
import com.esnaflokantalari.app.ui.components.AppTopBar
import com.esnaflokantalari.app.ui.components.NoResults
import com.esnaflokantalari.app.ui.components.PlaceRow
import com.esnaflokantalari.app.ui.components.PlateBadge
import com.esnaflokantalari.app.ui.components.ScreenMargin
import com.esnaflokantalari.app.ui.components.SearchField
import com.esnaflokantalari.app.ui.components.SectionTitle
import com.esnaflokantalari.app.ui.components.belowTopBar
import com.esnaflokantalari.app.ui.components.forList
import com.esnaflokantalari.app.ui.components.isLargeText
import com.esnaflokantalari.app.ui.components.matching
import com.esnaflokantalari.app.ui.components.readableWidth
import com.esnaflokantalari.app.ui.formatCount

private const val BIG_CITY_COUNT = 6

/** 81 il, plakalarıyla. Yazınca iller ve ilçeler süzülür. */
@Composable
fun CitiesScreen(cities: List<City>, onCityClick: (city: String, district: String?) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val sorted = remember(cities) { cities.sortedWith(compareBy(TURKISH_ORDER) { it.name }) }
    val biggest = remember(cities) { cities.sortedByDescending { it.population }.take(BIG_CITY_COUNT) }
    val matches = remember(sorted, query) { sorted.matching(query) }

    Scaffold(topBar = { AppTopBar("Şehirler") }) { padding ->
        LazyColumn(
            modifier = Modifier.belowTopBar(padding),
            contentPadding = padding.forList(),
        ) {
            item(key = "ara") {
                SearchField(
                    query,
                    onChange = { query = it },
                    hint = "İl ya da ilçe yaz",
                    Modifier.readableWidth().padding(start = ScreenMargin, end = ScreenMargin, bottom = 14.dp),
                )
            }

            if (query.isBlank()) {
                item(key = "buyukler") {
                    BigCities(
                        biggest,
                        onClick = { onCityClick(it.name, null) },
                        Modifier.readableWidth().padding(horizontal = ScreenMargin),
                    )
                }
                item(key = "baslik") {
                    SectionTitle(
                        "Bütün iller",
                        Modifier.readableWidth().padding(start = ScreenMargin, end = ScreenMargin, top = 20.dp, bottom = 10.dp),
                    )
                }
            } else if (matches.isEmpty) {
                item(key = "yok") { NoResults("Bu adla başlayan bir il ya da ilçe yok.", Modifier.readableWidth()) }
            }

            itemsIndexed(matches.cities, key = { _, it -> it.plate }) { index, city ->
                PlaceRow(
                    city.plate,
                    city.name,
                    city.restaurants.size.lokanta(),
                    onClick = { onCityClick(city.name, null) },
                    divided = index > 0,
                )
            }
            itemsIndexed(matches.districts, key = { _, (city, it) -> "${city.plate}-${it.name}" }) { index, (city, district) ->
                PlaceRow(
                    city.plate,
                    "${district.name}, ${city.name}",
                    district.restaurants.size.lokanta(),
                    onClick = { onCityClick(city.name, district.name) },
                    divided = index > 0 || matches.cities.isNotEmpty(),
                )
            }
        }
    }
}

@Composable
private fun BigCities(cities: List<City>, onClick: (City) -> Unit, modifier: Modifier = Modifier) {
    val columns = if (isLargeText()) 1 else 2
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        cities.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { city -> BigCity(city, onClick = { onClick(city) }, Modifier.weight(1f)) }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun BigCity(city: City, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 60.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlateBadge(city.plate, height = 30.dp)
        Text(city.name, style = MaterialTheme.typography.titleMedium)
    }
}

private fun Int.lokanta() = "${formatCount()} lokanta"
