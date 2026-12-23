package com.esnaflokantalari.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.placeDataStore by preferencesDataStore(name = "last_city")
private val CITY_KEY = stringPreferencesKey("chosen_city")
private val DISTRICT_KEY = stringPreferencesKey("chosen_district")

/**
 * Kullanıcının elle seçtiği il ve ilçe. Cihazın konumu buraya yazılmaz; o yalnızca
 * uygulama açıkken bellekte durur.
 */
class ChosenPlaceStore(private val context: Context) {

    /** (il, ilçe) ya da seçim yoksa null. */
    suspend fun get(): Pair<String, String>? {
        val preferences = context.placeDataStore.data.first()
        val city = preferences[CITY_KEY] ?: return null
        val district = preferences[DISTRICT_KEY] ?: return null
        return city to district
    }

    suspend fun save(city: String, district: String) {
        context.placeDataStore.edit { preferences ->
            preferences.clear() // 2.x sürümlerinin konumdan yazdığı il/ilçe de silinsin
            preferences[CITY_KEY] = city
            preferences[DISTRICT_KEY] = district
        }
    }

    suspend fun clear() {
        context.placeDataStore.edit { it.clear() }
    }
}
