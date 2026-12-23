package com.esnaflokantalari.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.esnaflokantalari.app.BuildConfig
import com.esnaflokantalari.app.R
import com.esnaflokantalari.app.data.DataSource
import com.esnaflokantalari.app.data.Dataset
import com.esnaflokantalari.app.data.License
import com.esnaflokantalari.app.ui.components.AppTopBar
import com.esnaflokantalari.app.ui.formatCount
import com.esnaflokantalari.app.ui.formatRelease
import com.esnaflokantalari.app.ui.openLink
import com.esnaflokantalari.app.ui.sendEmail
import com.esnaflokantalari.app.ui.theme.Terracotta

/**
 * Bilgilerin nereden geldiği ve lisanslar. Buradaki kaynak satırları veri
 * lisanslarının şartıdır; kaldırılmamalı.
 */
@Composable
fun AboutScreen(dataset: Dataset?, onBack: () -> Unit, onLicenseClick: (asset: String) -> Unit) {
    val context = LocalContext.current
    val supportEmail = stringResource(R.string.support_email)

    Scaffold(topBar = { AppTopBar("Hakkında", onBack) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Heading("Gurme ${BuildConfig.VERSION_NAME}")
            if (dataset != null) {
                Text(
                    "Türkiye'nin ${dataset.cities.size} ilinden ${dataset.restaurants.size.formatCount()} lokanta. " +
                        "Veri tarihi: ${formatRelease(dataset.release)}.",
                )
            }
            Text(
                "Liste, kullanımına izin verilen açık verilerden derlenir. Adından ne sattığı anlaşılan " +
                    "yerler alınır; oteller, barlar ve büyük fast food zincirleri alınmaz. Uygulama puan " +
                    "vermez, lokantaları uzaklığa göre sıralar. Aramada önce adı uyanlar gelir.",
            )
            Text(
                "Açık veride kapanmış, taşınmış ya da adı değişmiş yerler bulunabilir. Uzaktaki bir yere " +
                    "gitmeden önce aramanı öneririz.",
            )

            Heading("Gizlilik")
            Text(
                "Uygulama internete bağlanmaz ve senden bilgi toplamaz. Yaklaşık konumun yalnızca yakındaki " +
                    "lokantaları sıralamak için telefonunda kullanılır, kaydedilmez. Seçtiğin ilçe, favorilerin " +
                    "ve önerilerin telefonunda durur. Telefonunun yedeklemesi açıksa favorilerin ve önerilerin " +
                    "kendi Google hesabındaki yedeğe de girer.",
            )

            if (supportEmail.isNotBlank()) {
                Heading("İletişim")
                Text("Yanlış bir bilgi gördüysen ya da mekanının listeden çıkarılmasını istiyorsan yaz:")
                Link(supportEmail) { context.sendEmail(supportEmail) }
            }

            Heading("Veri kaynakları")
            dataset?.sources.orEmpty().mapNotNull(DataSource::fromKey).forEach { source ->
                Source(source.label, source.license.label, source.note)
            }
            Source(
                "GeoNames, geonames.org",
                "CC BY 4.0, creativecommons.org/licenses/by/4.0",
                "İlçe adları ve merkez noktaları. Yazımları düzeltilmiştir.",
            )
            Link("Overture Maps kaynak sayfası") { context.openLink("https://docs.overturemaps.org/attribution/") }

            Heading("Lisans metinleri")
            License.entries.forEach { license ->
                license.asset?.let { asset -> Link(license.label) { onLicenseClick(asset) } }
            }
            Link("Foursquare bildirimi") { onLicenseClick(DataSource.FOURSQUARE_NOTICE) }
            Text(
                "Uygulama AndroidX, Jetpack Compose, Kotlin ve Coil ile yazılmıştır (Apache License 2.0).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Heading(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(top = 12.dp).semantics { heading() },
    )
}

@Composable
private fun Link(text: String, onClick: () -> Unit) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = Terracotta,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .wrapContentHeight(),
    )
}

@Composable
private fun Source(name: String, license: String, note: String?) {
    Column {
        Text(name, style = MaterialTheme.typography.titleMedium)
        Text(
            listOfNotNull(license, note).joinToString("\n"),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Uygulamayla dağıtılan lisans metni, olduğu gibi. */
@Composable
fun LicenseScreen(asset: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val paragraphs = remember(asset) {
        context.assets.open(asset).bufferedReader().use { it.readText() }.split("\n\n")
    }
    Scaffold(topBar = { AppTopBar("Lisans", onBack) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(paragraphs) { Text(it.trimEnd(), style = MaterialTheme.typography.bodyMedium) }
        }
    }
}
