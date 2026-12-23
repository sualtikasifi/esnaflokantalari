package com.esnaflokantalari.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.esnaflokantalari.app.ui.LocationProblem
import com.esnaflokantalari.app.ui.PlaceState
import com.esnaflokantalari.app.ui.openAppSettings
import com.esnaflokantalari.app.ui.openLocationSettings
import com.esnaflokantalari.app.ui.theme.Terracotta
import com.esnaflokantalari.app.ui.theme.TerracottaContainer

/** Yer bilgisini isteyen ekranların ViewModel'e ilettikleri. */
class PlaceActions(
    val onUseLocation: () -> Unit,
    val onLocationDenied: (canAskAgain: Boolean) -> Unit,
    val onPickPlace: () -> Unit,
)

private class LocationStep(val label: String, val icon: ImageVector, val onClick: () -> Unit)

/** Konum düğmesi: sorun yalnızca ayarlardan çözülüyorsa oraya götürür, yoksa konumu ister. */
@Composable
private fun locationStep(
    problem: LocationProblem?,
    actions: PlaceActions,
    label: String,
    icon: ImageVector,
): LocationStep {
    val context = LocalContext.current
    val requestLocation = rememberLocationRequest(actions.onUseLocation, actions.onLocationDenied)
    return when (problem) {
        LocationProblem.PermissionBlocked ->
            LocationStep("Uygulama ayarlarını aç", Icons.Filled.Settings) { context.openAppSettings() }
        LocationProblem.ServiceDisabled ->
            LocationStep("Konum ayarlarını aç", Icons.Filled.Settings) { context.openLocationSettings() }
        else -> LocationStep(label, icon, requestLocation)
    }
}

/**
 * Yer henüz bilinmiyorken yakındaki lokantaların yerinde durur: konumu kullan ya
 * da il/ilçe seç. Konum aranıyorsa bunu, bulunamadıysa nedenini söyler.
 */
@Composable
fun PlacePrompt(state: PlaceState, actions: PlaceActions, modifier: Modifier = Modifier) {
    val isLocating = state is PlaceState.Locating
    val problem = (state as? PlaceState.Failed)?.problem
    val step = locationStep(
        problem,
        actions,
        label = if (problem == null) "Konumumu kullan" else "Tekrar dene",
        icon = Icons.Filled.MyLocation,
    )

    Card(
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier.size(64.dp).clip(CircleShape).background(TerracottaContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = Terracotta, modifier = Modifier.size(30.dp))
                }
                if (isLocating) CircularProgressIndicator(modifier = Modifier.size(64.dp), strokeWidth = 3.dp)
            }
            Text(
                when {
                    isLocating -> "Konumun bulunuyor…"
                    problem != null -> "Konum alınamadı"
                    else -> "Yakınındaki lokantaları bul"
                },
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp).semantics { liveRegion = LiveRegionMode.Polite },
            )
            Text(
                when {
                    isLocating -> "Birkaç saniye sürebilir."
                    problem != null -> problem.message
                    else -> "Uygulama konumunu kaydetmez, hiçbir yere göndermez."
                },
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp, bottom = 14.dp),
            )

            if (!isLocating) {
                Button(onClick = step.onClick, modifier = Modifier.fillMaxWidth()) {
                    ButtonIcon(step.icon)
                    Text(step.label)
                }
            }
            OutlinedButton(
                onClick = actions.onPickPlace,
                // Büyük yazıda düğmeler dokunma payını doldurur; birbirine değmesin.
                modifier = Modifier.fillMaxWidth().padding(top = if (isLargeText()) 8.dp else 0.dp),
            ) {
                ButtonIcon(Icons.Filled.EditLocationAlt)
                Text("İl ve ilçe seç")
            }
        }
    }
}

/** Listenin nereye göre sıralandığını söyler; yeri değiştirmeyi ve yenilemeyi sağlar. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlaceBar(state: PlaceState.Known, actions: PlaceActions, modifier: Modifier = Modifier) {
    val place = state.place
    val step = locationStep(
        state.problem,
        actions,
        label = when {
            state.refreshing -> "Aranıyor…"
            place.isChosen -> "Konumumu kullan"
            else -> "Yenile"
        },
        icon = if (place.isChosen) Icons.Filled.MyLocation else Icons.Filled.Refresh,
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (place.isChosen) Icons.Filled.LocationOn else Icons.Filled.MyLocation,
                contentDescription = null,
                tint = Terracotta,
            )
            Column(modifier = Modifier.padding(start = 10.dp)) {
                Text(
                    if (place.isChosen) "${place.district}, ${place.city}" else "${place.district}, ${place.city} civarı",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    if (place.isChosen) {
                        "Seçtiğin ilçenin merkezine en yakından başlayarak"
                    } else {
                        "Sana en yakından başlayarak. Uzaklıklar yaklaşıktır."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        state.problem?.let { problem ->
            Text(
                problem.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 6.dp).semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = step.onClick, enabled = !state.refreshing) {
                ButtonIcon(step.icon)
                Text(step.label)
            }
            TextButton(onClick = actions.onPickPlace) {
                ButtonIcon(Icons.Filled.EditLocationAlt)
                Text("Yeri değiştir")
            }
        }
    }
}
