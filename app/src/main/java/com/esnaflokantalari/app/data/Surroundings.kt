package com.esnaflokantalari.app.data

import com.esnaflokantalari.app.model.FoodCategory
import com.esnaflokantalari.app.model.Place
import com.esnaflokantalari.app.model.Restaurant

/**
 * Bir yer ve bütün lokantaların ona yakınlık sırası. 36 bin kaydı sıralamak eski
 * telefonlarda hissedilir; bu yüzden yer değişince bir kez, arka planda hazırlanır.
 * Ekranlar buradan beklemeden süzer: liste önce boş gelip sonra dolmaz.
 */
class Surroundings(val place: Place, restaurants: List<Restaurant>) {
    private val byDistance = restaurants.nearestTo(place.point)

    /** En yakından başlayarak en çok [limit] lokanta. */
    fun nearest(limit: Int, category: FoodCategory? = null): List<Restaurant> =
        byDistance.asSequence()
            .filter { category == null || category in it.categories }
            .take(limit)
            .map(place::measure)
            .toList()
}
