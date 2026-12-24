package com.esnaflokantalari.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.esnaflokantalari.app.model.Distance
import com.esnaflokantalari.app.model.Restaurant
import com.esnaflokantalari.app.ui.areaLabel
import com.esnaflokantalari.app.ui.categoryLabel
import com.esnaflokantalari.app.ui.components.AppTopBar
import com.esnaflokantalari.app.ui.components.ButtonPair
import com.esnaflokantalari.app.ui.components.FoodGlyph
import com.esnaflokantalari.app.ui.components.PrimaryButton
import com.esnaflokantalari.app.ui.components.ScreenMargin
import com.esnaflokantalari.app.ui.components.SecondaryButton
import com.esnaflokantalari.app.ui.components.SectionTitle
import com.esnaflokantalari.app.ui.components.SignTitle
import com.esnaflokantalari.app.ui.components.belowTopBar
import com.esnaflokantalari.app.ui.components.forList
import com.esnaflokantalari.app.ui.components.readableWidth
import com.esnaflokantalari.app.ui.components.restaurantRows
import com.esnaflokantalari.app.ui.components.sign
import com.esnaflokantalari.app.ui.components.signColor
import com.esnaflokantalari.app.ui.dial
import com.esnaflokantalari.app.ui.format
import com.esnaflokantalari.app.ui.formatPhone
import com.esnaflokantalari.app.ui.openDirections
import com.esnaflokantalari.app.ui.openReviews
import com.esnaflokantalari.app.ui.shareRestaurant

@Composable
fun RestaurantDetailScreen(
    restaurant: Restaurant?,
    /** Bu lokantanın çevresindekiler: kapalı ya da doluysa hemen yanındakine bakılsın. */
    neighbors: List<Restaurant>,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onRestaurantClick: (String) -> Unit,
    onBack: () -> Unit,
) {
    if (restaurant == null) {
        Scaffold(topBar = { AppTopBar("Lokanta", onBack) }) { padding ->
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            ) {
                Text("Bu lokanta artık listede değil.")
                PrimaryButton("Geri dön", onBack)
            }
        }
        return
    }

    val listState = rememberLazyListState()
    val signGone by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 } }

    Scaffold(topBar = { AppTopBar(restaurant.name, onBack, showTitle = signGone) }) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.belowTopBar(padding),
            contentPadding = padding.forList(),
        ) {
            item(key = "tabela") {
                RestaurantSign(restaurant, Modifier.readableWidth().padding(horizontal = ScreenMargin))
            }
            item(key = "bilgi") {
                Column(
                    modifier = Modifier.readableWidth().padding(horizontal = ScreenMargin, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Actions(restaurant, isFavorite, onToggleFavorite)
                    Facts(restaurant)
                }
            }
            if (neighbors.isNotEmpty()) {
                item(key = "cevre") {
                    SectionTitle(
                        "Hemen yakınındakiler",
                        Modifier.readableWidth().padding(start = ScreenMargin, end = ScreenMargin, top = 10.dp, bottom = 10.dp),
                    )
                }
                restaurantRows(neighbors, onRestaurantClick)
            }
        }
    }
}

/** Lokantanın kendi tabelası: rengi ne pişirdiğini, yazısı adını söyler. */
@Composable
private fun RestaurantSign(restaurant: Restaurant, modifier: Modifier = Modifier) {
    val category = restaurant.mainCategory
    val color = category.signColor
    Box(modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sign(color, corner = 22.dp, rim = 8.dp, line = 2.5.dp)
                .drawBehind { drawScrews() }
                .heightIn(min = 190.dp)
                .padding(horizontal = 30.dp, vertical = 30.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            FoodGlyph(category, color.content, 48.dp)
            SignTitle(restaurant.name, color.content, maxSize = 42, maxLines = 3, Modifier.padding(top = 12.dp))
            Text(
                restaurant.categoryLabel(),
                style = MaterialTheme.typography.labelLarge,
                color = color.content,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

/** Tabelanın dört köşesindeki vidalar. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawScrews() {
    val edge = 20.dp.toPx()
    for (x in listOf(edge, size.width - edge)) {
        for (y in listOf(edge, size.height - edge)) {
            drawCircle(Color.Black.copy(alpha = 0.28f), radius = 3.5.dp.toPx(), center = Offset(x, y))
            drawCircle(Color.White.copy(alpha = 0.35f), radius = 1.5.dp.toPx(), center = Offset(x - 0.8.dp.toPx(), y - 0.8.dp.toPx()))
        }
    }
}

@Composable
private fun Actions(restaurant: Restaurant, isFavorite: Boolean, onToggleFavorite: () -> Unit) {
    val context = LocalContext.current
    PrimaryButton("Yol tarifi al", { context.openDirections(restaurant) }, Modifier.fillMaxWidth(), Icons.Rounded.Directions)
    if (restaurant.phone.isNotBlank()) {
        SecondaryButton(
            "Ara: ${formatPhone(restaurant.phone)}",
            { context.dial(restaurant.phone) },
            Modifier.fillMaxWidth(),
            Icons.Rounded.Call,
        )
    }
    ButtonPair(
        first = {
            SecondaryButton(
                if (isFavorite) "Favorilerde" else "Favoriye ekle",
                onToggleFavorite,
                it,
                if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                if (isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
            )
        },
        second = { SecondaryButton("Paylaş", { context.shareRestaurant(restaurant) }, it, Icons.Rounded.Share) },
    )
    SecondaryButton(
        "Yorum ve fotoğraflar",
        { context.openReviews(restaurant) },
        Modifier.fillMaxWidth(),
        Icons.Rounded.RateReview,
        opens = "Harita uygulamasında açılır",
    )
}

@Composable
private fun Facts(restaurant: Restaurant) {
    Column(
        modifier = Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Fact(Icons.Rounded.Place) {
            SelectionContainer {
                Text(listOf(restaurant.address, restaurant.areaLabel()).filter { it.isNotBlank() }.joinToString("\n"))
            }
        }
        restaurant.distance?.let { distance -> Fact(Icons.Rounded.NearMe) { Text(distance.sentence()) } }
        Fact(Icons.Rounded.Info) {
            Text(
                "Bilgiler açık veriden derlenir; mekan taşınmış ya da kapanmış olabilir. " +
                    "Uzaksa gitmeden önce aramanı öneririz.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Fact(icon: ImageVector, content: @Composable () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(24.dp))
        content()
    }
}

/** "Sana yaklaşık 2 km uzakta" ya da "Gebze merkezine 640 m". */
private fun Distance.sentence(): String =
    if (fromDistrict != null) "$fromDistrict merkezine ${format()}" else "Sana ${format()} uzakta"
