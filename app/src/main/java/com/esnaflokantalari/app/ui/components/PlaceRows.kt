package com.esnaflokantalari.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.esnaflokantalari.app.data.searchKey
import com.esnaflokantalari.app.model.City
import com.esnaflokantalari.app.model.District

/** Plakası, adı ve altında kısa bir bilgiyle bir şehir ya da ilçe. */
@Composable
fun PlaceRow(
    plate: Int,
    name: String,
    detail: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** Üstünde başka bir satır var mı? */
    divided: Boolean = true,
) {
    Column(modifier.readableWidth().background(MaterialTheme.colorScheme.surface)) {
        if (divided) {
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(start = 94.dp),
            )
        }
        Row(
            modifier = Modifier
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = 64.dp)
                .padding(horizontal = ScreenMargin, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlateBadge(plate)
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleMedium)
                if (detail != null) {
                    Text(
                        detail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Adı yazılanla başlayan iller ve ilçeler; hiçbir şey yazılmamışsa bütün iller. */
class PlaceMatches(val cities: List<City>, val districts: List<Pair<City, District>>) {
    val isEmpty: Boolean get() = cities.isEmpty() && districts.isEmpty()
}

fun List<City>.matching(query: String): PlaceMatches {
    val key = query.searchKey()
    return PlaceMatches(
        cities = filter { it.name.searchKey().startsWith(key) },
        districts = if (key.isEmpty()) {
            emptyList()
        } else {
            flatMap { city ->
                // "Merkez" onlarca ilde var; il adıyla zaten bulunur.
                city.districts.filter { it.name != "Merkez" && it.name.searchKey().startsWith(key) }.map { city to it }
            }
        },
    )
}
