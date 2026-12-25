package com.esnaflokantalari.app.widget

import com.esnaflokantalari.app.model.FoodCategory
import com.esnaflokantalari.app.model.GeoPoint

/**
 * Widget'ın gösterdiği son liste. Widget kendi başına konum okumaz (arka planda
 * konum izni istenmez); uygulama her yer bulduğunda bu özeti yazar.
 */
data class WidgetSnapshot(
    val district: String,
    /** Elle seçilen ilçe mi, cihazın konumu mu? */
    val isChosen: Boolean,
    /** Listenin hazırlandığı an; konumdan geldiyse ne kadar eski olduğu görülsün. */
    val savedAt: Long,
    val entries: List<Entry>,
) {
    data class Entry(
        val id: String,
        val name: String,
        val category: FoodCategory,
        val distance: String,
        val location: GeoPoint,
    )

    /** Alanlar sekmeyle ayrılır: ilk satır yer, sonrakiler lokantalar. */
    fun encode(): String = buildList {
        add(listOf(district, if (isChosen) "1" else "0", savedAt.toString()))
        entries.forEach {
            add(listOf(it.id, it.name, it.category.key, it.distance, it.location.latitude.toString(), it.location.longitude.toString()))
        }
    }.joinToString("\n") { fields -> fields.joinToString("\t") { it.replace('\t', ' ').replace('\n', ' ') } }

    companion object {
        /** Bozuk ya da eski biçimdeki kayıt yok sayılır. */
        fun decode(text: String): WidgetSnapshot? = runCatching {
            val lines = text.split('\n').map { it.split('\t') }
            val (district, chosen, savedAt) = lines.first()
            WidgetSnapshot(
                district = district,
                isChosen = chosen == "1",
                savedAt = savedAt.toLong(),
                entries = lines.drop(1).map {
                    Entry(it[0], it[1], FoodCategory.fromKey(it[2])!!, it[3], GeoPoint(it[4].toDouble(), it[5].toDouble()))
                },
            )
        }.getOrNull()
    }
}
