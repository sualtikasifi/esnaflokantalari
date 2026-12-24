package com.esnaflokantalari.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.esnaflokantalari.app.R
import com.esnaflokantalari.app.data.Dataset
import com.esnaflokantalari.app.model.City
import com.esnaflokantalari.app.model.FoodCategory
import com.esnaflokantalari.app.model.Restaurant
import com.esnaflokantalari.app.ui.PlaceState
import com.esnaflokantalari.app.ui.categoryLabel
import com.esnaflokantalari.app.ui.components.DirectionsButton
import com.esnaflokantalari.app.ui.components.Pill
import com.esnaflokantalari.app.ui.components.PlaceActions
import com.esnaflokantalari.app.ui.components.PlacePrompt
import com.esnaflokantalari.app.ui.components.RestaurantVisual
import com.esnaflokantalari.app.ui.components.WhereText
import com.esnaflokantalari.app.ui.formatCount
import com.esnaflokantalari.app.ui.openDirections
import com.esnaflokantalari.app.ui.theme.ChipBackground
import com.esnaflokantalari.app.ui.theme.Terracotta
import com.esnaflokantalari.app.ui.theme.TerracottaContainer

private const val PREVIEW_COUNT = 10

/** Bir şehir kartının rahat sığdığı genişlik; ekran ve yazı boyutuna göre sütun sayısını belirler. */
private const val CITY_CARD_WIDTH_DP = 170

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    dataset: Dataset?,
    placeState: PlaceState,
    placeActions: PlaceActions,
    onCityClick: (String) -> Unit,
    onSearchClick: () -> Unit,
    onRestaurantClick: (String) -> Unit,
    onCategoryClick: (FoodCategory) -> Unit,
    onNearbyClick: () -> Unit,
    onAboutClick: () -> Unit,
) {
    val columns = (LocalConfiguration.current.screenWidthDp / (CITY_CARD_WIDTH_DP * LocalDensity.current.fontScale))
        .toInt().coerceIn(1, 4)
    val cityRows = remember(dataset, columns) {
        dataset?.cities.orEmpty().sortedByDescending { it.population }.chunked(columns)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(R.drawable.ic_logo),
                            contentDescription = null,
                            modifier = Modifier.size(30.dp),
                        )
                        Text("Gurme", modifier = Modifier.padding(start = 8.dp))
                    }
                },
                actions = {
                    IconButton(onClick = onAboutClick) {
                        Icon(Icons.Filled.Info, contentDescription = "Hakkında")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item {
                SearchRow(
                    onSearchClick = onSearchClick,
                    onPickPlaceClick = placeActions.onPickPlace,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }

            item { SectionHeader("Canın ne çekiyor?") }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(FoodCategory.entries) { category ->
                        Pill(category.label, onClick = { onCategoryClick(category) })
                    }
                }
            }

            if (placeState is PlaceState.Known) {
                val place = placeState.place
                item {
                    SectionHeader(
                        if (place.isChosen) "${place.district} civarında" else "Yakınında",
                        if (place.isChosen) "İlçe merkezine en yakın lokantalar" else "${place.district}, ${place.city} civarı",
                        onSeeAll = onNearbyClick,
                    )
                }
                item {
                    val surroundings = placeState.surroundings
                    val nearest = remember(surroundings) { surroundings.nearest(PREVIEW_COUNT) }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(nearest, key = { it.id }) { restaurant ->
                            FeaturedCard(restaurant, onClick = { onRestaurantClick(restaurant.id) })
                        }
                    }
                }
            } else {
                item {
                    PlacePrompt(placeState, placeActions, Modifier.padding(horizontal = 20.dp, vertical = 16.dp))
                }
            }

            item {
                SectionHeader(
                    "Şehirler",
                    dataset?.let { "${it.cities.size} ilde ${it.restaurants.size.formatCount()} lokanta" },
                )
            }
            items(cityRows, key = { row -> row.first().plate }) { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    row.forEach { city ->
                        CityCard(city, Modifier.weight(1f).fillMaxHeight()) { onCityClick(city.name) }
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }

            item {
                TextButton(
                    onClick = onAboutClick,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    Text("Bilgiler nereden geliyor?")
                }
            }
        }
    }
}

@Composable
private fun SearchRow(onSearchClick: () -> Unit, onPickPlaceClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(CircleShape)
                .background(ChipBackground)
                .clickable(role = Role.Button, onClick = onSearchClick)
                .heightIn(min = 52.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Search, contentDescription = null, tint = Terracotta)
            Text(
                "Lokanta, ilçe ya da şehir ara",
                modifier = Modifier.padding(start = 10.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        FilledIconButton(
            onClick = onPickPlaceClick,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = TerracottaContainer,
                contentColor = Terracotta,
            ),
            modifier = Modifier.padding(start = 8.dp).size(52.dp),
        ) {
            Icon(Icons.Filled.EditLocationAlt, contentDescription = "İl ve ilçe seç")
        }
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String? = null, onSeeAll: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            subtitle?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        if (onSeeAll != null) TextButton(onClick = onSeeAll) { Text("Tümü") }
    }
}

/**
 * Vitrin kartı. Genişliği yazıyla birlikte büyür; ad her kartta iki satırlık yer
 * tutar, böylece yan yana duran kartlar sabit yükseklik vermeden eşit kalır.
 */
@Composable
private fun FeaturedCard(restaurant: Restaurant, onClick: () -> Unit) {
    val context = LocalContext.current
    val width = (210 * LocalDensity.current.fontScale)
        .coerceAtMost(LocalConfiguration.current.screenWidthDp - 56f)
    val categoryStyle = MaterialTheme.typography.bodyMedium
    val twoLines = with(LocalDensity.current) { (categoryStyle.lineHeight * 2).toDp() }

    Card(
        onClick = onClick,
        modifier = Modifier.width(width.dp),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RestaurantVisual(restaurant, Modifier.size(48.dp).clip(RoundedCornerShape(13.dp)))
                Text(
                    restaurant.categoryLabel(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = categoryStyle,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 10.dp).heightIn(min = twoLines).wrapContentHeight(),
                )
            }
            Text(
                restaurant.name,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 10.dp),
            )
            WhereText(restaurant, lines = 2, keepHeight = true, modifier = Modifier.padding(top = 2.dp, bottom = 6.dp))
            DirectionsButton(
                onClick = { context.openDirections(restaurant) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun CityCard(city: City, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxHeight().heightIn(min = 76.dp).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(38.dp).clip(CircleShape).background(TerracottaContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.LocationCity, contentDescription = null, tint = Terracotta)
            }
            Column(modifier = Modifier.weight(1f).padding(start = 10.dp)) {
                Text(
                    city.name,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    "${city.restaurants.size.formatCount()} lokanta",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
