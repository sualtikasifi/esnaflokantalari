package com.esnaflokantalari.app.ui.components

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import com.esnaflokantalari.app.location.LocationHelper
import com.esnaflokantalari.app.ui.theme.ChipBackground
import com.esnaflokantalari.app.ui.theme.TerracottaContainer

/** Yan yana duran düğme ve kartların alt alta geçmesi gereken yazı boyutu. */
@Composable
fun isLargeText(): Boolean = LocalDensity.current.fontScale >= 1.3f

/** Üst çubuk. Uzun başlık taşmak yerine üç noktayla biter. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(title: String, onBack: (() -> Unit)? = null, actions: @Composable () -> Unit = {}) {
    TopAppBar(
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                }
            }
        },
        actions = { actions() },
    )
}

/**
 * Yuvarlak düğme. En az 48 dp yüksektir, yazı büyüdükçe büyür. [selected] yalnızca
 * "biri seçili" gruplarda verilir; ekran okuyucu da seçili olup olmadığını söyler.
 */
@Composable
fun Pill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean? = null,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(if (selected == true) TerracottaContainer else ChipBackground)
            .then(
                if (selected != null) {
                    Modifier.selectable(selected, role = Role.RadioButton, onClick = onClick)
                } else {
                    Modifier.clickable(role = Role.Button, onClick = onClick)
                },
            )
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
        trailing()
    }
}

/**
 * Konumu kullanan düğmelerin ortak davranışı: izin varsa [onGranted] hemen
 * çağrılır, yoksa önce yaklaşık konum izni istenir. Dönen fonksiyon düğmenin
 * `onClick`'ine verilir.
 */
@Composable
fun rememberLocationRequest(onGranted: () -> Unit, onDenied: (canAskAgain: Boolean) -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) onGranted() else onDenied(context.canAskForLocation())
    }
    return {
        if (LocationHelper.hasPermission(context)) onGranted() else launcher.launch(LocationHelper.PERMISSION)
    }
}

/** Android iki retten sonra izin penceresini bir daha açmaz; o zaman tek yol uygulama ayarlarıdır. */
private fun Context.canAskForLocation(): Boolean {
    val activity = generateSequence(this) { (it as? ContextWrapper)?.baseContext }
        .firstNotNullOfOrNull { it as? ComponentActivity }
        ?: return true
    return ActivityCompat.shouldShowRequestPermissionRationale(activity, LocationHelper.PERMISSION)
}
