package com.esnaflokantalari.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.esnaflokantalari.app.BuildConfig
import com.esnaflokantalari.app.R
import com.esnaflokantalari.app.data.DataSource
import com.esnaflokantalari.app.data.Dataset
import com.esnaflokantalari.app.data.License
import com.esnaflokantalari.app.ui.components.AppTopBar
import com.esnaflokantalari.app.ui.components.BrandMark
import com.esnaflokantalari.app.ui.components.ScreenMargin
import com.esnaflokantalari.app.ui.components.SectionTitle
import com.esnaflokantalari.app.ui.components.SignTitle
import com.esnaflokantalari.app.ui.components.belowTopBar
import com.esnaflokantalari.app.ui.components.forList
import com.esnaflokantalari.app.ui.components.readableWidth
import com.esnaflokantalari.app.ui.components.sign
import com.esnaflokantalari.app.ui.formatCount
import com.esnaflokantalari.app.ui.formatRelease
import com.esnaflokantalari.app.ui.openLink
import com.esnaflokantalari.app.ui.sendEmail
import com.esnaflokantalari.app.ui.theme.SignColor

/** Yazı tipinin lisansı; metniyle birlikte dağıtılması şarttır. */
private const val FONT_LICENSE = "licenses/ofl-1.1-barlow.txt"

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
            modifier = Modifier
                .belowTopBar(padding)
                .verticalScroll(rememberScrollState())
                .readableWidth()
                .padding(padding.forList(top = 4.dp, bottom = 32.dp, horizontal = ScreenMargin)),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AppSign(dataset)

            Section("Liste") {
                Text(
                    "Lokantalar, kullanımına izin verilen açık verilerden derlenir. Adından ne sattığı anlaşılan " +
                        "yerler alınır; oteller, barlar ve büyük fast food zincirleri alınmaz. Uygulama puan " +
                        "vermez, lokantaları uzaklığa göre sıralar. Aramada önce adı uyanlar gelir.",
                )
                Text(
                    "Açık veride kapanmış, taşınmış ya da adı değişmiş yerler bulunabilir. Uzaktaki bir yere " +
                        "gitmeden önce aramanı öneririz.",
                )
            }

            Section("Gizlilik") {
                Text(
                    "Uygulama internete bağlanmaz ve senden bilgi toplamaz. Yaklaşık konumun yalnızca yakındaki " +
                        "lokantaları sıralamak için telefonunda kullanılır. Ana ekrana widget eklersen, gösterdiği " +
                        "ilçe ve lokantalar widget'ı kaldırana kadar telefonunda saklanır. Seçtiğin ilçe, favorilerin " +
                        "ve önerilerin de telefonunda durur. Telefonunun yedeklemesi açıksa favorilerin ve önerilerin " +
                        "kendi Google hesabındaki yedeğe de girer.",
                )
            }

            if (supportEmail.isNotBlank()) {
                Section("İletişim") {
                    Text("Yanlış bir bilgi gördüysen ya da mekanının listeden çıkarılmasını istiyorsan yaz:")
                    Link(supportEmail) { context.sendEmail(supportEmail) }
                }
            }

            Section("Veri kaynakları") {
                dataset?.sources.orEmpty().mapNotNull(DataSource::fromKey).forEach { source ->
                    Source(source.label, source.license.label, source.note)
                }
                Source(
                    "GeoNames, geonames.org",
                    "CC BY 4.0, creativecommons.org/licenses/by/4.0",
                    "İlçe adları ve merkez noktaları. Yazımları düzeltilmiştir.",
                )
                Link("Overture Maps kaynak sayfası") { context.openLink("https://docs.overturemaps.org/attribution/") }
            }

            Section("Lisans metinleri") {
                License.entries.forEach { license ->
                    license.asset?.let { asset -> Link(license.label) { onLicenseClick(asset) } }
                }
                Link("Foursquare bildirimi") { onLicenseClick(DataSource.FOURSQUARE_NOTICE) }
                Link("Barlow yazı tipi: SIL Open Font License 1.1") { onLicenseClick(FONT_LICENSE) }
                Text(
                    "Uygulama AndroidX, Jetpack Compose ve Kotlin ile yazılmıştır (Apache License 2.0).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun AppSign(dataset: Dataset?) {
    val color = SignColor.Red
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .sign(color, corner = 18.dp, rim = 5.dp, line = 2.dp)
            .padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BrandMark(46.dp, color.content)
            SignTitle("Gurme", color.content, maxSize = 44, maxLines = 1)
        }
        if (dataset != null) {
            Text(
                "${dataset.cities.size} ilden ${dataset.restaurants.size.formatCount()} lokanta",
                style = MaterialTheme.typography.labelLarge,
                color = color.content,
            )
        }
        Text(
            listOfNotNull("Sürüm ${BuildConfig.VERSION_NAME}", dataset?.let { "veri: ${formatRelease(it.release)}" })
                .joinToString(", "),
            style = MaterialTheme.typography.bodyMedium,
            color = color.content,
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surface)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SectionTitle(title)
        content()
    }
}

@Composable
private fun Link(text: String, onClick: () -> Unit) {
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = 52.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f).padding(vertical = 8.dp),
            )
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}

@Composable
private fun Source(name: String, license: String, note: String?) {
    Column {
        Text(name, style = MaterialTheme.typography.labelLarge)
        Text(
            listOfNotNull(license, note).joinToString("\n"),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Lisans dosyaları sabit genişliğe göre bölünmüştür; telefonda cümleler satır ortasında kesilmesin. */
private fun String.unwrapped(): String = buildString {
    var previous = ""
    for (line in this@unwrapped.trimEnd().lines()) {
        if (previous.length >= 55 && previous.any(Char::isLetter)) {
            append(' ').append(line.trimStart())
        } else {
            if (previous.isNotEmpty()) append('\n')
            append(line)
        }
        previous = line
    }
}

/** Uygulamayla dağıtılan lisans metni. */
@Composable
fun LicenseScreen(asset: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val paragraphs = remember(asset) {
        context.assets.open(asset).bufferedReader().use { it.readText() }.split("\n\n").map { it.unwrapped() }
    }
    Scaffold(topBar = { AppTopBar("Lisans", onBack) }) { padding ->
        SelectionContainer {
            LazyColumn(
                modifier = Modifier.belowTopBar(padding),
                contentPadding = padding.forList(top = 8.dp, bottom = 32.dp, horizontal = ScreenMargin),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(paragraphs) {
                    Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.readableWidth())
                }
            }
        }
    }
}
