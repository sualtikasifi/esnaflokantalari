package com.esnaflokantalari.app.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.esnaflokantalari.app.R
import com.esnaflokantalari.app.data.Suggestion
import com.esnaflokantalari.app.model.FoodCategory
import com.esnaflokantalari.app.ui.components.AppTopBar
import com.esnaflokantalari.app.ui.components.FoodChip
import com.esnaflokantalari.app.ui.components.PrimaryButton
import com.esnaflokantalari.app.ui.components.ScreenMargin
import com.esnaflokantalari.app.ui.components.SectionTitle
import com.esnaflokantalari.app.ui.components.appTextFieldColors
import com.esnaflokantalari.app.ui.components.belowTopBar
import com.esnaflokantalari.app.ui.components.forList
import com.esnaflokantalari.app.ui.components.readableWidth
import com.esnaflokantalari.app.ui.sendToSupport

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SuggestScreen(
    cityName: String,
    suggestions: List<Suggestion>,
    onBack: () -> Unit,
    onSubmit: (name: String, category: String, address: String, note: String) -> Unit,
    onDelete: (String) -> Unit,
    onMarkSent: (String) -> Unit,
) {
    val context = LocalContext.current
    val supportEmail = stringResource(R.string.support_email)

    var name by rememberSaveable { mutableStateOf("") }
    var categoryKeys by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var address by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }

    fun submit() {
        val categories = FoodCategory.entries.filter { it.key in categoryKeys }.joinToString(", ") { it.label }
        onSubmit(name, categories, address, note)
        name = ""
        categoryKeys = emptyList()
        address = ""
        note = ""
        Toast.makeText(context, "Önerin kaydedildi, teşekkürler!", Toast.LENGTH_SHORT).show()
    }

    Scaffold(topBar = { AppTopBar("Lokanta öner", onBack) }) { padding ->
        LazyColumn(
            modifier = Modifier.belowTopBar(padding),
            contentPadding = padding.forList(top = 4.dp, bottom = 32.dp, horizontal = ScreenMargin),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "aciklama") {
                Text(
                    if (supportEmail.isNotBlank()) {
                        "$cityName ilinde bildiğin bir esnaf lokantasını bize bildir. Önerin telefonunda " +
                            "saklanır; gönder düğmesine basınca bize e-postayla iletirsin."
                    } else {
                        "$cityName ilinde bildiğin bir esnaf lokantasını kaydet. Önerin telefonunda " +
                            "saklanır; istersen paylaşabilirsin."
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.readableWidth(),
                )
            }
            item(key = "ad") {
                FormField(name, { name = it }, "Lokantanın adı", KeyboardCapitalization.Words)
            }
            item(key = "turler") {
                Column(Modifier.readableWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ne yeniyor?", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FoodCategory.entries.forEach { category ->
                            val selected = category.key in categoryKeys
                            FoodChip(
                                category,
                                selected,
                                onClick = {
                                    categoryKeys = if (selected) categoryKeys - category.key else categoryKeys + category.key
                                },
                                multiple = true,
                            )
                        }
                    }
                }
            }
            item(key = "adres") {
                FormField(address, { address = it }, "Nerede? (mahalle, cadde)", KeyboardCapitalization.Sentences)
            }
            item(key = "not") {
                FormField(note, { note = it }, "Notun (neyi meşhur?)", KeyboardCapitalization.Sentences, isLast = true)
            }
            item(key = "kaydet") {
                PrimaryButton("Öneriyi kaydet", ::submit, Modifier.readableWidth(), enabled = name.isNotBlank())
            }

            if (suggestions.isNotEmpty()) {
                item(key = "baslik") {
                    SectionTitle(
                        "$cityName için önerilerin (${suggestions.size})",
                        Modifier.readableWidth().padding(top = 12.dp),
                    )
                }
                items(suggestions, key = { it.id }) { suggestion ->
                    SuggestionRow(
                        suggestion = suggestion,
                        sendLabel = if (supportEmail.isNotBlank()) "Bize gönder" else "Paylaş",
                        onDelete = { onDelete(suggestion.id) },
                        onSend = {
                            if (context.sendSuggestion(suggestion)) onMarkSent(suggestion.id)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun FormField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    capitalization: KeyboardCapitalization,
    isLast: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        minLines = if (isLast) 3 else 1,
        shape = MaterialTheme.shapes.medium,
        colors = appTextFieldColors(),
        keyboardOptions = KeyboardOptions(
            capitalization = capitalization,
            imeAction = if (isLast) ImeAction.Default else ImeAction.Next,
        ),
        modifier = Modifier.readableWidth(),
    )
}

@Composable
private fun SuggestionRow(suggestion: Suggestion, sendLabel: String, onDelete: () -> Unit, onSend: () -> Unit) {
    Row(
        modifier = Modifier
            .readableWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surface)
            .padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(suggestion.name, style = MaterialTheme.typography.titleMedium)
            val details = listOf(suggestion.category, suggestion.address).filter { it.isNotBlank() }.joinToString(" · ")
            if (details.isNotBlank()) {
                Text(
                    details,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (suggestion.sent) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        "Gönderildi",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }
        IconButton(onClick = onSend) {
            Icon(
                Icons.AutoMirrored.Rounded.Send,
                contentDescription = sendLabel,
                tint = MaterialTheme.colorScheme.secondary,
            )
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Sil")
        }
    }
}

private fun Context.sendSuggestion(suggestion: Suggestion): Boolean = sendToSupport(
    subject = "Lokanta önerisi: ${suggestion.name} (${suggestion.city})",
    body = buildString {
        appendLine("Yeni lokanta önerisi")
        appendLine("Şehir: ${suggestion.city}")
        appendLine("Ad: ${suggestion.name}")
        if (suggestion.category.isNotBlank()) appendLine("Kategori: ${suggestion.category}")
        if (suggestion.address.isNotBlank()) appendLine("Adres: ${suggestion.address}")
        if (suggestion.note.isNotBlank()) appendLine("Not: ${suggestion.note}")
    },
)
