package com.esnaflokantalari.app.data

import com.esnaflokantalari.app.model.FoodCategory
import com.esnaflokantalari.app.model.GeoPoint
import com.esnaflokantalari.app.model.Restaurant
import org.json.JSONArray
import org.json.JSONObject

/** Favorinin cihazda saklanan hali. */
internal fun Restaurant.toFavoriteJson(): String = JSONObject().apply {
    put("id", id)
    put("name", name)
    put("city", city)
    put("district", district)
    put("categories", JSONArray(categories.map { it.key }))
    put("address", address)
    put("phone", phone)
    put("latitude", location.latitude)
    put("longitude", location.longitude)
}.toString()

/**
 * Okunamayan kayıt için null. 2.x sürümlerinin kayıtları da açılır: "district"
 * alanı yoktur, türler "tags" altındaki etiketlerdedir. O kayıtlardaki puan,
 * yorum sayısı ve telefon bilerek alınmaz: bugünkü veri kaynaklarından gelmezler.
 */
internal fun favoriteFromJson(raw: String): Restaurant? = runCatching {
    val json = JSONObject(raw)
    val isLegacy = !json.has("categories")
    Restaurant(
        id = json.getString("id"),
        name = json.getString("name"),
        city = json.optString("city"),
        district = json.optString("district"),
        categories = if (isLegacy) {
            val tags = json.strings("tags").joinToString(" ").searchKey()
            FoodCategory.entries.filter { it.key in tags }.ifEmpty { listOf(FoodCategory.Lokanta) }
        } else {
            json.strings("categories").mapNotNull(FoodCategory::fromKey)
        },
        address = json.optString("address"),
        phone = if (isLegacy) "" else json.optString("phone"),
        location = GeoPoint(json.getDouble("latitude"), json.getDouble("longitude")),
    )
}.getOrNull()

private fun JSONObject.strings(key: String): List<String> {
    val array = optJSONArray(key) ?: return emptyList()
    return (0 until array.length()).map(array::optString)
}
