package com.esnaflokantalari.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.esnaflokantalari.app.data.TURKISH_ORDER
import com.esnaflokantalari.app.data.searchKey
import com.esnaflokantalari.app.model.City
import com.esnaflokantalari.app.ui.components.AppTopBar
import com.esnaflokantalari.app.ui.components.rememberLocationRequest
import com.esnaflokantalari.app.ui.theme.Terracotta
import com.esnaflokantalari.app.ui.theme.TerracottaContainer

/**
 * İl ve ilçe seçimi. Konumunu açmak istemeyen ya da gideceği yere şimdiden bakmak
 * isteyen kullanıcı için; "Konumumu kullan" da her zaman en üsttedir.
 *
 * İzin sonucu ne olursa olsun önceki ekrana dönülür, durum orada görünür.
 */
@Composable
fun LocationPickerScreen(
    cities: List<City>,
    onUseLocation: () -> Unit,
    onLocationDenied: (canAskAgain: Boolean) -> Unit,
    onSelect: (city: String, district: String) -> Unit,
    onBack: () -> Unit,
) {
    var selectedCityName by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    val requestLocation = rememberLocationRequest(onUseLocation, onLocationDenied)
    val sortedCities = remember(cities) { cities.sortedWith(compareBy(TURKISH_ORDER) { it.name }) }
    val city = cities.firstOrNull { it.name == selectedCityName }

    // Geri tuşu, ilçe listesinden il listesine döner.
    BackHandler(enabled = city != null) { selectedCityName = null }

    Scaffold(
        topBar = {
            AppTopBar(
                title = if (city == null) "Nerede?" else "${city.name}: ilçe seç",
                onBack = { if (city == null) onBack() else selectedCityName = null },
            )
        },
    ) { padding ->
        val listModifier = Modifier.fillMaxSize().padding(padding)

        if (city != null) {
            LazyColumn(modifier = listModifier, contentPadding = PaddingValues(bottom = 16.dp)) {
                items(city.districts, key = { it.name }) { district ->
                    PlaceRow(district.name, onClick = { onSelect(city.name, district.name) })
                }
            }
            return@Scaffold
        }

        // Yazılan metin ilçe adıyla başlıyorsa il seçmeye gerek kalmadan ilçe önerilir.
        val key = query.searchKey()
        val matchingCities = if (key.isEmpty()) sortedCities else sortedCities.filter { it.name.searchKey().startsWith(key) }
        val matchingDistricts = remember(sortedCities, key) {
            if (key.isEmpty()) {
                emptyList()
            } else {
                sortedCities.flatMap { city ->
                    city.districts.filter { it.name != "Merkez" && it.name.searchKey().startsWith(key) }.map { city to it }
                }
            }
        }

        LazyColumn(modifier = listModifier, contentPadding = PaddingValues(bottom = 16.dp)) {
            item { UseLocationCard(requestLocation) }
            item { SearchField(query, onChange = { query = it }, hint = "İl ya da ilçe yaz") }
            items(matchingDistricts, key = { (city, district) -> "${city.plate}-${district.name}" }) { (city, district) ->
                PlaceRow("${district.name}, ${city.name}", onClick = { onSelect(city.name, district.name) })
            }
            items(matchingCities, key = { it.plate }) { match ->
                PlaceRow(match.name, hasMore = true, onClick = { selectedCityName = match.name })
            }
        }
    }
}

@Composable
private fun UseLocationCard(onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = TerracottaContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.MyLocation, contentDescription = null, tint = Terracotta)
            Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                Text(
                    "Konumumu kullan",
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    "Bulunduğun yere en yakın lokantalar",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PlaceRow(label: String, onClick: () -> Unit, hasMore: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, modifier = Modifier.weight(1f))
        if (hasMore) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
