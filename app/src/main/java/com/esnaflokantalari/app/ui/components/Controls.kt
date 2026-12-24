package com.esnaflokantalari.app.ui.components

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import com.esnaflokantalari.app.location.LocationHelper
import com.esnaflokantalari.app.model.FoodCategory

/** Ekranın iki yanındaki ortak boşluk. */
val ScreenMargin = 16.dp

private val ControlHeight = 54.dp

/** Yan yana duran düğmelerin alt alta geçmesi gereken yazı boyutu. */
@Composable
fun isLargeText(): Boolean = LocalDensity.current.fontScale >= 1.3f

/** Tablette ve yan çevrilmiş telefonda içerik boydan boya uzamasın, ortada dursun. */
fun Modifier.readableWidth(max: Dp = 640.dp): Modifier =
    fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = max).fillMaxWidth()

/** Üst çubuğun altından ekranın sonuna kadar: kayan satırlar gezinme çubuğunun üstünde kesilmez. */
fun Modifier.belowTopBar(padding: PaddingValues): Modifier =
    fillMaxSize().padding(top = padding.calculateTopPadding())

/** [belowTopBar] içindeki listenin payı: sonuncu satır gezinme çubuğunun altında kalmaz. */
fun PaddingValues.forList(top: Dp = 0.dp, bottom: Dp = 24.dp, horizontal: Dp = 0.dp) =
    PaddingValues(start = horizontal, end = horizontal, top = top, bottom = bottom + calculateBottomPadding())

/**
 * Üst çubuk; sayfayla aynı renktedir. Adı hemen altta büyükçe yazan ekranlarda [showTitle]
 * o yazı kayıp gözden çıkınca true olur.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    showTitle: Boolean = true,
    actions: @Composable () -> Unit = {},
) {
    TopAppBar(
        title = {
            AnimatedVisibility(showTitle, enter = fadeIn(), exit = fadeOut()) {
                Text(
                    title,
                    style = if (onBack == null) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
            }
        },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                }
            }
        },
        actions = { actions() },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            scrolledContainerColor = MaterialTheme.colorScheme.background,
        ),
    )
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleLarge, modifier = modifier.semantics { heading() })
}

// --- Düğmeler ---

/** Ekrandaki asıl iş. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        contentPadding = ButtonPadding,
        modifier = modifier.heightIn(min = ControlHeight),
    ) {
        if (icon != null) ButtonIcon(icon)
        Text(text, textAlign = TextAlign.Center)
    }
}

/** Başka bir uygulamayı açan düğmenin sonunda [opens] simgesi durur; adı ekran okuyucu içindir. */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
    opens: String? = null,
) {
    OutlinedButton(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        contentPadding = ButtonPadding,
        modifier = modifier.heightIn(min = ControlHeight),
    ) {
        if (icon != null) ButtonIcon(icon, iconTint)
        Text(text, textAlign = TextAlign.Center, modifier = Modifier.weight(1f, fill = false))
        if (opens != null) {
            Icon(
                Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = opens,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 10.dp).size(18.dp),
            )
        }
    }
}

private val ButtonPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)

/** Yazılı düğmenin başındaki simge; anlamı yazıda olduğu için okunmaz. */
@Composable
private fun ButtonIcon(icon: ImageVector, tint: Color = LocalContentColor.current) {
    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.padding(end = 10.dp).size(22.dp))
}

/** İki düğme yan yana; yazı büyükse alt alta. Yazısı uzun olan [first]'e daha çok yer ayrılır. */
@Composable
fun ButtonPair(modifier: Modifier = Modifier, first: @Composable (Modifier) -> Unit, second: @Composable (Modifier) -> Unit) {
    if (isLargeText()) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            first(Modifier.fillMaxWidth())
            second(Modifier.fillMaxWidth())
        }
    } else {
        // Birinin yazısı iki satıra bölünürse öteki de onunla aynı boyda olur.
        Row(modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            first(Modifier.weight(1.35f).fillMaxHeight())
            second(Modifier.weight(1f).fillMaxHeight())
        }
    }
}

// --- Yemek türü seçimi ---

/** Yemek türü düğmesi; seçilince kendi tabelasının rengini alır. [category] null ise "Tümü". */
@Composable
fun FoodChip(
    category: FoodCategory?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** Birden fazlası seçilebiliyorsa. */
    multiple: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val background = if (!selected) colors.surface else category?.signColor?.background ?: colors.primary
    val content = if (!selected) colors.onSurface else category?.signColor?.content ?: colors.onPrimary

    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(background)
            .border(1.dp, if (selected) background else colors.outlineVariant, MaterialTheme.shapes.medium)
            .then(
                if (multiple) {
                    Modifier.toggleable(selected, role = Role.Checkbox, onValueChange = { onClick() })
                } else {
                    Modifier.selectable(selected, role = Role.RadioButton, onClick = onClick)
                },
            )
            .heightIn(min = 48.dp)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (category != null) FoodGlyph(category, content, 26.dp)
        Text(category?.shortLabel ?: "Tümü", style = MaterialTheme.typography.labelMedium, color = content)
    }
}

// --- Arama ---

/** Arama ekranını açan, yazı alanı görünümlü düğme. */
@Composable
fun SearchButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = ControlHeight)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, contentDescription = null)
        Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun SearchField(
    query: String,
    onChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    focusOnOpen: Boolean = false,
) {
    val focusRequester = remember { FocusRequester() }
    // Yalnızca ekran ilk açılırken: bir sonuçtan geri dönünce klavye listenin üstünü kapatmasın.
    var shouldFocus by rememberSaveable { mutableStateOf(focusOnOpen) }
    LaunchedEffect(Unit) {
        if (shouldFocus) {
            shouldFocus = false
            focusRequester.requestFocus()
        }
    }

    OutlinedTextField(
        value = query,
        onValueChange = onChange,
        placeholder = { Text(hint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onChange("") }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Temizle")
                }
            }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        colors = appTextFieldColors(),
        modifier = modifier.fillMaxWidth().focusRequester(focusRequester),
    )
}

@Composable
fun NoResults(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(32.dp),
    )
}

/** Yazı alanları sayfa zemininden ayrılsın. */
@Composable
fun appTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
)

// --- Konum izni ---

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
