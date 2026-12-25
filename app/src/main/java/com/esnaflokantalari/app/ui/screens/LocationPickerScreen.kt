package com.esnaflokantalari.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MyLocation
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
import androidx.compose.ui.unit.dp
import com.esnaflokantalari.app.data.TURKISH_ORDER
import com.esnaflokantalari.app.model.City
import com.esnaflokantalari.app.ui.components.AppTopBar
import com.esnaflokantalari.app.ui.components.NoResults
import com.esnaflokantalari.app.ui.components.PlaceRow
import com.esnaflokantalari.app.ui.components.ScreenMargin
import com.esnaflokantalari.app.ui.components.SearchField
import com.esnaflokantalari.app.ui.components.belowTopBar
import com.esnaflokantalari.app.ui.components.forList
import com.esnaflokantalari.app.ui.components.matching
import com.esnaflokantalari.app.ui.components.readableWidth
import com.esnaflokantalari.app.ui.components.rememberLocationRequest
import com.esnaflokantalari.app.ui.components.sign
import com.esnaflokantalari.app.ui.theme.SignColor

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
    val sorted = remember(cities) { cities.sortedWith(compareBy(TURKISH_ORDER) { it.name }) }
    // Yazılan metin ilçe adıyla başlıyorsa il seçmeye gerek kalmadan ilçe önerilir.
    val matches = remember(sorted, query) { sorted.matching(query) }
    val city = cities.firstOrNull { it.name == selectedCityName }

    // Geri tuşu, ilçe listesinden il listesine döner.
    BackHandler(enabled = city != null) { selectedCityName = null }

    Scaffold(
        topBar = {
            AppTopBar(
                title = if (city == null) "Neresi için bakalım?" else "${city.name}: ilçe seç",
                onBack = { if (city == null) onBack() else selectedCityName = null },
            )
        },
    ) { padding ->
        val listModifier = Modifier.belowTopBar(padding)
        val listPadding = padding.forList(top = 4.dp)

        if (city != null) {
            LazyColumn(modifier = listModifier, contentPadding = listPadding) {
                itemsIndexed(city.districts, key = { _, it -> it.name }) { index, district ->
                    PlaceRow(
                        city.plate,
                        district.name,
                        detail = null,
                        onClick = { onSelect(city.name, district.name) },
                        divided = index > 0,
                    )
                }
            }
            return@Scaffold
        }

        LazyColumn(modifier = listModifier, contentPadding = listPadding) {
            item(key = "konum ve arama") {
                Column(
                    modifier = Modifier.readableWidth().padding(start = ScreenMargin, end = ScreenMargin, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    UseLocationSign(requestLocation)
                    SearchField(query, onChange = { query = it }, hint = "İl ya da ilçe yaz")
                }
            }
            if (matches.isEmpty) {
                item(key = "yok") { NoResults("Bu adla başlayan bir il ya da ilçe yok.", Modifier.readableWidth()) }
            }
            itemsIndexed(matches.cities, key = { _, it -> it.plate }) { index, match ->
                PlaceRow(
                    match.plate,
                    match.name,
                    detail = null,
                    onClick = { selectedCityName = match.name },
                    divided = index > 0,
                )
            }
            itemsIndexed(matches.districts, key = { _, (city, it) -> "${city.plate}-${it.name}" }) { index, (city, district) ->
                PlaceRow(
                    city.plate,
                    "${district.name}, ${city.name}",
                    detail = null,
                    onClick = { onSelect(city.name, district.name) },
                    divided = index > 0 || matches.cities.isNotEmpty(),
                )
            }
        }
    }
}

@Composable
private fun UseLocationSign(onClick: () -> Unit) {
    val color = SignColor.Blue
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sign(color, corner = 16.dp, rim = 4.dp, line = 1.5.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = color.content, modifier = Modifier.size(28.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Konumumu kullan", style = MaterialTheme.typography.titleLarge, color = color.content)
            Text(
                "Bulunduğun yere en yakın lokantalar",
                style = MaterialTheme.typography.bodyMedium,
                color = color.content,
            )
        }
    }
}
