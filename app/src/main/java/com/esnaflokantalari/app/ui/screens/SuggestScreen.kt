package com.esnaflokantalari.app.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.esnaflokantalari.app.R
import com.esnaflokantalari.app.data.Suggestion
import com.esnaflokantalari.app.ui.components.AppTopBar
import com.esnaflokantalari.app.ui.sendEmail
import com.esnaflokantalari.app.ui.theme.Terracotta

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
    var category by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }

    val canSubmit = name.isNotBlank()

    Scaffold(
        topBar = {
            AppTopBar("Lokanta öner", onBack)
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    if (supportEmail.isNotBlank()) {
                        "$cityName ilinde bildiğin bir esnaf lokantasını bize bildir. Önerin telefonunda " +
                            "saklanır; gönder düğmesine basınca bize e-postayla iletirsin."
                    } else {
                        "$cityName ilinde bildiğin bir esnaf lokantasını kaydet. Önerin telefonunda " +
                            "saklanır; istersen paylaşabilirsin."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Lokantanın adı *") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Ne yeniyor? (Kebap, Sulu Yemek, Çorba...)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Nerede? (mahalle, cadde)") },
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Notun (neyi meşhur?)") },
                    minLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item {
                Button(
                    onClick = {
                        onSubmit(name, category, address, note)
                        name = ""
                        category = ""
                        address = ""
                        note = ""
                        Toast.makeText(context, "Önerin kaydedildi, teşekkürler!", Toast.LENGTH_SHORT).show()
                    },
                    enabled = canSubmit,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Öneriyi Kaydet")
                }
            }

            if (suggestions.isNotEmpty()) {
                item {
                    Text(
                        "$cityName için önerilerin (${suggestions.size})",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
                items(suggestions, key = { it.id }) { suggestion ->
                    SuggestionRow(
                        suggestion = suggestion,
                        sendLabel = if (supportEmail.isNotBlank()) "Bize gönder" else "Paylaş",
                        onDelete = { onDelete(suggestion.id) },
                        onSend = {
                            if (context.sendSuggestion(suggestion, supportEmail)) onMarkSent(suggestion.id)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SuggestionRow(suggestion: Suggestion, sendLabel: String, onDelete: () -> Unit, onSend: () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(suggestion.name, style = MaterialTheme.typography.titleMedium)
                val details = listOfNotNull(
                    suggestion.category.takeIf { it.isNotBlank() },
                    suggestion.address.takeIf { it.isNotBlank() },
                ).joinToString(" · ")
                if (details.isNotBlank()) {
                    Text(
                        details,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (suggestion.sent) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 4.dp),
                    ) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = null,
                            tint = Terracotta,
                            modifier = Modifier.padding(end = 4.dp),
                        )
                        Text(
                            "Gönderildi",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Terracotta,
                        )
                    }
                }
            }
            IconButton(onClick = onSend) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = sendLabel, tint = Terracotta)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Sil")
            }
        }
    }
}

/**
 * Öneriyi destek adresine e-postayla iletir; adres tanımlı değilse paylaşım menüsünü
 * açar. Sunucu maliyeti olmaması için bilinçli olarak telefonun uygulamaları kullanılıyor.
 */
private fun Context.sendSuggestion(suggestion: Suggestion, supportEmail: String): Boolean {
    val subject = "Lokanta önerisi: ${suggestion.name} (${suggestion.city})"
    val body = buildString {
        appendLine("Yeni lokanta önerisi")
        appendLine("Şehir: ${suggestion.city}")
        appendLine("Ad: ${suggestion.name}")
        if (suggestion.category.isNotBlank()) appendLine("Kategori: ${suggestion.category}")
        if (suggestion.address.isNotBlank()) appendLine("Adres: ${suggestion.address}")
        if (suggestion.note.isNotBlank()) appendLine("Not: ${suggestion.note}")
    }
    if (supportEmail.isNotBlank()) return sendEmail(supportEmail, subject, body)

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
    }
    return try {
        startActivity(Intent.createChooser(intent, "Öneriyi gönder"))
        true
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(this, "Gönderim için uygulama bulunamadı.", Toast.LENGTH_SHORT).show()
        false
    }
}
