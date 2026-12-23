package com.esnaflokantalari.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.esnaflokantalari.app.data.listing
import com.esnaflokantalari.app.model.City
import com.esnaflokantalari.app.model.District
import com.esnaflokantalari.app.model.FoodCategory
import com.esnaflokantalari.app.model.Place
import com.esnaflokantalari.app.model.Restaurant
import com.esnaflokantalari.app.ui.components.AppTopBar
import com.esnaflokantalari.app.ui.components.ButtonIcon
import com.esnaflokantalari.app.ui.components.Pill
import com.esnaflokantalari.app.ui.components.RestaurantCard
import com.esnaflokantalari.app.ui.formatCount
import com.esnaflokantalari.app.ui.theme.Terracotta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun CityScreen(
    city: City,
    initialDistrict: String?,
    place: Place?,
    favoriteIds: Set<String>,
    suggestionCount: Int,
    onToggleFavorite: (Restaurant) -> Unit,
    onBack: () -> Unit,
    onRestaurantClick: (String) -> Unit,
    onSuggestClick: () -> Unit,
) {
    // Ayrıntıya girip dönünce seçimler kaybolmasın diye kaydedilir.
    var districtName by rememberSaveable { mutableStateOf(initialDistrict) }
    var categoryKey by rememberSaveable { mutableStateOf<String?>(null) }
    val district = districtName?.let(city::district)
    val category = categoryKey?.let(FoodCategory::fromKey)

    // İstanbul'da 8 bin kayıt var; sıralama ekranı bekletmesin.
    val restaurants by produceState<List<Restaurant>?>(null, city, district, category, place) {
        value = withContext(Dispatchers.Default) { city.listing(district, category, place) }
    }

    Scaffold(
        topBar = {
            AppTopBar(city.name, onBack) {
                IconButton(onClick = onSuggestClick) {
                    Icon(Icons.Filled.AddCircle, contentDescription = "Lokanta öner", tint = Terracotta)
                }
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (city.tagline.isNotBlank()) {
                        Text(
                            city.tagline,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    DistrictMenu(
                        districts = remember(city) { city.districts.filter { it.restaurants.isNotEmpty() } },
                        selected = district,
                        onSelect = { districtName = it?.name },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item {
                            Pill("Tümü", onClick = { categoryKey = null }, selected = category == null)
                        }
                        items(FoodCategory.entries) {
                            Pill(it.label, onClick = { categoryKey = it.key }, selected = category == it)
                        }
                    }
                    restaurants?.let { list ->
                        Text(
                            summary(list.size, city, district, place),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            }

            items(restaurants.orEmpty(), key = { it.id }) { restaurant ->
                RestaurantCard(
                    restaurant = restaurant,
                    isFavorite = restaurant.id in favoriteIds,
                    onClick = { onRestaurantClick(restaurant.id) },
                    onToggleFavorite = { onToggleFavorite(restaurant) },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            item {
                SuggestPrompt(city.name, suggestionCount, onSuggestClick, Modifier.padding(horizontal = 16.dp))
            }
        }
    }
}

/** "412 lokanta · Gebze merkezine en yakından başlayarak" */
private fun summary(count: Int, city: City, district: District?, place: Place?): String {
    if (count == 0) return "Bu seçimle kayıtlı lokanta yok."
    val start = when {
        place?.city == city.name -> if (place.isChosen) "${place.district} merkezine" else "Sana"
        district != null -> "${district.name} merkezine"
        else -> "Şehir merkezine"
    }
    return "${count.formatCount()} lokanta · $start en yakından başlayarak"
}

/** İlçe seçimi; "Tüm ilçeler" ile başlar. */
@Composable
private fun DistrictMenu(
    districts: List<District>,
    selected: District?,
    onSelect: (District?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Pill(selected?.let { "İlçe: ${it.name}" } ?: "Tüm ilçeler", onClick = { expanded = true }) {
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.padding(start = 4.dp))
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            offset = DpOffset(0.dp, 4.dp),
            // Menü tüm ilçeler kadar uzamasın; gerisi içeride kaydırılır.
            modifier = Modifier.heightIn(max = 320.dp),
        ) {
            DropdownMenuItem(
                text = { Text("Tüm ilçeler") },
                onClick = { onSelect(null); expanded = false },
            )
            districts.forEach { district ->
                DropdownMenuItem(
                    text = { Text("${district.name} (${district.restaurants.size.formatCount()})") },
                    onClick = { onSelect(district); expanded = false },
                )
            }
        }
    }
}

@Composable
private fun SuggestPrompt(cityName: String, suggestionCount: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "$cityName ilinde bildiğin bir yer var mı?",
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            Text(
                if (suggestionCount > 0) "$suggestionCount önerin kayıtlı. Yenisini ekleyebilirsin."
                else "Listede olmayan bir esnaf lokantasını önerebilirsin.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp, bottom = 14.dp),
            )
            OutlinedButton(onClick = onClick) {
                ButtonIcon(Icons.Filled.AddCircle)
                Text("Lokanta öner")
            }
        }
    }
}
