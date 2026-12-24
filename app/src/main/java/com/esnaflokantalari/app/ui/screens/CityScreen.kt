package com.esnaflokantalari.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.esnaflokantalari.app.data.listing
import com.esnaflokantalari.app.model.City
import com.esnaflokantalari.app.model.District
import com.esnaflokantalari.app.model.FoodCategory
import com.esnaflokantalari.app.model.Place
import com.esnaflokantalari.app.ui.components.AppTopBar
import com.esnaflokantalari.app.ui.components.FoodChip
import com.esnaflokantalari.app.ui.components.PlateBadge
import com.esnaflokantalari.app.ui.components.ScreenMargin
import com.esnaflokantalari.app.ui.components.SecondaryButton
import com.esnaflokantalari.app.ui.components.SignTitle
import com.esnaflokantalari.app.ui.components.belowTopBar
import com.esnaflokantalari.app.ui.components.forList
import com.esnaflokantalari.app.ui.components.readableWidth
import com.esnaflokantalari.app.ui.components.restaurantRows
import com.esnaflokantalari.app.ui.components.sign
import com.esnaflokantalari.app.ui.formatCount
import com.esnaflokantalari.app.ui.theme.SignColor
import kotlinx.coroutines.launch

/** Bir ilin lokantaları; ilçe ve yemek türüyle süzülür. */
@Composable
fun CityScreen(
    city: City,
    initialDistrict: String?,
    place: Place?,
    suggestionCount: Int,
    onBack: () -> Unit,
    onRestaurantClick: (String) -> Unit,
    onSuggestClick: () -> Unit,
) {
    // Ayrıntıya girip dönünce seçimler kaybolmasın diye kaydedilir.
    var districtName by rememberSaveable { mutableStateOf(initialDistrict) }
    var categoryKey by rememberSaveable { mutableStateOf<String?>(null) }
    var pickingDistrict by rememberSaveable { mutableStateOf(false) }
    val district = districtName?.let(city::district)
    val category = categoryKey?.let(FoodCategory::fromKey)

    val restaurants = remember(city, district, category, place) { city.listing(district, category, place) }
    val listState = rememberLazyListState()
    val signGone by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 } }

    Scaffold(topBar = { AppTopBar(city.name, onBack, showTitle = signGone) }) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.belowTopBar(padding),
            contentPadding = padding.forList(),
        ) {
            item(key = "tabela") {
                CitySign(city, Modifier.readableWidth().padding(horizontal = ScreenMargin))
            }
            item(key = "secimler") {
                Column(
                    modifier = Modifier.readableWidth().padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    DistrictButton(
                        district,
                        onClick = { pickingDistrict = true },
                        Modifier.padding(horizontal = ScreenMargin),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = ScreenMargin),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item { FoodChip(null, selected = category == null, onClick = { categoryKey = null }) }
                        items(FoodCategory.entries) {
                            FoodChip(it, selected = category == it, onClick = { categoryKey = it.key })
                        }
                    }
                    Text(
                        summary(restaurants.size, city, district, place),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = ScreenMargin),
                    )
                }
            }

            restaurantRows(restaurants, onRestaurantClick, only = category)

            item(key = "oner") {
                SuggestPrompt(city.name, suggestionCount, onSuggestClick, Modifier.readableWidth().padding(24.dp))
            }
        }
    }

    if (pickingDistrict) {
        DistrictSheet(
            city = city,
            selected = district,
            onSelect = { districtName = it?.name },
            onDismiss = { pickingDistrict = false },
        )
    }
}

@Composable
private fun CitySign(city: City, modifier: Modifier = Modifier) {
    val color = SignColor.Blue
    Column(
        modifier = modifier
            .fillMaxWidth()
            .sign(color, corner = 18.dp, rim = 5.dp, line = 2.dp)
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            SignTitle(city.name, color.content, maxSize = 40, maxLines = 1, Modifier.weight(1f))
            PlateBadge(city.plate, height = 38.dp)
        }
        if (city.tagline.isNotBlank()) {
            Text(city.tagline, style = MaterialTheme.typography.bodyMedium, color = color.content)
        }
    }
}

/** "412 lokanta, Gebze merkezine en yakından başlayarak" */
private fun summary(count: Int, city: City, district: District?, place: Place?): String {
    if (count == 0) return "Bu seçimle kayıtlı lokanta yok."
    val start = when {
        place?.city == city.name -> if (place.isChosen) "${place.district} merkezine" else "sana"
        district != null -> "${district.name} merkezine"
        else -> "şehir merkezine"
    }
    return "${count.formatCount()} lokanta, $start en yakından başlayarak"
}

@Composable
private fun DistrictButton(district: District?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
            .clickable(onClickLabel = "İlçe seç", role = Role.DropdownList, onClick = onClick)
            .heightIn(min = 54.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            district?.name ?: "Tüm ilçeler",
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.weight(1f),
        )
        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DistrictSheet(city: City, selected: District?, onSelect: (District?) -> Unit, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()
    val districts = remember(city) { city.districts.filter { it.restaurants.isNotEmpty() } }

    // Seçimden sonra sayfa kayarak kapansın.
    fun choose(district: District?) {
        onSelect(district)
        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
    ) {
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                DistrictOption("Tüm ilçeler", city.restaurants.size, selected == null, onClick = { choose(null) })
            }
            items(districts, key = { it.name }) {
                DistrictOption(it.name, it.restaurants.size, selected == it, onClick = { choose(it) })
            }
        }
    }
}

@Composable
private fun DistrictOption(name: String, count: Int, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 54.dp)
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            name,
            style = if (selected) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Text(count.formatCount(), color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
    }
}

@Composable
private fun SuggestPrompt(cityName: String, suggestionCount: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            "$cityName ilinde bildiğin bir yer mi eksik?",
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            if (suggestionCount > 0) "$suggestionCount önerin kayıtlı. Yenisini ekleyebilirsin."
            else "Listede olmayan bir esnaf lokantasını önerebilirsin.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        SecondaryButton("Lokanta öner", onClick, Modifier.padding(top = 8.dp), Icons.Rounded.AddLocationAlt)
    }
}
