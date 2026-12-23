package com.esnaflokantalari.app.data

import com.esnaflokantalari.app.model.City
import com.esnaflokantalari.app.model.District
import com.esnaflokantalari.app.model.Place
import com.esnaflokantalari.app.model.Restaurant

private const val MAX_RESTAURANTS = 50

class SearchResults(
    val cities: List<City> = emptyList(),
    val districts: List<Pair<City, District>> = emptyList(),
    val restaurants: List<Restaurant> = emptyList(),
) {
    val isEmpty: Boolean get() = cities.isEmpty() && districts.isEmpty() && restaurants.isEmpty()
}

/**
 * Ad, yemek türü, adres, ilçe ve ilde arama. Yazılan her kelime bir kelimenin
 * başıyla eşleşmeli: "gebze kebap", Gebze'deki kebapçıları bulur. 36 bin kaydın
 * arama anahtarı bir kez hazırlanır; ana iş parçacığında çağrılmamalı.
 */
internal class RestaurantSearch(private val dataset: Dataset) {

    // Baştaki boşluk sayesinde " kelime" araması yalnızca kelime başlarını bulur.
    private val names = dataset.restaurants.map { " " + it.name.searchKey() }
    private val details = dataset.restaurants.map { restaurant ->
        val categories = restaurant.categories.joinToString(" ") { it.label }
        " " + "$categories ${restaurant.address} ${restaurant.district} ${restaurant.city}".searchKey()
    }

    private class Match(val restaurant: Restaurant, val rank: Int, val tieBreaker: Double)

    fun find(query: String, place: Place?): SearchResults {
        val key = query.searchKey()
        if (key.isEmpty()) return SearchResults()

        val words = key.split(' ').map { " $it" }
        val matches = dataset.restaurants.indices.mapNotNull { index ->
            val restaurant = dataset.restaurants[index]
            rank(names[index], details[index], " $key", words)?.let { rank ->
                // Eşit derecede uyanlardan yakın olan; yer bilinmiyorsa adı kısa olan önce.
                Match(restaurant, rank, place?.point?.distanceTo(restaurant.location) ?: restaurant.name.length.toDouble())
            }
        }

        return SearchResults(
            cities = dataset.cities.filter { it.name.searchKey().startsWith(key) },
            districts = dataset.cities.flatMap { city ->
                city.districts
                    // "Merkez" onlarca ilde var, tek başına bir yeri anlatmaz; il adıyla zaten bulunur.
                    .filter { it.restaurants.isNotEmpty() && it.name != "Merkez" && it.name.searchKey().startsWith(key) }
                    .map { city to it }
            },
            restaurants = matches
                .sortedWith(compareBy({ it.rank }, { it.tieBreaker }))
                .take(MAX_RESTAURANTS)
                .map { place?.measure(it.restaurant) ?: it.restaurant },
        )
    }

    /** Küçük olan önce gelir; eşleşme yoksa null. */
    private fun rank(name: String, details: String, query: String, words: List<String>): Int? = when {
        name.startsWith(query) -> 0
        words.all { it in name } -> 1
        words.all { it in name || it in details } -> 2
        else -> null
    }
}
