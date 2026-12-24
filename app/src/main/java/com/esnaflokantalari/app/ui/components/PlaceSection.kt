package com.esnaflokantalari.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.esnaflokantalari.app.model.Place
import com.esnaflokantalari.app.ui.LocationProblem
import com.esnaflokantalari.app.ui.PlaceState
import com.esnaflokantalari.app.ui.openAppSettings
import com.esnaflokantalari.app.ui.openLocationSettings
import com.esnaflokantalari.app.ui.theme.SignColor

/** Yer bilgisini isteyen ekranların ViewModel'e ilettikleri. */
class PlaceActions(
    val onUseLocation: () -> Unit,
    val onLocationDenied: (canAskAgain: Boolean) -> Unit,
    val onPickPlace: () -> Unit,
)

private class LocationStep(val label: String, val icon: ImageVector, val onClick: () -> Unit)

/** Konum düğmesi: sorun yalnızca ayarlardan çözülüyorsa oraya götürür, yoksa konumu ister. */
@Composable
private fun locationStep(problem: LocationProblem?, actions: PlaceActions): LocationStep {
    val context = LocalContext.current
    val requestLocation = rememberLocationRequest(actions.onUseLocation, actions.onLocationDenied)
    return when (problem) {
        null -> LocationStep("Konumumu kullan", Icons.Rounded.MyLocation, requestLocation)
        LocationProblem.PermissionBlocked ->
            LocationStep("Uygulama ayarlarını aç", Icons.Rounded.Settings) { context.openAppSettings() }
        LocationProblem.ServiceDisabled ->
            LocationStep("Konum ayarlarını aç", Icons.Rounded.Settings) { context.openLocationSettings() }
        else -> LocationStep("Tekrar dene", Icons.Rounded.Refresh, requestLocation)
    }
}

/**
 * Yer henüz bilinmiyorken lokantaların yerinde duran büyük tabela: konumu kullan ya
 * da il/ilçe seç. Konum aranıyorsa bunu, bulunamadıysa nedenini söyler.
 */
@Composable
fun PlacePrompt(state: PlaceState, actions: PlaceActions, modifier: Modifier = Modifier) {
    val color = SignColor.Blue
    val isLocating = state is PlaceState.Locating
    val problem = (state as? PlaceState.Failed)?.problem
    val step = locationStep(problem, actions)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .sign(color, corner = 22.dp, rim = 7.dp, line = 2.dp)
            .padding(horizontal = 26.dp, vertical = 26.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SignTitle(
            when {
                isLocating -> "Konumun bulunuyor"
                problem != null -> "Konum alınamadı"
                else -> "Yakınındaki lokantayı bul"
            },
            color.content,
            maxSize = 40,
            maxLines = 3,
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        Text(
            when {
                isLocating -> "Birkaç saniye sürebilir."
                problem != null -> problem.message
                else -> "Kebapçı, çorbacı, pideci, ev yemeği… 81 ilin lokantaları telefonunda, internet gerekmez."
            },
            style = MaterialTheme.typography.bodyLarge,
            color = color.content,
        )

        Column(modifier = Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (isLocating) {
                CircularProgressIndicator(color = color.content, strokeWidth = 3.dp, modifier = Modifier.size(40.dp))
            } else {
                Button(
                    onClick = step.onClick,
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(containerColor = color.content, contentColor = color.background),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                ) {
                    Icon(step.icon, contentDescription = null, modifier = Modifier.padding(end = 10.dp).size(22.dp))
                    Text(step.label, textAlign = TextAlign.Center)
                }
            }
            SignOutlineButton("İl ve ilçe seç", Icons.Rounded.Map, color.content, actions.onPickPlace)
        }

        if (state is PlaceState.Unknown) {
            Text(
                "Konumun telefonundan çıkmaz, kaydedilmez.",
                style = MaterialTheme.typography.bodyMedium,
                color = color.content,
            )
        }
    }
}

@Composable
private fun SignOutlineButton(text: String, icon: ImageVector, color: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .border(1.5.dp, color, MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 54.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = color)
    }
}

/** Listenin nereye göre sıralandığını gösteren mavi yer tabelası; dokununca yer değiştirilir. */
@Composable
fun PlaceSign(state: PlaceState.Known, onChange: () -> Unit, modifier: Modifier = Modifier) {
    val color = SignColor.Blue
    val place = state.place
    val name: @Composable (Modifier) -> Unit = {
        Column(it, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SignTitle(place.signName(), color.content, maxSize = 38, maxLines = if (isLargeText()) 2 else 1)
            Text(
                when {
                    state.refreshing -> "Konumun yenileniyor…"
                    place.isChosen -> "${place.signDetail()} · ilçe merkezine göre"
                    else -> "${place.signDetail()} · yaklaşık konumuna göre"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = color.content,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
    val frame = modifier
        .fillMaxWidth()
        .sign(color, corner = 18.dp, rim = 5.dp, line = 2.dp)
        .clickable(onClickLabel = "Yeri değiştir", role = Role.Button, onClick = onChange)
        .padding(start = 20.dp, end = 18.dp, top = 15.dp, bottom = 15.dp)

    if (isLargeText()) {
        Column(frame, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            name(Modifier.fillMaxWidth())
            ChangeLabel(color)
        }
    } else {
        Row(frame, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            name(Modifier.weight(1f))
            ChangeLabel(color)
        }
    }
}

/** Dokunulan yer tabelanın tamamı; bu yalnızca dokunulabildiğini gösterir. */
@Composable
private fun ChangeLabel(color: SignColor) {
    Text(
        "Değiştir",
        style = MaterialTheme.typography.labelMedium,
        color = color.background,
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .background(color.content)
            .padding(horizontal = 13.dp, vertical = 10.dp),
    )
}

/** "Merkez" onlarca ilde var; tabelada tek başına bir yeri anlatmaz. */
private fun Place.signName(): String = if (district == "Merkez") city else district
private fun Place.signDetail(): String = if (district == "Merkez") "Merkez" else city

/** Son konum denemesi başarısız olduysa nedeni ve çözümü; liste önceki yere göre durur. */
@Composable
fun PlaceProblem(problem: LocationProblem, actions: PlaceActions, modifier: Modifier = Modifier) {
    val step = locationStep(problem, actions)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Rounded.LocationOff, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            Text(problem.message, modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite })
        }
        SecondaryButton(step.label, step.onClick, Modifier.fillMaxWidth(), step.icon)
    }
}
