package com.esnaflokantalari.app.data

import com.esnaflokantalari.app.model.City
import com.esnaflokantalari.app.model.District
import com.esnaflokantalari.app.model.FoodCategory
import com.esnaflokantalari.app.model.GeoPoint
import com.esnaflokantalari.app.model.Place
import com.esnaflokantalari.app.model.Restaurant

/** Bundan uzaktaki lokanta "yakında" sayılmaz (yurt içinde en uzak ilçe merkezi 50 km). */
private const val MAX_NEARBY_METERS = 100_000.0

/** Uygulamaya gömülü listenin tamamı ve üzerindeki sorgular. */
class Dataset(
    /** Açık verinin sürümü, ör. "2026-12-16.0". */
    val release: String,
    /** Listede kaydı bulunan veri sağlayıcılar (bkz. DataSource). */
    val sources: List<String>,
    val cities: List<City>,
) {
    val restaurants: List<Restaurant> = cities.flatMap { it.restaurants }

    private val byId: Map<String, Restaurant> by lazy { restaurants.associateBy { it.id } }
    private val search: RestaurantSearch by lazy { RestaurantSearch(this) }

    fun city(name: String): City? = cities.firstOrNull { it.name == name }

    fun restaurant(id: String): Restaurant? = byId[id]

    /** Bütün listeyi sıralar; ana iş parçacığında çağrılmamalı. */
    fun surroundings(place: Place): Surroundings = Surroundings(place, restaurants)

    /** Cihazın konumu; il ve ilçesi en yakın lokantadan anlaşılır. Çevrede lokanta yoksa null. */
    fun placeNear(point: GeoPoint): Place? {
        val nearest = restaurants.minByOrNull { point.distanceTo(it.location) } ?: return null
        if (point.distanceTo(nearest.location) > MAX_NEARBY_METERS) return null
        return Place(point, nearest.city, nearest.district, isChosen = false)
    }

    /** Elle seçilen ilçe. */
    fun placeAt(cityName: String, districtName: String): Place? =
        city(cityName)?.district(districtName)?.let { district ->
            Place(district.center, cityName, districtName, isChosen = true)
        }

    /** Aynı ildeki en yakın lokantalar, kendisi hariç; uzaklıkları [place]'e göre yazılır. */
    fun neighbors(restaurant: Restaurant, limit: Int, place: Place?): List<Restaurant> =
        city(restaurant.city)?.restaurants.orEmpty()
            .filter { it.id != restaurant.id }
            .nearestTo(restaurant.location)
            .take(limit)
            .map { place?.measure(it) ?: it }

    fun search(query: String, place: Place?): SearchResults = search.find(query, place)
}

/** Yakından uzağa sıralar. */
fun List<Restaurant>.nearestTo(point: GeoPoint): List<Restaurant> =
    map { it to point.distanceTo(it.location) }.sortedBy { it.second }.map { it.first }

/**
 * İl sayfasındaki liste. Kullanıcı bu ildeyse ona en yakından, değilse seçilen
 * ilçenin (ya da ilin) merkezinden başlar; uzaklık yalnızca ilk durumda yazılır.
 */
fun City.listing(district: District?, category: FoodCategory?, place: Place?): List<Restaurant> {
    val here = place?.takeIf { it.city == name }
    return (district?.restaurants ?: restaurants)
        .filter { category == null || category in it.categories }
        .nearestTo(here?.point ?: district?.center ?: center)
        .map { here?.measure(it) ?: it }
}
