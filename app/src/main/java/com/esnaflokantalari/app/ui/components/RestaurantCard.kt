package com.esnaflokantalari.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.esnaflokantalari.app.model.Restaurant
import com.esnaflokantalari.app.ui.addressLabel
import com.esnaflokantalari.app.ui.categoryLabel
import com.esnaflokantalari.app.ui.dial
import com.esnaflokantalari.app.ui.format
import com.esnaflokantalari.app.ui.openDirections
import com.esnaflokantalari.app.ui.theme.Terracotta

/**
 * Listelerdeki lokanta kartı: ne yeniyor, ne kadar uzakta, nerede. Yol tarifi
 * ve arama, ayrıntıya girmeden tek dokunuşta.
 */
@Composable
fun RestaurantCard(
    restaurant: Restaurant,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val maxLines = if (isLargeText()) 4 else 2

    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                RestaurantVisual(restaurant, Modifier.size(58.dp).clip(RoundedCornerShape(15.dp)))

                Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(
                        restaurant.name,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = maxLines,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        restaurant.categoryLabel(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = maxLines,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                    WhereText(restaurant, maxLines, Modifier.padding(top = 2.dp))
                }

                FavoriteButton(isFavorite, onToggleFavorite)
            }

            CardActions(restaurant, Modifier.padding(top = 8.dp))
        }
    }
}

/** "**yaklaşık 2 km** · Moda Cd No:12, Kadıköy". [keepHeight] kısa metinde de [lines] satırlık yer tutar. */
@Composable
fun WhereText(restaurant: Restaurant, lines: Int, modifier: Modifier = Modifier, keepHeight: Boolean = false) {
    Text(
        buildAnnotatedString {
            restaurant.distance?.let { distance ->
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)) {
                    append(distance.format())
                }
                append(" · ")
            }
            append(restaurant.addressLabel())
        },
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
        minLines = if (keepHeight) lines else 1,
        maxLines = lines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
fun FavoriteButton(isFavorite: Boolean, onToggle: () -> Unit) {
    IconButton(onClick = onToggle) {
        Icon(
            if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
            contentDescription = if (isFavorite) "Favorilerden çıkar" else "Favorilere ekle",
            tint = Terracotta,
        )
    }
}

@Composable
private fun CardActions(restaurant: Restaurant, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val directions: @Composable (Modifier) -> Unit = {
        DirectionsButton(onClick = { context.openDirections(restaurant) }, modifier = it)
    }
    val call: @Composable (Modifier) -> Unit = {
        if (restaurant.phone.isNotBlank()) {
            OutlinedButton(onClick = { context.dial(restaurant.phone) }, modifier = it) {
                ButtonIcon(Icons.Filled.Call)
                Text("Ara")
            }
        }
    }

    if (isLargeText()) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            directions(Modifier.fillMaxWidth())
            call(Modifier.fillMaxWidth())
        }
    } else {
        Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            directions(Modifier.weight(1f))
            call(Modifier.weight(1f))
        }
    }
}

@Composable
fun DirectionsButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    FilledTonalButton(
        onClick = onClick,
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        modifier = modifier,
    ) {
        ButtonIcon(Icons.Filled.Directions)
        Text("Yol tarifi")
    }
}

/** Yazılı düğmenin başındaki simge; anlamı yazıda olduğu için okunmaz. */
@Composable
fun ButtonIcon(icon: ImageVector) {
    Icon(icon, contentDescription = null, modifier = Modifier.padding(end = 8.dp).size(ButtonDefaults.IconSize))
}
