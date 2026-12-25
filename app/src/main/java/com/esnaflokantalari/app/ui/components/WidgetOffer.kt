package com.esnaflokantalari.app.ui.components

import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.esnaflokantalari.app.widget.NearestWidget

private const val PREFERENCES = "offers"
private const val DISMISSED_KEY = "widget_dismissed"

/**
 * Widget eklemeyi çoğu kişi bilmez; telefon destekliyorsa tek dokunuşla eklenir.
 * Widget eklenmişse ya da "Gerek yok" denmişse bir daha gösterilmez.
 */
@Composable
fun WidgetOffer(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var visible by remember { mutableStateOf(context.canOfferWidget()) }

    // Ekleme penceresinden dönünce kart kaybolsun.
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) visible = context.canOfferWidget()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    if (!visible) return

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(start = 16.dp, top = 12.dp, end = 8.dp, bottom = 4.dp)) {
            Text("En yakın 3 lokanta ana ekranında dursun", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
            ) {
                TextButton(
                    onClick = {
                        context.offers().edit().putBoolean(DISMISSED_KEY, true).apply()
                        visible = false
                    },
                ) { Text("Gerek yok", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                TextButton(onClick = { context.pinWidget() }) {
                    Text("Ana ekrana ekle", color = MaterialTheme.colorScheme.secondary)
                }
            }
        }
    }
}

private fun Context.offers() = getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

private fun Context.canOfferWidget(): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        !offers().getBoolean(DISMISSED_KEY, false) &&
        AppWidgetManager.getInstance(this)?.isRequestPinAppWidgetSupported == true &&
        !NearestWidget.isAdded(this)

private fun Context.pinWidget() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        AppWidgetManager.getInstance(this)?.requestPinAppWidget(NearestWidget.component(this), null, null)
    }
}
