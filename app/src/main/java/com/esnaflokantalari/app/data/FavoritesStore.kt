package com.esnaflokantalari.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.esnaflokantalari.app.model.Restaurant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.favoritesDataStore by preferencesDataStore(name = "favorites")
private val FAVORITES_KEY = stringSetPreferencesKey("favorite_restaurants")

/**
 * Favorileri lokantanın tamamıyla birlikte saklar (sadece kimliğiyle değil):
 * veri güncellemesinde bir mekan listeden çıksa bile favori kaybolmaz.
 */
class FavoritesStore(private val context: Context) {

    val favorites: Flow<List<Restaurant>> = context.favoritesDataStore.data
        .map { preferences -> preferences[FAVORITES_KEY].orEmpty().mapNotNull(::favoriteFromJson) }

    suspend fun toggle(restaurant: Restaurant) {
        context.favoritesDataStore.edit { preferences ->
            val current = preferences[FAVORITES_KEY].orEmpty()
            val others = current.filterNot { favoriteFromJson(it)?.id == restaurant.id }.toSet()
            preferences[FAVORITES_KEY] =
                if (others.size < current.size) others else current + restaurant.toFavoriteJson()
        }
    }
}
