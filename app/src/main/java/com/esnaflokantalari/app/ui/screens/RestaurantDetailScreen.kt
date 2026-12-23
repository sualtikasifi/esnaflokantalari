package com.esnaflokantalari.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.esnaflokantalari.app.model.Distance
import com.esnaflokantalari.app.model.Restaurant
import com.esnaflokantalari.app.ui.areaLabel
import com.esnaflokantalari.app.ui.categoryLabel
import com.esnaflokantalari.app.ui.components.AppTopBar
import com.esnaflokantalari.app.ui.components.ButtonIcon
import com.esnaflokantalari.app.ui.components.FavoriteButton
import com.esnaflokantalari.app.ui.components.RestaurantVisual
import com.esnaflokantalari.app.ui.dial
import com.esnaflokantalari.app.ui.format
import com.esnaflokantalari.app.ui.formatPhone
import com.esnaflokantalari.app.ui.openDirections
import com.esnaflokantalari.app.ui.openReviews
import com.esnaflokantalari.app.ui.shareRestaurant

@Composable
fun RestaurantDetailScreen(
    restaurant: Restaurant?,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit,
) {
    if (restaurant == null) {
        Scaffold(topBar = { AppTopBar("Lokanta", onBack) }) { padding ->
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            ) {
                Text("Bu lokanta artık listede değil.")
                Button(onClick = onBack) { Text("Geri dön") }
            }
        }
        return
    }

    val context = LocalContext.current

    Scaffold(
        topBar = {
            // Ad hemen altta büyük yazıyla duruyor; burada tekrarlanmaz.
            AppTopBar(title = "", onBack) {
                IconButton(onClick = { context.shareRestaurant(restaurant) }) {
                    Icon(Icons.Filled.Share, contentDescription = "Paylaş")
                }
                FavoriteButton(isFavorite, onToggleFavorite)
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            RestaurantVisual(
                restaurant,
                Modifier.padding(top = 16.dp).height(180.dp).aspectRatio(4f / 3f).clip(RoundedCornerShape(24.dp)),
            )

            Column(
                // Tablet ve yatay ekranda düğmeler boydan boya uzamasın.
                modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    restaurant.name,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    restaurant.categoryLabel(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SelectionContainer {
                    Text(
                        listOf(restaurant.address, restaurant.areaLabel()).filter { it.isNotBlank() }.joinToString("\n"),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                restaurant.distance?.let {
                    Text(it.sentence(), style = MaterialTheme.typography.titleMedium)
                }

                Button(
                    onClick = { context.openDirections(restaurant) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(top = 6.dp),
                ) {
                    ButtonIcon(Icons.Filled.Directions)
                    Text("Yol tarifi al")
                }
                if (restaurant.phone.isNotBlank()) {
                    OutlinedButton(
                        onClick = { context.dial(restaurant.phone) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        ButtonIcon(Icons.Filled.Call)
                        Text("Ara: ${formatPhone(restaurant.phone)}")
                    }
                }
                OutlinedButton(
                    onClick = { context.openReviews(restaurant) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    ButtonIcon(Icons.Filled.RateReview)
                    Text("Yorum ve fotoğraflara haritada bak", textAlign = TextAlign.Center)
                }

                Text(
                    "Bilgiler açık veriden derlenir; mekan taşınmış ya da kapanmış olabilir. " +
                        "Uzaksa gitmeden önce aramanı öneririz.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}

/** "Sana yaklaşık 2 km uzakta" ya da "Gebze merkezine 640 m". */
private fun Distance.sentence(): String =
    if (fromDistrict != null) "$fromDistrict merkezine ${format()}" else "Sana ${format()} uzakta"
