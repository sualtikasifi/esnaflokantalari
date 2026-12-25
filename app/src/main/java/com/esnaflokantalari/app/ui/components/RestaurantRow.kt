package com.esnaflokantalari.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.esnaflokantalari.app.model.FoodCategory
import com.esnaflokantalari.app.model.Restaurant
import com.esnaflokantalari.app.ui.addressLabel
import com.esnaflokantalari.app.ui.categoryLabel
import com.esnaflokantalari.app.ui.format
import com.esnaflokantalari.app.ui.formatShort
import com.esnaflokantalari.app.ui.openDirections

/** Lokanta satırları; bütün listelerde aynı görünür. [only] doluysa liste yalnızca o türdendir. */
fun LazyListScope.restaurantRows(
    restaurants: List<Restaurant>,
    onClick: (String) -> Unit,
    only: FoodCategory? = null,
) {
    itemsIndexed(restaurants, key = { _, it -> it.id }) { index, restaurant ->
        Column(Modifier.readableWidth().background(MaterialTheme.colorScheme.surface)) {
            if (index > 0) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(start = if (only == null) 82.dp else ScreenMargin),
                )
            }
            RestaurantRow(restaurant, onClick = { onClick(restaurant.id) }, only)
        }
    }
}

/**
 * Bir lokanta: ne yeniyor, nerede, ne kadar uzakta. Sağdaki simge, ayrıntıya girmeden
 * yol tarifini açar. Tek türün listesinde ([only]) o türün tabelası ve adı her satırda
 * yinelenmez.
 */
@Composable
private fun RestaurantRow(restaurant: Restaurant, onClick: () -> Unit, only: FoodCategory?) {
    val large = isLargeText()
    val distance = restaurant.distance

    Row(
        modifier = Modifier
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { if (distance != null) stateDescription = distance.format() }
            .heightIn(min = 76.dp)
            .padding(start = ScreenMargin, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (only == null) FoodTile(restaurant.mainCategory, Modifier.padding(end = 12.dp))

        Column(
            modifier = Modifier.weight(1f).padding(vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                restaurant.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = if (large) 4 else 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (restaurant.categories != listOf(only)) {
                Text(
                    restaurant.categoryLabel(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (large) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                restaurant.addressLabel(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (large) 2 else 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        DirectionsButton(restaurant)
    }
}

@Composable
private fun DirectionsButton(restaurant: Restaurant) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button) { context.openDirections(restaurant) }
            // Uzaklık satırın kendisinde okunur; düğme yalnızca ne yaptığını söyler.
            .clearAndSetSemantics { contentDescription = "Yol tarifi: ${restaurant.name}" }
            .widthIn(min = 66.dp)
            .heightIn(min = 64.dp)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            Icons.Rounded.Directions,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(30.dp),
        )
        restaurant.distance?.let {
            Text(
                it.formatShort(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1,
            )
        }
    }
}
