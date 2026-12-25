package com.esnaflokantalari.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.esnaflokantalari.app.MainActivity
import com.esnaflokantalari.app.R
import com.esnaflokantalari.app.data.ChosenPlaceStore
import com.esnaflokantalari.app.data.RestaurantRepository
import com.esnaflokantalari.app.data.Surroundings
import com.esnaflokantalari.app.model.FoodCategory
import com.esnaflokantalari.app.ui.directionsUrl
import com.esnaflokantalari.app.ui.formatShort
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private const val PREFERENCES = "widget"
private const val SNAPSHOT_KEY = "snapshot"
private const val COUNT = 3
private const val MAX_FONT_SCALE = 1.3f

/** Ana ekrandaki "En yakın 3 lokanta". */
class NearestWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val saved = load(context)
        render(context, manager, ids, saved)
        if (saved != null) return

        // Elle ilçe seçilmişse widget, uygulama açılmadan da dolabilir.
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val (city, district) = ChosenPlaceStore(context).get() ?: return@launch
                val dataset = RestaurantRepository { context.assets.open(RestaurantRepository.FILE_NAME) }.dataset()
                val place = dataset.placeAt(city, district) ?: return@launch
                refresh(context, dataset.surroundings(place))
            } finally {
                pending.finish()
            }
        }
    }

    /** Son widget kaldırıldı; yerle ilgili hiçbir şey telefonda kalmasın. */
    override fun onDisabled(context: Context) = forget(context)

    companion object {
        fun component(context: Context) = ComponentName(context, NearestWidget::class.java)

        fun isAdded(context: Context): Boolean =
            AppWidgetManager.getInstance(context)?.getAppWidgetIds(component(context))?.isNotEmpty() == true

        /** Yer her bulunduğunda çağrılır. Widget eklenmemişse hiçbir şey kaydedilmez. */
        fun refresh(context: Context, surroundings: Surroundings) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(component(context))
            if (ids.isEmpty()) return forget(context)

            val place = surroundings.place
            val snapshot = WidgetSnapshot(
                district = if (place.district == "Merkez") place.city else place.district,
                isChosen = place.isChosen,
                savedAt = System.currentTimeMillis(),
                entries = surroundings.nearest(COUNT).map {
                    WidgetSnapshot.Entry(it.id, it.name, it.mainCategory, it.distance?.formatShort().orEmpty(), it.location)
                },
            )
            preferences(context).edit().putString(SNAPSHOT_KEY, snapshot.encode()).apply()
            render(context, manager, ids, snapshot)
        }

        private fun preferences(context: Context) = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

        private fun load(context: Context): WidgetSnapshot? =
            preferences(context).getString(SNAPSHOT_KEY, null)?.let(WidgetSnapshot::decode)

        private fun forget(context: Context) = preferences(context).edit().remove(SNAPSHOT_KEY).apply()

        private fun render(context: Context, manager: AppWidgetManager, ids: IntArray, snapshot: WidgetSnapshot?) {
            manager.updateAppWidget(ids, views(context, snapshot))
        }

        internal fun views(context: Context, snapshot: WidgetSnapshot?): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_nearest)
            val entries = snapshot?.entries.orEmpty()

            // Widget'ın yüksekliği sabit: çok büyük yazı ayarında satırlar kesilmesin diye büyüme sınırlanır.
            val scale = context.resources.configuration.fontScale.coerceAtMost(MAX_FONT_SCALE)
            fun size(id: Int, sp: Float) = views.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_DIP, sp * scale)
            size(R.id.widget_title_text, 17f)
            size(R.id.widget_place, 13f)
            ROWS.forEach {
                size(it.name, 15f)
                size(it.detail, 13f)
            }

            views.setTextViewText(
                R.id.widget_place,
                when {
                    snapshot == null -> ""
                    snapshot.isChosen -> "${snapshot.district} merkezine göre"
                    else -> "${snapshot.district} · konum: " +
                        SimpleDateFormat("d MMM HH:mm", Locale.forLanguageTag("tr-TR")).format(Date(snapshot.savedAt))
                },
            )
            views.setViewVisibility(R.id.widget_place, if (snapshot == null) View.GONE else View.VISIBLE)
            views.setViewVisibility(R.id.widget_empty, if (entries.isEmpty()) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.widget_rows, if (entries.isEmpty()) View.GONE else View.VISIBLE)
            views.setOnClickPendingIntent(R.id.widget_header, openApp(context, null))
            views.setOnClickPendingIntent(R.id.widget_empty, openApp(context, null))

            ROWS.forEachIndexed { index, row ->
                val entry = entries.getOrNull(index)
                views.setViewVisibility(row.root, if (entry == null) View.INVISIBLE else View.VISIBLE)
                if (entry == null) return@forEachIndexed

                val (tile, glyph, tint) = entry.category.look()
                views.setImageViewResource(row.tile, glyph)
                views.setInt(row.tile, "setBackgroundResource", tile)
                views.setInt(row.tile, "setColorFilter", context.getColor(tint))
                views.setTextViewText(row.name, entry.name)
                views.setTextViewText(row.detail, "${entry.distance} · ${entry.category.shortLabel}")
                views.setContentDescription(row.directions, "Yol tarifi: ${entry.name}")
                views.setOnClickPendingIntent(row.root, openApp(context, entry.id))
                views.setOnClickPendingIntent(row.directions, directions(context, entry))
            }
            return views
        }

        private class Row(val root: Int, val tile: Int, val name: Int, val detail: Int, val directions: Int)

        private val ROWS = listOf(
            Row(R.id.widget_row1, R.id.widget_tile1, R.id.widget_name1, R.id.widget_detail1, R.id.widget_directions1),
            Row(R.id.widget_row2, R.id.widget_tile2, R.id.widget_name2, R.id.widget_detail2, R.id.widget_directions2),
            Row(R.id.widget_row3, R.id.widget_tile3, R.id.widget_name3, R.id.widget_detail3, R.id.widget_directions3),
        )

        /** (tabela zemini, yemek çizimi, çizim rengi) */
        private fun FoodCategory.look(): Triple<Int, Int, Int> {
            val red = R.drawable.widget_tile_red to R.color.widget_on_sign
            val green = R.drawable.widget_tile_green to R.color.widget_on_sign
            val yellow = R.drawable.widget_tile_yellow to R.color.widget_on_yellow
            val blue = R.drawable.widget_tile_blue to R.color.widget_on_sign
            val (glyph, sign) = when (this) {
                FoodCategory.Lokanta -> R.drawable.ic_food_lokanta to green
                FoodCategory.Corba -> R.drawable.ic_food_corba to green
                FoodCategory.Kebap -> R.drawable.ic_food_kebap to red
                FoodCategory.Doner -> R.drawable.ic_food_doner to red
                FoodCategory.Kofte -> R.drawable.ic_food_kofte to red
                FoodCategory.Pide -> R.drawable.ic_food_pide to yellow
                FoodCategory.Kahvalti -> R.drawable.ic_food_kahvalti to yellow
                FoodCategory.Manti -> R.drawable.ic_food_manti to yellow
                FoodCategory.Balik -> R.drawable.ic_food_balik to blue
            }
            return Triple(sign.first, glyph, sign.second)
        }

        private fun openApp(context: Context, restaurantId: String?): PendingIntent {
            val intent = Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                // Adres her satırda farklı olsun; yoksa satırlar aynı niyeti paylaşır.
                .setData(Uri.parse("gurme://lokanta/" + Uri.encode(restaurantId.orEmpty())))
            return PendingIntent.getActivity(context, 0, intent, FLAGS)
        }

        private fun directions(context: Context, entry: WidgetSnapshot.Entry): PendingIntent {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(directionsUrl(entry.location)))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return PendingIntent.getActivity(context, 1, intent, FLAGS)
        }

        private val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    }
}
